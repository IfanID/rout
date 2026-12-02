package com.rout.app.data.runningman.sbs.klip

import com.rout.app.data.runningman.model.Klip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/**
 * Klien jaringan daftar klip SBS.
 *
 * Alamat dan parameternya sama dengan yang dipakai halaman klip SBS sendiri,
 * termasuk `date_type=broaddate`; membiarkannya utuh membuat jawabannya sama
 * dengan yang dilihat orang di halaman SBS.
 *
 * Bentuk jawabannya larik polos di akar, berbeda dari endpoint SBS lain yang
 * membungkusnya di `{ list: … }`; keduanya diterima di sini karena API-nya tidak
 * resmi dan bisa berubah tanpa pemberitahuan.
 *
 * Satu permintaan gagal dikembalikan sebagai null, bukan dilempar, supaya
 * pemanggilnya bisa membedakan "tidak bisa diunduh" dari "memang tidak ada".
 */
internal object SbsKlip {

    private const val ALAMAT =
        "https://static.apis.sbs.co.kr/play-api/1.0/clip/sbs_vodall/S01_V0000330171"

    private const val BATAS_TUNGGU_MS = 15_000

    private val BentukTanggal = Regex("""\d{4}-\d{2}-\d{2}""")

    /**
     * Satu halaman klip, atau null kalau SBS tidak bisa dihubungi.
     *
     * [batas] melebihi 1000 diabaikan SBS, jadi jumlah itu tetap batas
     * praktisnya; pemanggilnya sudah memakai angka jauh di bawah itu.
     */
    suspend fun ambil(sort: String, offset: Int, batas: Int): List<Klip>? =
        withContext(Dispatchers.IO) {
            val teks = ambilTeks(sort, offset, batas) ?: return@withContext null
            baca(teks)
        }

    private fun ambilTeks(sort: String, offset: Int, batas: Int): String? {
        val alamat = "$ALAMAT?offset=$offset&limit=$batas&sort=$sort" +
            "&search=&cliptype=&date_type=broaddate"

        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = BATAS_TUNGGU_MS
                sambungan.readTimeout = BATAS_TUNGGU_MS
                sambungan.requestMethod = "GET"
                sambungan.setRequestProperty("User-Agent", "Rout/0.0.1")
                if (sambungan.responseCode != HttpURLConnection.HTTP_OK) return null
                sambungan.inputStream.bufferedReader().use { it.readText() }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Baris klip yang bisa dibaca dari jawaban; baris rusak dilewati. */
    private fun baca(teks: String): List<Klip> {
        val baris = try {
            if (teks.trimStart().startsWith("[")) {
                JSONArray(teks)
            } else {
                JSONObject(teks).optJSONArray("list") ?: JSONArray()
            }
        } catch (e: Exception) {
            return emptyList()
        }

        return (0 until baris.length()).mapNotNull { posisi ->
            baris.optJSONObject(posisi)?.let(::petakan)
        }
    }

    /**
     * Satu baris SBS jadi [Klip].
     *
     * Baris tanpa `mediaid` dilewati: tanpa id tidak ada halaman yang bisa
     * dibuka untuknya, jadi lebih baik tidak ditampilkan daripada jadi baris
     * yang tidak bisa diketuk.
     */
    private fun petakan(satu: JSONObject): Klip? {
        val id = satu.optString("mediaid")
        if (id.isBlank()) return null

        // Klip lama memakai `contentnumber: 0`; nol berarti belum bernomor, dan
        // nol yang ditampilkan terbaca seperti episode yang memang bernomor nol.
        val nomor = satu.optJSONObject("content")?.optInt("contentnumber", 0) ?: 0

        return Klip(
            id = id,
            judul = satu.optString("title"),
            nomorEpisode = nomor.takeIf { it > 0 },
            tanggal = keTanggal(satu.optString("broaddate")),
            detik = satu.optInt("playtime", 0),
            gambar = keHttps(satu.optJSONObject("thumb")?.optString("medium").orEmpty()),
        )
    }

    /** `2026-11-29T18:00:00.000Z` jadi `2026-11-29`, atau null kalau beda bentuk. */
    private fun keTanggal(nilai: String): LocalDate? {
        // Jamnya dibuang, bukan diterjemahkan: yang ditampilkan cuma tanggalnya,
        // dan zona waktu di string itu milik SBS. Kalau ikut dihitung, tanggalnya
        // bisa bergeser satu hari menurut zona perangkat.
        val bersih = nilai.take(10)
        if (!BentukTanggal.matches(bersih)) return null
        return try {
            LocalDate.parse(bersih)
        } catch (e: Exception) {
            null
        }
    }

    /** Alamat SBS masih `http`; Android menolak gambar `http` di build modern. */
    private fun keHttps(nilai: String): String? {
        if (nilai.isBlank()) return null
        return if (nilai.startsWith("http://")) "https://" + nilai.removePrefix("http://") else nilai
    }
}
