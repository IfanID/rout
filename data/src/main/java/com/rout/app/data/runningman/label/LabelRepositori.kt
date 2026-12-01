package com.rout.app.data.runningman.label

import android.content.Context
import com.rout.app.data.basisdata.basisDataBersama
import com.rout.app.data.runningman.lokal.LabelEpisodeEntity
import com.rout.app.data.runningman.lokal.LabelREntity
import com.rout.app.data.runningman.lokal.LabelTersediaEntity
import com.rout.app.data.runningman.lokal.RunningManDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jalan layar membaca dan menulis label episode abyss.
 *
 * Terpisah dari [com.rout.app.data.runningman.abyss.AbyssRepositori] karena
 * datanya milik pemakai, bukan hasil unduhan: label dan tanda R tidak ikut
 * disegarkan dari jaringan, jadi menyimpannya di repositori yang sama akan
 * mencampur dua tugas.
 *
 * Aturan labelnya dijaga skema, bukan cuma kode: `label_episode` memakai nomor
 * episode sebagai kunci utama (satu label biasa per episode), dan `label_r`
 * memaku id-nya di 0 (satu tanda R untuk seluruh daftar).
 */
interface LabelRepositori {

    /** Label biasa tiap episode, nomor episode sebagai kuncinya. */
    suspend fun labelEpisode(): Map<Int, String>

    /** Nomor episode yang memakai tanda R, atau null kalau belum dipakai. */
    suspend fun labelR(): Int?

    /** Label yang bisa dipilih, urut sesuai waktu masuknya. */
    suspend fun labelTersedia(): List<String>

    /** Memastikan label bawaan ada; nama yang sudah ada dibiarkan. */
    suspend fun pastikanBawaan(bawaan: List<String>)

    suspend fun simpan(nomor: Int, label: String)

    suspend fun lepas(nomor: Int)

    suspend fun pasangR(nomor: Int)

    suspend fun lepasR()

    suspend fun tambah(nama: String)
}

/** Simpanan label di basis data, dibaca dan ditulis di thread IO. */
private class LabelLokal(private val dao: RunningManDao) : LabelRepositori {

    override suspend fun labelEpisode(): Map<Int, String> = withContext(Dispatchers.IO) {
        dao.labelEpisode().associate { it.nomor to it.label }
    }

    override suspend fun labelR(): Int? = withContext(Dispatchers.IO) { dao.labelR() }

    override suspend fun labelTersedia(): List<String> = withContext(Dispatchers.IO) {
        dao.labelTersedia()
    }

    override suspend fun pastikanBawaan(bawaan: List<String>) = withContext(Dispatchers.IO) {
        bawaan.forEach { dao.tambahLabelTersedia(LabelTersediaEntity(nama = it)) }
    }

    override suspend fun simpan(nomor: Int, label: String) = withContext(Dispatchers.IO) {
        dao.simpanLabelEpisode(LabelEpisodeEntity(nomor = nomor, label = label))
    }

    override suspend fun lepas(nomor: Int) = withContext(Dispatchers.IO) {
        dao.hapusLabelEpisode(nomor)
    }

    override suspend fun pasangR(nomor: Int) = withContext(Dispatchers.IO) {
        dao.simpanLabelR(LabelREntity(nomor = nomor))
    }

    override suspend fun lepasR() = withContext(Dispatchers.IO) { dao.hapusLabelR() }

    override suspend fun tambah(nama: String) = withContext(Dispatchers.IO) {
        dao.tambahLabelTersedia(LabelTersediaEntity(nama = nama))
    }
}

/** Perakitan di satu tempat, sejalan dengan repositori lain di modul ini. */
fun buatLabelRepositori(konteks: Context): LabelRepositori =
    LabelLokal(basisDataBersama(konteks).runningManDao())
