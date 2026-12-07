package com.rout.app.data.runningman.viu

import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengambil berkas VTT dari playlist subtitle Viu.
 *
 * Alamat yang disebut `#EXT-X-MEDIA` bisa menunjuk langsung ke berkas `.vtt`,
 * bisa juga ke playlist kecil `vuclip_sub.m3u8` yang berisi jalur satu atau
 * beberapa `.vtt`. Keduanya diterima: isi yang sudah terlihat seperti VTT
 * dipakai apa adanya, sedangkan yang berbentuk playlist, seluruh jalurnya
 * disambung supaya bentuk terpotong tidak langsung gagal.
 *
 * [ambil] menghalangi (blocking) karena memakai `HttpURLConnection`, jadi
 * pemanggilnya wajib sudah berada di `Dispatchers.IO`.
 */
internal object SumberSubtitleViu {

    private const val BATAS_TUNGGU_MS = 12_000

    private const val REFERER = "https://www.viu.com/"

    private const val UA_CHROME =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"

    /** VTT utuh dari [urlPlaylist], atau null kalau salah satu tahapnya gagal. */
    fun ambil(urlPlaylist: String): String? {
        val isi = ambilTeks(urlPlaylist) ?: return null
        // Alamat yang langsung berkas VTT tidak perlu diurai lagi; bentuk
        // playlist yang diurai.
        if (terlihatVtt(isi)) return isi.removePrefix("\uFEFF")

        val segmen = segmenPlaylist(isi)
        if (segmen.isEmpty()) return null

        val hasil = StringBuilder()
        for ((urutan, jalur) in segmen.withIndex()) {
            val alamat = runCatching { URL(URL(urlPlaylist), jalur).toString() }.getOrNull()
                ?: continue
            val isiSegmen = ambilTeks(alamat) ?: continue
            hasil.append(if (urutan == 0) isiSegmen else tanpaKepala(isiSegmen))
        }
        return hasil.toString().takeIf { it.isNotBlank() }
    }

    /**
     * True kalau isi berkas memang sudah WebVTT, bukan playlist.
     *
     * Dipisah dari jaringannya supaya bisa diuji tanpa memanggil Viu.
     */
    internal fun terlihatVtt(isi: String): Boolean {
        val bersih = isi.removePrefix("\uFEFF").trimStart()
        return bersih.startsWith("WEBVTT") || "-->" in bersih
    }

    /**
     * Jalur berkas di dalam playlist, tanpa baris tag.
     *
     * Dipisah dari jaringannya supaya bisa diuji dengan playlist sungguhan.
     */
    internal fun segmenPlaylist(playlist: String): List<String> =
        playlist.lineSequence()
            .map(String::trim)
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("WEBVTT") }
            .toList()

    /**
     * Isi berkas sambungan berikutnya: BOM dan kepala `WEBVTT`-nya dibuang,
     * karena kepala hanya boleh ada sekali di berkas gabungan.
     */
    private fun tanpaKepala(vtt: String): String {
        val teks = vtt.removePrefix("\uFEFF")
        val tanpaJudul = if (teks.startsWith("WEBVTT")) teks.substringAfter('\n', "") else teks
        return tanpaJudul.trimStart('\n', '\r')
    }

    /** Teks satu berkas, atau null kalau permintaannya gagal. */
    private fun ambilTeks(alamat: String): String? = try {
        val sambungan = URL(alamat).openConnection() as HttpURLConnection
        try {
            sambungan.connectTimeout = BATAS_TUNGGU_MS
            sambungan.readTimeout = BATAS_TUNGGU_MS
            sambungan.setRequestProperty("Accept", "*/*")
            sambungan.setRequestProperty("Referer", REFERER)
            sambungan.setRequestProperty("User-Agent", UA_CHROME)
            if (sambungan.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                sambungan.inputStream.reader(Charsets.UTF_8).use { it.readText() }
            }
        } finally {
            sambungan.disconnect()
        }
    } catch (e: Exception) {
        null
    }
}
