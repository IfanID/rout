package com.rout.app.data.runningman.abyss

import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pembaca aliran satu episode abyss, tanpa WebView.
 *
 * Halaman pemutar abyss menyimpan seluruh keterangan berkasnya di variabel
 * `datas`: Base64 berisi JSON, dengan bagian `media` yang masih terenkripsi
 * AES-256-CTR. Fungsi di sini membongkar keduanya, lalu menyusun alamat MP4 dan
 * alamat subtitle yang bisa diputar pemutar Media3 di layar.
 *
 * Cara kerjanya ditulis ulang untuk Rout setelah dibuktikan pada sumber lain;
 * tidak ada kode maupun berkas pihak lain yang ikut dibawa. Seluruh fungsi
 * menghalangi (blocking) karena memakai `HttpURLConnection`, jadi pemanggilnya
 * wajib sudah berada di `Dispatchers.IO`.
 */
object ResolverAbyss {

    /** Perujuk yang wajib ikut di setiap permintaan berkas video abyss. */
    const val Referer = "https://abyssplayer.com/"

    /** Halaman yang memuat keterangan pemutar. */
    private const val AsalHalaman = "https://abyssplayer.com/?v="

    /** Host berkas subtitle abyss. */
    private const val HostSubtitle = "https://cdn.iamcdn.net/subtitle"

    private const val BATAS_TUNGGU_MS = 12_000

    // Halaman abyss menolak permintaan yang jelas bukan peramban.
    private const val UA_CHROME =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"

    /** Aliran satu episode, atau null kalau halamannya tidak terbaca. */
    fun ambil(pemutar: String): AliranAbyss? {
        val slug = slugDari(pemutar)
        if (slug.isEmpty()) return null
        val html = unduhHalaman("$AsalHalaman$slug") ?: return null
        return baca(html)
    }

