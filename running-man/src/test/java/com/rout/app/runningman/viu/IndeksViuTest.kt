package com.rout.app.runningman.viu

import com.rout.app.data.runningman.viu.EpisodeViu
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uji perhitungan indeks baris episode di daftar Episode by.viu, tanpa Compose.
 *
 * Angka indeksnya harus cocok dengan urutan baris yang benar-benar disusun
 * halaman: kepala dulu, lalu judul tiap tahun dengan isinya, dan penutup yang
 * tidak ikut dihitung. Salah satu saja bikin lompatan setelah kembali dari
 * pemutar mendarat di episode yang keliru.
 */
class IndeksViuTest {

    private fun episode(nomor: Int, tahun: Int) = EpisodeViu(
        nomor = nomor,
        judul = "episode $nomor",
        tahun = tahun,
        tanggal = LocalDate.of(tahun, 1, 1),
        tautan = "",
        ccsProductId = "",
        sampul = "",
        durasiDetik = 0,
    )

    @Test
    fun menghitungIndeksDiTengahTahun() {
        val perTahun = mapOf(
            2020 to listOf(episode(500, 2020), episode(499, 2020)),
            2010 to listOf(episode(2, 2010), episode(1, 2010)),
        )

        // kepala=0, judul 2020=1, 500=2, 499=3, judul 2010=4, 2=5, 1=6.
        assertEquals(2, indeksBarisViu(perTahun, emptySet(), 500))
        assertEquals(6, indeksBarisViu(perTahun, emptySet(), 1))
    }

    @Test
    fun tahunTertutupCumaMenyisakanJudulnya() {
        val perTahun = mapOf(
            2020 to listOf(episode(500, 2020), episode(499, 2020)),
            2010 to listOf(episode(2, 2010), episode(1, 2010)),
        )

        // 2020 tertutup: judulnya tetap ada, isinya hilang.
        // kepala=0, judul 2020=1, judul 2010=2, 2=3, 1=4.
        assertEquals(4, indeksBarisViu(perTahun, setOf(2020), 1))
        assertNull(indeksBarisViu(perTahun, setOf(2020), 500))
    }

    @Test
    fun episodeYangTidakAdaTidakPunyaIndeks() {
        val perTahun = mapOf(2020 to listOf(episode(500, 2020)))

        assertNull(indeksBarisViu(perTahun, emptySet(), 999))
    }
}
