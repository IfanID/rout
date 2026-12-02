package com.rout.app.data.runningman.klip

import android.content.Context
import com.rout.app.data.basisdata.basisDataBersama
import com.rout.app.data.runningman.lokal.RunningManDao
import com.rout.app.data.runningman.lokal.keEntity
import com.rout.app.data.runningman.lokal.keModel
import com.rout.app.data.runningman.model.Klip
import com.rout.app.data.runningman.model.UrutanKlip
import com.rout.app.data.runningman.sbs.klip.SbsKlip
import com.rout.app.data.runningman.sbs.klip.SbsPratinjau

/**
 * Jalan layar mengambil klip tayang Running Man.
 *
 * Dipisah dari repositori isi Running Man karena sumber dan iramanya berbeda:
 * klip datang dari arsip SBS yang panjang dan dibaca sepotong-sepotong saat
 * pemakai menggulir, sedangkan beranda cukup dibaca sekali dari basis data.
 * Kalau digabung, membuka beranda selalu ikut menunggu unduhan arsip itu.
 */
interface KlipRepositori {

    /**
     * Satu halaman arsip, [batas] baris mulai dari [offset].
     *
     * Urutan yang dikembalikan mengikuti SBS apa adanya. Kalau jaringan gagal,
     * yang dikembalikan isi simpanan menurut tanggal terbaru. Urutan
     * [UrutanKlip.TERPOPULER] tidak bisa ditiru dari simpanan karena itu urutan
     * di sisi SBS, jadi saat jaringan mati urutannya ikut tanggal; itu keadaan
     * yang wajar, bukan sesuatu yang disembunyikan.
     */
    suspend fun muat(urutan: UrutanKlip, offset: Int, batas: Int): List<Klip>

    /** Klip yang sudah tersimpan, tanggal terbaru di atas. */
    suspend fun tersimpan(batas: Int): List<Klip>

    /** Satu klip tersimpan menurut id, atau null kalau belum pernah diunduh. */
    suspend fun klip(id: String): Klip?

    /**
     * Alamat playlist HLS satu klip, atau null kalau SBS tidak menyediakannya.
     *
     * [mutu] diserahkan pemanggil karena pilihannya bergantung pada keadaan
     * jaringan perangkat, bukan pada data klipnya.
     */
    suspend fun alamatPutar(id: String, mutu: String): String?
}

internal class KlipLokal(private val dao: RunningManDao) : KlipRepositori {

    override suspend fun muat(urutan: UrutanKlip, offset: Int, batas: Int): List<Klip> {
        val dariJaringan = SbsKlip.ambil(urutan.sort, offset, batas)
        if (dariJaringan != null) {
            // Halaman yang berhasil diunduh ikut disimpan, jadi beranda dan
            // halaman satu klip tetap terisi saat jaringannya mati.
            if (dariJaringan.isNotEmpty()) dao.sisipkanKlip(dariJaringan.map { it.keEntity() })
            return dariJaringan
        }

        return dao.klipBerurut(batas, offset).map { it.keModel() }
    }

    override suspend fun tersimpan(batas: Int): List<Klip> =
        dao.klipBerurut(batas, 0).map { it.keModel() }

    override suspend fun klip(id: String): Klip? = dao.klipMenurutId(id)?.keModel()

    override suspend fun alamatPutar(id: String, mutu: String): String? =
        SbsPratinjau.alamat(id, mutu)
}

/** Perakitan di satu tempat, jadi pemanggil tidak perlu tahu kelas isinya. */
fun buatKlipRepositori(konteks: Context): KlipRepositori =
    KlipLokal(basisDataBersama(konteks).runningManDao())
