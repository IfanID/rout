package com.rout.app.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import java.io.File

/** Berkas yang layak disimpan: segmen video HLS saja. */
private val EKSTENSI_SEGMEN = listOf(".ts", ".m4s")

/**
 * Apakah rentang [posisi, posisi+panjang) tertutup penuh oleh satu penanda.
 *
 * Penanda adalah pasangan titik awal dan panjangnya; panjang negatif berarti
 * penanda itu menjangkau sampai ujung berkas. Dipisah dari [SimpananAliran]
 * supaya bisa diuji tanpa cache sungguhan.
 */
internal fun rentangTertutup(
    penanda: List<Pair<Long, Long>>,
    posisi: Long,
    panjang: Long,
): Boolean = penanda.any { (awal, isi) ->
    awal <= posisi && (isi < 0L || awal + isi >= posisi + panjang)
}

/**
 * Simpanan aliran di disk, satu untuk seluruh proses aplikasi.
 *
 * ExoPlayer membuang penyangganya begitu episode ditutup atau posisinya
 * dilompati jauh, sedangkan CDN SBS mengirim jauh lebih lambat daripada bitrate
 * videonya. Segmen yang sudah terunduh karena itu ditulis ke penyimpanan privat
 * aplikasi, sehingga episode yang sama bisa dimainkan ulang tanpa menyentuh
 * jaringan lagi.
 *
 * Simpanannya hidup selama proses dan sengaja tidak dilepas saat pemutar
 * ditutup: itulah yang membuat buffernya tidak ikut hilang saat keluar episode.
 */
@UnstableApi
object SimpananAliran {

    /** Batas ukuran simpanan disk; episode 720p berukuran sekitar 1,7 GB. */
    internal const val BATAS_SIMPANAN_BYTE = 3L * 1024 * 1024 * 1024

    private var simpanan: SimpleCache? = null

    /** Simpanan milik proses ini; dibuat sekali saat pertama dipakai. */
    @Synchronized
    fun ambil(konteks: Context): SimpleCache =
        simpanan ?: SimpleCache(
            File(konteks.filesDir, "simpanan-aliran"),
            LeastRecentlyUsedCacheEvictor(BATAS_SIMPANAN_BYTE),
            StandaloneDatabaseProvider(konteks.applicationContext),
        ).also { simpanan = it }

    /**
     * Membungkus sumber data jaringan dengan simpanan.
     *
     * Playlist dan subtitle sengaja dilewati: alamat keduanya membawa token
     * sesi, jadi menyalinnya justru membuat pemutaran berikutnya gagal. Yang
     * disimpan hanya segmen video, dan kuncinya jalur berkas tanpa kueri, supaya
     * token yang berganti tidak membuat simpanannya meleset.
     */
    fun bungkus(
        naik: DataSource.Factory,
        simpanan: CacheDataSource.Factory,
    ): DataSource.Factory =
        DataSource.Factory {
            PilihSumber(naik.createDataSource(), simpanan.createDataSource())
        }

    /**
     * Pabrik sumber yang bisa membaca dan menulis simpanan.
     *
     * Dipakai pemutaran dan juga unduhan lanjutan, supaya keduanya memakai kunci
     * simpanan yang sama dan isinya tidak terduplikasi.
     */
    fun pabrikSimpanan(
        naik: DataSource.Factory,
        simpanan: Cache,
    ): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(simpanan)
            .setUpstreamDataSourceFactory(naik)
            .setCacheKeyFactory(::kunciSimpanan)
            // Simpanan hanya mempercepat: kalau isinya rusak, pemutaran tetap
            // dilanjutkan dari jaringan, bukan digagalkan.
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    /**
     * Apakah seluruh data satu segmen sudah ada di simpanan.
     *
     * Satu berkas bisa memuat banyak segmen, jadi yang diperiksa bukan "ada
     * penanda simpanan" melainkan apakah rentang byte segmen ini benar-benar
     * tertutup. Tanpa pemeriksaan rentang, satu potong yang tersimpan membuat
     * seluruh segmen di berkas yang sama ikut dianggap ada, dan bar kemajuan
     * pemutar langsung tampak penuh.
     */
    fun tersimpan(simpanan: Cache, segmen: SegmenHls): Boolean {
        val isi = simpanan
            .getCachedSpans(kunciSimpanan(DataSpec(Uri.parse(segmen.url))))
            .filter { !it.isHoleSpan() }
            .map { it.position to it.length }
        if (segmen.panjang <= 0L) return isi.isNotEmpty()
        return rentangTertutup(isi, segmen.posisi, segmen.panjang)
    }

