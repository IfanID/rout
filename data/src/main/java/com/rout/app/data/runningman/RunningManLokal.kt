package com.rout.app.data.runningman

import com.rout.app.data.runningman.lokal.RunningManDao
import com.rout.app.data.runningman.lokal.keEntity
import com.rout.app.data.runningman.lokal.keModel
import com.rout.app.data.runningman.lokal.keTerakhir
import com.rout.app.data.runningman.model.Acara
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.Jadwal
import com.rout.app.data.runningman.sbs.acara.KeteranganAcara
import com.rout.app.data.runningman.sbs.contoh.RunningManContoh
import com.rout.app.data.runningman.sbs.jadwal.SbsJadwal
import com.rout.app.data.runningman.sbs.jadwal.berikutnyaDari
import com.rout.app.data.runningman.sbs.jadwal.hariIniDiZonaAcara

/**
 * Repositori yang membaca dari basis data di HP saja.
 *
 * Beranda sengaja dilayani tanpa jaringan. Sebelumnya jadwal SBS diunduh lebih
 * dulu sebelum layar dirender, jadi membuka Running Man selalu menunggu
 * delapan detik penuh saat jaringannya lambat, dan di aplikasi yang baru dibuka
 * permintaan itu bisa jalan dua kali.
 *
 * Yang tersimpan adalah episode terakhir yang sudah tayang, bukan jadwal
 * berikutnya yang sudah dihitung: hitungannya bergantung pada tanggal hari ini,
 * jadi dihitung ulang tiap kali dibaca. Kalau simpanannya belum ada, lantai
 * [berikutnyaDari] yang dipakai, sehingga beranda tetap menampilkan nomor dan
 * tanggal yang masuk akal.
 *
 * Penyegaran SBS dikerjakan [segarkanJadwal] di belakang, dari pemasang
 * pengingat tayang yang memang membutuhkan jam tayang terbaru.
 */
internal class RunningManLokal(private val dao: RunningManDao) : RunningManRepositori {

    // Salinan isi terakhir ditahan di memori supaya kunjungan berikutnya bisa
    // langsung menampilkannya; ditulis dari coroutine pembaca, jadi `@Volatile`.
    @Volatile
    private var salinan: IsiRunningMan? = null

    override fun salinanTerakhir(): IsiRunningMan? = salinan

    override suspend fun muat(): IsiRunningMan {
        isiContoh()
        val jadwal = jadwalTersimpan()

        val isi = IsiRunningMan(
            acara = Acara(
                sejak = KeteranganAcara.SEJAK,
                jaringan = KeteranganAcara.JARINGAN,
                // Yang tercetak adalah episode yang sudah tayang, bukan nomor
                // berikutnya yang sudah tampil di kartu beranda.
                episodeTercetak = jadwal.nomor - 1,
                idLive = KeteranganAcara.ID_LIVE,
                tautanLive = KeteranganAcara.TAUTAN_LIVE,
                tautanProgram = KeteranganAcara.TAUTAN_PROGRAM,
            ),
            jadwal = jadwal,
            klip = dao.klip().map { it.keModel() },
            anggota = KeteranganAcara.anggota,
        )
        salinan = isi
        return isi
    }

    override suspend fun segarkanJadwal(): Jadwal {
        val dariJaringan = SbsJadwal.ambilTerakhir()
        if (dariJaringan != null) dao.simpanJadwalTerakhir(dariJaringan.keEntity())
        return jadwalTersimpan()
    }

    /** Jadwal berikutnya menurut simpanan SBS terakhir, dihitung ulang sekarang. */
    private suspend fun jadwalTersimpan(): Jadwal =
        berikutnyaDari(dao.jadwalTerakhir()?.keTerakhir(), hariIniDiZonaAcara())

    /**
     * Isi awal tabel arsip klip. Bagian ini hilang begitu sumber jaringannya
     * tersambung, karena yang menulis tabelnya berubah jadi hasil unduhan.
     * Ditulis hanya saat tabelnya masih kosong supaya isi yang sudah ada tidak
     * tertimpa setiap aplikasi dibuka.
     *
     * Episode tidak lagi punya tabel: daftarnya dibaca dari abyss.to saat
     * halaman episode dibuka.
     */
    private suspend fun isiContoh() {
        if (dao.jumlahKlip() == 0) dao.sisipkanKlip(RunningManContoh.klip.map { it.keEntity() })
    }
}
