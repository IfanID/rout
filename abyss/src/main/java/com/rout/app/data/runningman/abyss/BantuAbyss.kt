package com.rout.app.data.runningman.abyss

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/** Batas tunggu satu permintaan jaringan, dipakai seluruh pembaca abyss. */
private const val BATAS_TUNGGU_MS = 12_000

/**
 * Satu permintaan GET yang mengharapkan teks JSON.
 *
 * Sambungannya sengaja tidak diputus setelah berhasil dibaca. Arsip abyss dibuka
 * puluhan berkas bergiliran, dan membiarkan koneksinya masuk kolam berarti
 * jabat tangan TLS-nya tidak diulang tiap permintaan. Yang gagal tetap diputus
 * karena isinya memang tidak dibaca sampai habis.
 *
 * Semua kegagalan dikembalikan sebagai null: alamat tidak terjangkau, jawaban
 * bukan 200, atau badan yang tidak bisa dibaca. Pemanggilnya memperlakukan
 * semuanya sama, yaitu mencoba lagi lain waktu.
 */
internal fun unduhTeks(alamat: String): String? {
    return try {
        val sambungan = URL(alamat).openConnection() as HttpURLConnection
        sambungan.connectTimeout = BATAS_TUNGGU_MS
        sambungan.readTimeout = BATAS_TUNGGU_MS
        sambungan.requestMethod = "GET"
        sambungan.setRequestProperty("Accept", "application/json")
        sambungan.setRequestProperty("User-Agent", "Rout/0.0.1")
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

/**
 * Mutu yang benar-benar ada, apa adanya. Sengaja tidak disaring ke daftar tetap:
 * abyss pernah mengirim label di luar dokumentasinya, dan saringan seperti itu
 * akan diam-diam membuang mutu yang sebenarnya bisa diputar.
 */
internal fun resolusiDari(daftar: JSONArray?): List<String> {
    if (daftar == null) return emptyList()

    val hasil = mutableListOf<String>()
    for (i in 0 until daftar.length()) {
        val satu = daftar.optString(i)
        if (satu.isNotBlank()) hasil += satu
    }
    return hasil
}