    /**
     * Membaca aliran dari HTML halaman pemutar.
     *
     * Dipisah dari [ambil] supaya pembongkarannya bisa diuji tanpa jaringan.
     * Null berarti halamannya tidak berbentuk seperti yang diharapkan, dan
     * pemanggilnya kembali ke pemutar abyss lama.
     */
    internal fun baca(html: String): AliranAbyss? = runCatching {
        val datas = Regex("""datas\s*=\s*"([^"]+)"""")
            .find(html)?.groupValues?.get(1) ?: return null

        val root = JSONObject(
            String(Base64.getDecoder().decode(datas), Charsets.ISO_8859_1)
        )
        val media = bongkarMedia(
            teks = root.optString("media"),
            userId = root.optString("user_id"),
            slug = root.optString("slug"),
            md5Id = root.optString("md5_id"),
        ) ?: return null

        val mp4 = media.optJSONObject("mp4") ?: return null
        val domain = teksDari(mp4.optJSONArray("domains"))
        if (domain.isEmpty()) return null

        val mutu = mutuDari(mp4.optJSONArray("sources"), domain, root)
        val subtitle = subtitleDari(root.optJSONObject("config"), root.optString("md5_id"))

        if (mutu.isEmpty()) return null
        AliranAbyss(mutu = mutu, subtitle = subtitle, referer = Referer)
    }.getOrNull()

    /** Slug berkas dari alamat pemutarnya. */
    internal fun slugDari(pemutar: String): String {
        val bersih = pemutar.substringBefore('#')
        val dariQuery = Regex("""[?&]v=([^&]+)""")
            .find(bersih)?.groupValues?.get(1)
        if (!dariQuery.isNullOrBlank()) return dariQuery
        return bersih.substringBefore('?').trimEnd('/').substringAfterLast('/')
    }

    /** Membongkar `media` yang terenkripsi AES-256-CTR. */
    private fun bongkarMedia(
        teks: String,
        userId: String,
        slug: String,
        md5Id: String,
    ): JSONObject? {
        if (teks.isEmpty() || userId.isEmpty() || slug.isEmpty() || md5Id.isEmpty()) return null
        val kunci = md5Hex("$userId:$slug:$md5Id").toByteArray(Charsets.US_ASCII)
        val jelas = aesCtr(mode = Cipher.DECRYPT_MODE, kunci = kunci, isi = teks.toByteArray(Charsets.ISO_8859_1))
        return JSONObject(String(jelas, Charsets.UTF_8))
    }

    /** Mutu gambar, terurut dari yang paling kecil. */
    private fun mutuDari(sumber: JSONArray?, domain: List<String>, root: JSONObject): List<MutuAbyss> {
        if (sumber == null) return emptyList()

        val md5Id = root.optString("md5_id")
        val slug = root.optString("slug")
        val hasil = mutableListOf<MutuAbyss>()

        for (i in 0 until sumber.length()) {
            val satu = sumber.optJSONObject(i) ?: continue
            val label = satu.optString("label")
            val resId = satu.optInt("res_id")
            val ukuran = satu.optLong("size")
            if (label.isEmpty() || ukuran <= 0) continue

            // Domain berkas dikenali lewat awalan `sub` milik sumbernya. Kalau
            // tidak ada yang cocok, domain pertama tetap dicoba supaya berkas
            // yang keterangannya kurang lengkap tidak langsung dibuang.
            val sub = satu.optString("sub")
            val host = domain.firstOrNull { sub.isNotEmpty() && it.startsWith(sub) } ?: domain.first()

            val jalur = "/mp4/$md5Id/$resId/$ukuran?v=$slug"
            val url = "https://$host/sora/$ukuran/${bentukToken(ukuran, jalur)}"
            hasil += MutuAbyss(label = label, resId = resId, ukuran = ukuran, url = url)
        }
        return hasil
    }

    /** Subtitle yang menempel pada episode, kalau ada. */
    private fun subtitleDari(config: JSONObject?, md5Id: String): List<SubtitleAbyss> {
        val daftar = config?.optJSONArray("subtitles") ?: return emptyList()

        val hasil = mutableListOf<SubtitleAbyss>()
        for (i in 0 until daftar.length()) {
            val satu = daftar.optJSONObject(i) ?: continue
            val bahasa = satu.optString("lang")
            val slug = satu.optString("slug")
            val tipe = satu.optString("type").ifEmpty { "vtt" }
            if (bahasa.isEmpty() || slug.isEmpty() || md5Id.isEmpty()) continue
            hasil += SubtitleAbyss(bahasa = bahasa, url = "$HostSubtitle/$md5Id/$slug.$tipe")
        }
        return hasil
    }

    /**
     * Token alamat `/sora/`.
     *
     * Kuncinya MD5 dari deret digit ukuran berkas, dan hasil enkripsinya
     * dibungkus Base64 dua kali tanpa padding. Server abyss menolak alamat yang
     * tokennya tidak persis sama, jadi urutan digit itu tidak boleh diubah.
     */
    private fun bentukToken(ukuran: Long, jalur: String): String {
        val kunci = md5Hex(ukuran.toString().map { it.digitToInt().toByte() }.toByteArray())
            .toByteArray(Charsets.US_ASCII)
        val terenkripsi = aesCtr(mode = Cipher.ENCRYPT_MODE, kunci = kunci, isi = jalur.toByteArray(Charsets.ISO_8859_1))
        val sekali = Base64.getEncoder().withoutPadding().encodeToString(terenkripsi)
        return Base64.getEncoder().withoutPadding().encodeToString(sekali.toByteArray(Charsets.ISO_8859_1))
    }

    /**
     * AES-256-CTR dengan kunci 32 byte dan IV 16 byte pertama kunci yang sama.
     *
     * Kuncinya selalu berupa hex MD5, jadi panjangnya pasti 32 dan IV-nya sudah
     * tersedia tanpa perlu dibangkitkan terpisah.
     */
    private fun aesCtr(mode: Int, kunci: ByteArray, isi: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(mode, SecretKeySpec(kunci, "AES"), IvParameterSpec(kunci.copyOfRange(0, 16)))
        return cipher.doFinal(isi)
    }

    private fun md5Hex(teks: String): String = md5Hex(teks.toByteArray(Charsets.UTF_8))

    private fun md5Hex(isi: ByteArray): String =
        md5(isi).joinToString("") { "%02x".format(it) }

    private fun md5(isi: ByteArray): ByteArray =
        MessageDigest.getInstance("MD5").digest(isi)

    private fun teksDari(daftar: JSONArray?): List<String> {
        if (daftar == null) return emptyList()
        val hasil = mutableListOf<String>()
        for (i in 0 until daftar.length()) {
            val satu = daftar.optString(i)
            if (satu.isNotBlank()) hasil += satu
        }
        return hasil
    }

    private fun unduhHalaman(alamat: String): String? {
        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            sambungan.connectTimeout = BATAS_TUNGGU_MS
            sambungan.readTimeout = BATAS_TUNGGU_MS
            sambungan.requestMethod = "GET"
            sambungan.setRequestProperty("User-Agent", UA_CHROME)
            sambungan.setRequestProperty("Accept", "text/html,application/xhtml+xml")
            if (sambungan.responseCode != HttpURLConnection.HTTP_OK) {
                sambungan.disconnect()
                null
            } else {
                sambungan.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (e: Exception) {
            null
        }
    }
}
