package com.rout.app.data.runningman.abyss

import com.rout.app.data.runningman.model.Episode
import org.json.JSONObject
import java.time.LocalDate

/**
 * Pembaca `episodes.json` terbitan.
 *
 * Berkasnya memuat seluruh episode Running Man yang siap diputar dan diterbitkan
 * berkala oleh runner GitHub dari kunci abyss yang disimpan sebagai rahasia.
 * Aplikasi cuma mengunduhnya, jadi APK yang disebar tidak perlu memuat kunci
 * apa pun.
 *
 * Bentuk berkasnya:
 * `{ "dibuat": "<ISO>", "episode": [ { "nomor", "tanggal", "ukuranMb",
 * "resolusi", "pemutar", "adaSubtitle" } ] }`.
 *
 * Seluruh fungsi di sini menghalangi (blocking) karena memakai
 * `HttpURLConnection`. Pemanggilnya wajib sudah berada di `Dispatchers.IO`.
 */
object SumberTerbitan {

    /** Alamat berkas terbitan di GitHub Pages. */
    private const val ALAMAT = "https://ifanid.github.io/rout/episodes.json"

    /**
     * Seluruh episode dari berkas terbitan, atau null kalau berkasnya gagal
     * diunduh atau isinya tidak terbaca. Null berbeda dari daftar kosong: yang
     * gagal tidak boleh membuang simpanan lama.
     */
    fun ambil(): List<Episode>? {
        val teks = unduhTeks(ALAMAT) ?: return null
        return try {
            baca(JSONObject(teks))
        } catch (e: Exception) {
            null
        }
    }

    private fun baca(berkas: JSONObject): List<Episode> {
        val larik = berkas.optJSONArray("episode") ?: return emptyList()

        val hasil = mutableListOf<Episode>()
        for (i in 0 until larik.length()) {
            val satu = larik.optJSONObject(i) ?: continue
            hasil += Episode(
                nomor = satu.optInt("nomor"),
                tanggal = keTanggal(satu.optString("tanggal")),
                ukuranMb = satu.optInt("ukuranMb"),
                resolusi = resolusiDari(satu.optJSONArray("resolusi")),
                pemutar = satu.optString("pemutar"),
                adaSubtitle = satu.optBoolean("adaSubtitle"),
            )
        }
        return hasil
    }

    /** Tanggal terbit berbentuk ISO; dipakai hari ini kalau bentuknya tidak cocok. */
    private fun keTanggal(iso: String): LocalDate = try {
        LocalDate.parse(iso)
    } catch (e: Exception) {
        LocalDate.now()
    }
}