    /**
     * Menyiapkan penulis simpanan untuk satu segmen.
     *
     * Rentang bytenya ikut diserahkan: tanpa itu, sumber yang mengemas satu
     * episode jadi satu berkas akan mengunduh seluruh berkasnya sekaligus untuk
     * satu segmen, bukan hanya potongan yang sedang diputar.
     */
    @UnstableApi
    fun tulisSegmen(pabrik: CacheDataSource.Factory, segmen: SegmenHls): CacheWriter =
        CacheWriter(
            pabrik.createDataSource(),
            DataSpec(Uri.parse(segmen.url), segmen.posisi.coerceAtLeast(0L), segmen.panjang),
            null,
            null,
        )

    /** Kunci simpanan satu permintaan: jalur berkasnya saja, tanpa kueri. */
    internal fun kunciSimpanan(dataSpec: DataSpec): String =
        Uri.parse(dataSpec.uri.toString()).path ?: dataSpec.uri.toString()

    internal fun segmenVideo(alamat: Uri): Boolean {
        val jalur = alamat.path ?: return false
        return EKSTENSI_SEGMEN.any { jalur.endsWith(it, ignoreCase = true) }
    }

    /**
     * Rentang waktu yang segmennya masih ada di simpanan.
     *
     * Simpanan bisa berlubang, jadi hasilnya berupa beberapa rentang, bukan satu
     * angka. Segmen yang berdampingan digabung supaya bar kemajuannya tidak
     * digambar terpotong-potong.
     */
    fun rentangTersimpan(simpanan: Cache, segmen: List<SegmenHls>): List<RentangSimpanan> {
        val hasil = mutableListOf<RentangSimpanan>()
        var mulai = -1L
        var akhir = -1L
        segmen.forEach { satu ->
            // Lubang di simpanan bukan data: segmen yang unduhannya terputus
            // tetap dihitung belum tersimpan.
            if (tersimpan(simpanan, satu)) {
                if (mulai < 0L) mulai = satu.mulaiMs
                akhir = satu.mulaiMs + satu.durasiMs
            } else if (mulai >= 0L) {
                hasil += RentangSimpanan(mulai, akhir)
                mulai = -1L
            }
        }
        if (mulai >= 0L) hasil += RentangSimpanan(mulai, akhir)
        return hasil
    }
}

/**
 * Mengarahkan tiap permintaan ke simpanan atau langsung ke jaringan.
 *
 * `CacheKeyFactory` tidak bisa menolak satu permintaan, jadi pemilihan tempatnya
 * dilakukan di sini: yang bukan segmen video dibaca apa adanya dari jaringan.
 * Sumber yang berupa satu berkas utuh karena itu tidak ikut disimpan: pemutar
 * membacanya sebagai satu aliran panjang tanpa ujung yang diketahui, sehingga
 * Media3 memegang kunci simpanan dari byte 0 sampai ujung berkas selama sesi,
 * dan kunci itu membuat penulis simpanan mana pun dibatalkan diam-diam.
 */
@UnstableApi
private class PilihSumber(
    private val naik: DataSource,
    private val simpanan: DataSource,
) : DataSource {

    private var aktif: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        naik.addTransferListener(transferListener)
        simpanan.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val lewatSimpanan = SimpananAliran.segmenVideo(dataSpec.uri)
        val tujuan = if (lewatSimpanan) simpanan else naik
        aktif = tujuan
        return tujuan.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        aktif?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

    override fun getUri(): Uri? = aktif?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        aktif?.responseHeaders ?: emptyMap()

    override fun close() {
        aktif?.close()
        aktif = null
    }
}
