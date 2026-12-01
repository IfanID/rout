package com.rout.app.data.runningman.abyss

import android.content.Context
import com.rout.app.data.basisdata.basisDataBersama
import com.rout.app.data.runningman.lokal.AbyssMetaEntity
import com.rout.app.data.runningman.lokal.RunningManDao
import com.rout.app.data.runningman.lokal.keEntity
import com.rout.app.data.runningman.lokal.keModel
import com.rout.app.data.runningman.model.Episode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Jalan layar mengambil daftar episode Running Man dari abyss.to.
 *
 * Terpisah dari [com.rout.app.data.runningman.RunningManRepositori] karena
 * sumbernya berbeda: jadwal dan klip datang dari SBS, sedangkan videonya dari
 * abyss. Kalau digabung, membuka beranda Running Man selalu ikut mengunduh
 * seluruh daftar abyss, padahal daftar itu hanya dibutuhkan saat halaman
 * episode dibuka.
 *
 * Dua fungsi sengaja dipisah. [tersimpan] hanya membaca HP, jadi halamannya bisa
 * tampil seketika; [segarkan] yang menyentuh jaringan berjalan di belakangnya.
 * Kalau keduanya digabung, halaman yang sudah punya simpanan pun menunggu
 * unduhan hanya untuk memastikan isinya baru.
 */
interface AbyssRepositori {

    /** Isi yang sudah tersimpan di HP, terurut dari nomor terbaru. */
    suspend fun tersimpan(): List<Episode>

    /** Menyegarkan simpanan dari jaringan, lalu mengembalikan seluruh isinya. */
    suspend fun segarkan(): List<Episode>
}

/** Lama hasil bangun penuh dipakai sebelum seluruh arsip dibuka ulang. */
private const val SEGAR_PENUH_MS = 24 * 60 * 60 * 1000L

/** Jeda paling pendek antara dua pemeriksaan status subtitle episode. */
private const val SEGAR_SUBTITLE_MS = 60 * 60 * 1000L

/**
 * Berapa folder episode dibuka sekaligus.
 *
 * Satu folder berarti satu permintaan, dan arsipnya sudah lebih dari tujuh
 * puluh folder. Dengan delapan sekaligus, unduhan penuh di jaringan seluler
 * masih memakan belasan detik; enam belas memangkasnya jadi sekitar sepertiga
 * tanpa membuat abyss menolak permintaannya.
 */
private const val BERSAMAAN = 16

/**
 * Repositori daftar episode abyss dengan simpanan di basis data.
 *
 * Hasil unduhan disimpan di tabel, bukan cuma ditahan di memori: tahanan memori
 * hilang begitu proses aplikasi mati, dan setiap aplikasi dibuka ulang pemakai
 * menunggu puluhan permintaan lagi. Simpanan itu sekaligus jadi cadangan: kalau
 * penyegaran gagal, daftar lama tetap tampil.
 *
 * Penyegaran penuh yang membuka seluruh arsip diulang paling lama sekali sehari
 * (lihat [SEGAR_PENUH_MS]). Di antaranya hanya folder yang belum dikenal yang
 * dibuka. Folder yang dibuat kosong lalu videonya menyusul pun belum punya
 * baris, jadi ikut "belum dikenal" dan dicoba lagi tanpa aturan tambahan.
 *
 * Kedua fungsinya aman dipanggil dari coroutine mana pun: unduhan dan query
 * Room-nya berjalan sendiri di `Dispatchers.IO`.
 */
