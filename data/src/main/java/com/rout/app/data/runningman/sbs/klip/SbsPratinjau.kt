package com.rout.app.data.runningman.sbs.klip

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Klien alamat putar klip SBS.
 *
 * Halaman pemutar SBS memutar klipnya lewat HLS, dan alamat playlist-nya diambil
 * dari endpoint `preview` milik SBS yang terbuka untuk umum. Jawabannya berisi
 * `vod.source.mediasource.mediaurl`, sebuah playlist yang di dalamnya sudah
 * tertanam token berlaku sekitar dua jam. Alamat itu karena itu diambil saat mau
 * memutar, bukan disimpan lebih dulu.
 *
 * [mutu] ikut menentukan potongan yang diminta: `05` untuk 1280x720 dan `01`
 * untuk 856x480. Playlist klip cuma berisi satu mutu, jadi pemutarnya tidak bisa
 * menurunkan mutu sendiri saat jaringan melambat; yang terputar cuma potongan
 * yang tersendat. Pilihannya karena itu harus ditetapkan sebelum alamatnya
 * diminta. Pemanggil yang menentukan mutunya, karena yang tahu keadaan jaringan
 * perangkat adalah lapisan yang lebih dekat ke antarmuka.
 *
 * Satu permintaan gagal dikembalikan sebagai null, bukan dilempar, supaya
 * pemanggilnya bisa membedakan "SBS tidak menyediakannya" dari kesalahan lain.
 */
internal object SbsPratinjau {

    private const val ALAMAT =
        "https://static.apis.sbs.co.kr/play-api/1.0/sbs_vodall/preview"

    private const val BATAS_TUNGGU_MS = 15_000

    /** Alamat playlist HLS satu klip, atau null kalau SBS tidak memberikannya. */
    suspend fun alamat(id: String, mutu: String): String? = withContext(Dispatchers.IO) {
        val teks = ambilTeks(id, mutu) ?: return@withContext null
        try {
            JSONObject(teks)
                .optJSONObject("vod")
                ?.optJSONObject("source")
                ?.optJSONObject("mediasource")
                ?.optString("mediaurl")
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    private fun ambilTeks(id: String, mutu: String): String? {
        val alamat = "$ALAMAT/${URLEncoder.encode(id, "UTF-8")}" +
            "?rscuse=$mutu&duration=180"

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
}
