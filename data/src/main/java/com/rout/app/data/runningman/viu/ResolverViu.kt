package com.rout.app.data.runningman.viu

import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.json.JSONObject

/**
 * Pembaca aliran satu episode Viu, tanpa WebView.
 *
 * Alur kerjanya meniru halaman Viu sendiri: minta token tamu ke `/auth/token`,
 * lalu tanya `/playback/distribute` dengan token itu. Jawabannya memuat master
 * playlist per mutu di `stream.airplayurl`, dan tiap master sekaligus membawa
 * track subtitle-nya. Gambarnya dienkripsi HLS AES-128 standar yang ditangani
 * pemutar sendiri, dan kunci `getkey`-nya tidak menuntut akun.
 *
 * Episode berbayar hanya dibuka kalau permintaannya membawa token akun; tanpa
 * itu Viu menjawab `200003` "Access violated". Token akun itu bukan milik Rout:
 * pemanggil meminjamnya dari cookie sesi WebView dan menyerahkannya lewat
 * [ambil].
 *
 * Token tamunya ditahan selama aplikasi hidup. Kalau ternyata sudah kedaluwarsa,
 * distribute menolak, token dibuang lalu diminta sekali lagi.
 *
 * Seluruh fungsi menghalangi (blocking) karena memakai `HttpURLConnection`, jadi
 * pemanggilnya wajib sudah berada di `Dispatchers.IO`.
 */
internal object ResolverViu {

    private const val ENDPOINT = "https://api-gateway-global.viu.com/api"

    /** Perujuk yang wajib ikut di setiap permintaan; halaman Viu mengirim ini. */
    const val Referer = "https://www.viu.com/"

    private const val BATAS_TUNGGU_MS = 12_000

    private const val UA_CHROME =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"

    @Volatile
    private var tokenTersimpan: String? = null

    /**
     * Aliran satu episode, atau null kalau distribusinya ditolak.
     *
     * [tokenAkun] adalah JWT akun pemakai dari cookie sesi Viu. Kalau ada, ia
     * dicoba lebih dulu supaya episode berbayar ikut terbuka; ketika ia ditolak,
     * permintaan berlanjut ke jalur token tamu. Episode berbayar tetap gagal
     * seperti seharusnya, sebab jalur tamu memang tidak berhak atasnya.
     */
    fun ambil(ccsProductId: String, tokenAkun: String? = null): AliranViu? {
        if (ccsProductId.isBlank()) return null

        // Sesi akun dipakai lebih dulu kalau ada: hanya token itu yang bisa
        // membuka episode berbayar. Kalau ia ditolak, permintaan berlanjut ke
        // jalur tamu supaya episode gratis tidak ikut tersandera sesi yang
        // sudah kedaluwarsa.
        val akun = tokenAkun?.takeIf { it.isNotBlank() }
        if (akun != null) {
            distribute(ccsProductId, akun)?.let { baca(it) }?.let { return it }
        }

        val tersimpan = tokenTersimpan
        if (tersimpan != null) {
            val jawaban = distribute(ccsProductId, tersimpan)
            if (jawaban != null) {
                baca(jawaban)?.let { return it }
            }
            // Token lama ditolak: dibuang supaya tidak dicoba lagi, lalu
            // permintaan diulang sekali dengan token yang baru. Kalau ternyata
            // episodenya memang berbayar, percobaan kedua ini juga gagal dan
            // hasilnya null, sesuai yang diharapkan pemanggil.
            tokenTersimpan = null
        }

        val baru = mintaToken() ?: return null
        tokenTersimpan = baru
        return distribute(ccsProductId, baru)?.let { baca(it) }
    }

    /** Token tamu baru. Viu tidak meminta akun untuk isi yang gratis. */
    private fun mintaToken(): String? {
        val uuid = UUID.randomUUID().toString()
        val isi = JSONObject()
            .put("uuid", uuid)
            .put("deviceId", uuid)
            .put("dataTrackingDeviceId", uuid)
            .put("countryCode", "ID")
            .put("platform", "browser")
            .put("platformFlagLabel", "web")
            .put("language", "id")
        val jawaban = panggil(
            alamat = "$ENDPOINT/auth/token",
            metode = "POST",
            isi = isi.toString(),
        ) ?: return null
        return runCatching { JSONObject(jawaban).optString("token") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    /** Isi `data` dari jawaban distribute, atau null kalau ditolak. */
    private fun distribute(ccsProductId: String, token: String): String? {
        return panggil(
            alamat = "$ENDPOINT/playback/distribute?ccs_product_id=$ccsProductId",
            metode = "GET",
            token = token,
        )
    }

    /**
     * Aliran dari jawaban distribute, atau null kalau jawabannya ditolak atau
     * bentuknya tidak dikenal. Dipisah dari jaringannya supaya bisa diuji dengan
     * contoh jawaban sungguhan tanpa memanggil Viu.
     */
    internal fun baca(jawaban: String): AliranViu? {
        val root = runCatching { JSONObject(jawaban) }.getOrNull() ?: return null
        if (root.optJSONObject("status")?.optInt("code", -1) != 0) return null
        val data = root.optJSONObject("data") ?: return null
        val stream = data.optJSONObject("stream") ?: return null
        // airplayurl dipilih karena tiap master-nya ikut membawa track subtitle;
        // url biasa hanya gambar. Kalau airplayurl tidak ada, url tetap dicoba.
        val daftar = stream.optJSONObject("airplayurl")
            ?: stream.optJSONObject("url")
            ?: return null
        val mutu = urutMutu(daftar)
        if (mutu.isEmpty()) return null
        return AliranViu(mutu = mutu, referer = Referer)
    }

    /** Master playlist per mutu, terurut dari yang paling kecil. */
    private fun urutMutu(daftar: JSONObject): List<MutuViu> {
        val kunci = daftar.keys()
        val hasil = mutableListOf<MutuViu>()
        while (kunci.hasNext()) {
            val satu = kunci.next()
            val url = daftar.optString(satu)
            if (url.isBlank()) continue
            hasil += MutuViu(label = satu.removePrefix("s"), url = url)
        }
        return hasil.sortedBy { it.label.filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE }
    }

    private fun panggil(
        alamat: String,
        metode: String,
        isi: String? = null,
        token: String? = null,
    ): String? {
        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = BATAS_TUNGGU_MS
                sambungan.readTimeout = BATAS_TUNGGU_MS
                sambungan.requestMethod = metode
                sambungan.setRequestProperty("Accept", "application/json")
                sambungan.setRequestProperty("Referer", Referer)
                sambungan.setRequestProperty("User-Agent", UA_CHROME)
                if (token != null) {
                    sambungan.setRequestProperty("Authorization", "Bearer $token")
                }
                if (isi != null) {
                    sambungan.doOutput = true
                    sambungan.setRequestProperty("Content-Type", "application/json")
                    sambungan.outputStream.use { it.write(isi.toByteArray(Charsets.UTF_8)) }
                }
                if (sambungan.responseCode != HttpURLConnection.HTTP_OK) return null
                sambungan.inputStream.bufferedReader().use { it.readText() }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}
