package com.rout.app.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Satu potongan HLS beserta letak waktunya di dalam episode. */
data class SegmenHls(
    val url: String,
    val mulaiMs: Long,
    val durasiMs: Long,
    /** Titik awal data segmen di dalam berkasnya; nol kalau satu berkas satu segmen. */
    val posisi: Long = 0L,
    /**
     * Panjang data segmen, negatif kalau yang dipakai seluruh berkas.
     *
     * Sebagian CDN, termasuk Viu, mengemas seluruh episode jadi satu berkas dan
     * memotongnya dengan `#EXT-X-BYTERANGE`. Di situ jalur berkasnya sama untuk
     * semua segmen, jadi panjang inilah satu-satunya pembedanya.
     */
    val panjang: Long = -1L,
)

/**
 * Indeks segmen pertama yang ujungnya melewati [batasMs], dimulai dari [mulai].
 *
 * Batas penyangga memori biasanya jatuh di tengah segmen: ExoPlayer berhenti
 * membaca tepat saat targetnya tercapai, bukan menunggu segmen selesai. Segmen
 * yang memuat batas itu karena itu harus ikut diunduh; kalau tidak, penanda
 * simpanan disk meninggalkan rongga sepanjang sisa segmen setelah batas.
 */
internal fun indeksSelepasBatas(segmen: List<SegmenHls>, batasMs: Long, mulai: Int): Int {
    var indeks = mulai
    while (indeks < segmen.size &&
        segmen[indeks].mulaiMs + segmen[indeks].durasiMs <= batasMs
    ) {
        indeks++
    }
    return indeks
}

/**
 * Pembaca playlist HLS seperlunya.
 *
 * Dipakai hanya untuk mengetahui detik mana saja yang segmennya sudah ada di
 * simpanan disk: ExoPlayer tidak memberi tahu letak segmen di timeline, jadi
 * satu-satunya sumber urutan waktunya adalah playlist itu sendiri. Playlistnya
 * diambil sekali lalu dibuang, tidak ikut disimpan, karena alamat di dalamnya
 * membawa token sesi yang bisa kedaluwarsa.
 */
object BacaPlaylistHls {

    private const val BATAS_TUNGGU_MS = 15_000

    /** Membaca daftar segmen; daftar kosong kalau playlistnya tidak terbaca. */
    suspend fun baca(alamat: String, referer: String, agen: String): List<SegmenHls> =
        withContext(Dispatchers.IO) {
            runCatching {
                val induk = unduh(alamat, referer, agen) ?: return@runCatching emptyList()
                // Playlist induk hanya menunjuk berkas varian, dan segmennya ada
                // di berkas varian itu. Alamatnya kerap relatif terhadap induk.
                val varian = alamatVarian(induk, alamat)
                val isi = if (varian == null) induk else unduh(varian, referer, agen).orEmpty()
                segmenDari(isi, varian ?: alamat)
            }.getOrDefault(emptyList())
        }

    private fun unduh(alamat: String, referer: String, agen: String): String? {
        val sambungan = (URL(alamat).openConnection() as? HttpURLConnection) ?: return null
        return try {
            sambungan.connectTimeout = BATAS_TUNGGU_MS
            sambungan.readTimeout = BATAS_TUNGGU_MS
            sambungan.setRequestProperty("Referer", referer)
            sambungan.setRequestProperty("User-Agent", agen)
            if (sambungan.responseCode !in 200..299) {
                null
            } else {
                sambungan.inputStream.bufferedReader().use { it.readText() }
            }
        } finally {
            sambungan.disconnect()
        }
    }

    /** Alamat varian pertama, kalau playlist induk memang berbentuk varian. */
    private fun alamatVarian(isi: String, alamat: String): String? {
        val baris = isi.lineSequence().map(String::trim).toList()
        val penanda = baris.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
        if (penanda < 0) return null
        val acuan = baris.drop(penanda + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
        return acuan?.let { URI(alamat).resolve(it).toString() }
    }

    /**
     * Menguraikan isi satu playlist media jadi daftar segmen.
     *
     * Terbuka untuk pengujian karena penguraian `#EXT-X-BYTERANGE` menentukan
     * benar-salahnya penanda simpanan pada sumber yang mengemas seluruh episode
     * jadi satu berkas.
     */
    internal fun segmenDari(isi: String, alamat: String): List<SegmenHls> {
        val acuan = URI(alamat)
        val hasil = mutableListOf<SegmenHls>()
        var mulaiMs = 0L
        var durasiMs = -1L
        var panjangByte = -1L
        var posisiByte: Long? = null
        // Rujukan HLS: `@offset` yang tidak ditulis berarti segmen mulai tepat
        // sesudah segmen sebelumnya di berkas yang sama. Kueri diabaikan saat
        // membandingkan berkas, sebab tanda tangan CDN berganti tiap permintaan
        // sedangkan berkasnya sama.
        var lanjutByte = 0L
        var berkasTerakhir: String? = null
        isi.lineSequence().forEach { baris ->
            val teks = baris.trim()
            when {
                teks.startsWith("#EXTINF:") -> {
                    val detik = teks.removePrefix("#EXTINF:").substringBefore(",").toDoubleOrNull()
                    if (detik != null) durasiMs = (detik * 1000).toLong()
                }
                teks.startsWith("#EXT-X-BYTERANGE:") -> {
                    val potong = teks.removePrefix("#EXT-X-BYTERANGE:")
                        .substringBefore(",")
                        .split("@")
                    panjangByte = potong.getOrNull(0)?.trim()?.toLongOrNull() ?: -1L
                    if (panjangByte <= 0L) panjangByte = -1L
                    posisiByte = potong.getOrNull(1)?.trim()?.toLongOrNull()
                }
                teks.isEmpty() || teks.startsWith("#") -> Unit
                durasiMs >= 0L -> {
                    val url = acuan.resolve(teks).toString()
                    val berkas = runCatching { URI(url).path }.getOrNull() ?: url
                    if (berkas != berkasTerakhir) {
                        berkasTerakhir = berkas
                        lanjutByte = 0L
                    }
                    val posisi = (posisiByte ?: lanjutByte).coerceAtLeast(0L)
                    val panjang = if (panjangByte > 0L) panjangByte else -1L
                    hasil += SegmenHls(url, mulaiMs, durasiMs, posisi, panjang)
                    if (panjang > 0L) lanjutByte = posisi + panjang
                    mulaiMs += durasiMs
                    durasiMs = -1L
                    panjangByte = -1L
                    posisiByte = null
                }
            }
        }
        return hasil
    }
}