internal class AbyssLokal(
    private val kunci: String,
    private val dao: RunningManDao,
) : AbyssRepositori {

    override suspend fun tersimpan(): List<Episode> = dao.episodeAbyss().map { it.keModel() }

    override suspend fun segarkan(): List<Episode> = withContext(Dispatchers.IO) {
        if (kunci.isBlank()) throw IOException("Kunci abyss belum diisi")

        val meta = dao.metaAbyss()
        val perluPenuh = meta == null ||
            System.currentTimeMillis() - meta.terakhirBangun >= SEGAR_PENUH_MS

        val induk = meta?.folderInduk
            ?: SumberAbyss.cariInduk(kunci)
            ?: throw IOException("Folder Running Man tidak ada di abyss")

        // Daftar folder selalu lengkap dalam satu kali unduh, dan yang gagal
        // berbeda dari yang kosong: kegagalannya tidak boleh sampai membuang
        // daftar lama.
        val folder = SumberAbyss.daftarFolder(kunci, induk)
            ?: throw IOException("Daftar folder abyss tidak bisa diunduh")

        // Catatan bangun penuh disimpan sebelum unduhannya jalan. Kalau unduhan
        // terputus di tengah, penyegaran berikutnya sudah berjalan sebagai
        // penyegaran tambahan dan hanya membuka folder yang belum tersimpan,
        // bukan mengulang seluruh arsip dari awal.
        if (perluPenuh) simpanMeta(induk)

        val dikenal = dao.idFolderAbyss().toSet()
        val target = if (perluPenuh) folder else folder.filterNot { it.id in dikenal }
        unduh(target)

        // Penyegaran penuh sudah membuka dan memeriksa seluruh folder, jadi
        // pemeriksaan subtitle tambahan tidak perlu dijalankan lagi sesudahnya.
        if (perluPenuh) {
            dao.perbaruiTerakhirSubtitle(System.currentTimeMillis())
        } else {
            periksaSubtitle()
        }

        val semuaId = folder.map { it.id }
        if (semuaId.isNotEmpty()) dao.hapusEpisodeAbyssTanpa(semuaId)

        dao.episodeAbyss().map { it.keModel() }
    }

    /**
     * Membuka isi [folder] bergiliran, menyimpannya tiap giliran selesai.
     *
     * Hasilnya sengaja disimpan bertahap, bukan sekali di akhir: layar yang
     * ditinggalkan membatalkan coroutine-nya, dan hasil yang sudah masuk tetap
     * berguna untuk pembukaan berikutnya.
     */
    private suspend fun unduh(folder: List<FolderEpisode>) {
        folder.chunked(BERSAMAAN).forEach { giliran ->
            val hasil = coroutineScope {
                giliran.map { satu -> async { satu to SumberAbyss.isiFolder(kunci, satu) } }
                    .awaitAll()
            }
            val tersimpan = hasil.mapNotNull { (satu, isi) ->
                (isi as? IsiFolder.Siap)?.episode?.keEntity(satu.id)
            }
            if (tersimpan.isNotEmpty()) dao.simpanEpisodeAbyss(tersimpan)
        }
    }

    private suspend fun simpanMeta(induk: String) {
        dao.simpanMetaAbyss(
            AbyssMetaEntity(folderInduk = induk, terakhirBangun = System.currentTimeMillis()),
        )
    }

    /**
     * Memeriksa ulang subtitle episode yang lencananya belum menyala, paling
     * cepat sekali per jam.
     *
     * Episode yang belum pernah dibuka ulang tidak ikut penyegaran penuh, jadi
     * subtitle yang diunggah setelah barisnya tersimpan hanya terbaca lewat
     * pemeriksaan ini. Pemeriksaannya berkelompok seperti unduhan folder, dan
     * episode yang tetap tanpa subtitle dibiarkan apa adanya.
     */
    private suspend fun periksaSubtitle() {
        val meta = dao.metaAbyss() ?: return
        if (System.currentTimeMillis() - meta.terakhirSubtitle < SEGAR_SUBTITLE_MS) return

        val belum = dao.episodeAbyssTanpaSubtitle()
        belum.chunked(BERSAMAAN).forEach { giliran ->
            coroutineScope {
                giliran.map { satu ->
                    async {
                        satu.nomor to SumberAbyss.adaSubtitle(
                            kunci,
                            idBerkasAbyss(satu.pemutar),
                        )
                    }
                }.awaitAll()
            }.forEach { (nomor, ada) ->
                if (ada == true) dao.tandaSubtitle(nomor, true)
            }
        }

        dao.perbaruiTerakhirSubtitle(System.currentTimeMillis())
    }
}

/**
 * Perakitan di satu tempat. Kuncinya diserahkan pemanggil supaya modul data
 * tidak terikat cara aplikasi menyimpan rahasianya.
 */
fun buatAbyssRepositori(konteks: Context, kunci: String): AbyssRepositori =
    AbyssLokal(kunci, basisDataBersama(konteks).runningManDao())
