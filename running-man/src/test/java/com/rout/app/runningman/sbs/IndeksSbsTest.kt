package com.rout.app.runningman.sbs

import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uji perhitungan indeks baris episode di daftar Arsip SBS, tanpa Compose.
 *
 * Angka indeksnya harus cocok dengan urutan baris yang benar-benar disusun
 * halaman: kepala dulu, lalu judul tiap tahun dengan isinya, kelompok tanpa
 * tanggal, dan penutup yang tidak ikut dihitung. Salah satu saja bikin lompatan
 * setelah kembali dari pemutar mendarat di episode yang keliru.
 */
class IndeksSbsTest {

    private fun episode(mdaId: String, nomor: Int, tahun: Int?) = EpisodeSbs(
        mdaId = mdaId,
        nomor = nomor,
        judul = "episode $nomor",
        tanggal = tahun?.let { LocalDate.of(it, 1, 1) },
        gambar = "",
    )

    @Test
    fun menghitungIndeksDiTengahTahun() {
        val perTahun = mapOf(
            2020 to listOf(episode("a", 500, 2020), episode("b", 499, 2020)),
            2010 to listOf(episode("c", 2, 2010), episode("d", 1, 2010)),
        )

        // kepala=0, judul 2020=1, episode 500=2, 499=3, judul 2010=4, 2=5, 1=6.
        assertEquals(2, indeksBarisSbs(perTahun, emptyList(), emptySet(), "a"))
        assertEquals(6, indeksBarisSbs(perTahun, emptyList(), emptySet(), "d"))
    }

    @Test
    fun tahunTertutupCumaMenyisakanJudulnya() {
        val perTahun = mapOf(
            2020 to listOf(episode("a", 500, 2020), episode("b", 499, 2020)),
            2010 to listOf(episode("c", 2, 2010), episode("d", 1, 2010)),
        )

        // 2020 tertutup: judulnya tetap ada, isinya hilang.
        // kepala=0, judul 2020=1, judul 2010=2, 2=3, 1=4.
        assertEquals(4, indeksBarisSbs(perTahun, emptyList(), setOf(2020), "d"))
        assertNull(indeksBarisSbs(perTahun, emptyList(), setOf(2020), "a"))
    }

    @Test
    fun episodeTanpaTanggalDihitungDiKelompokPenutup() {
        val perTahun = mapOf(2020 to listOf(episode("a", 500, 2020)))
        val tanpaTahun = listOf(episode("x", 7, null), episode("y", 6, null))

        // kepala=0, judul 2020=1, 500=2, label tanpa tanggal=3, x=4, y=5.
        assertEquals(5, indeksBarisSbs(perTahun, tanpaTahun, emptySet(), "y"))
    }

    @Test
    fun episodeYangTidakAdaTidakPunyaIndeks() {
        val perTahun = mapOf(2020 to listOf(episode("a", 500, 2020)))

        assertNull(indeksBarisSbs(perTahun, emptyList(), emptySet(), "tidak-ada"))
    }
}
