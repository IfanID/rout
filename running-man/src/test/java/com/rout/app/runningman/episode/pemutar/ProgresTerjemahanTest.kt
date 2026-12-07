package com.rout.app.runningman.episode.pemutar

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Uji hitungan persentase progres terjemahan.
 *
 * Persentasenya dihitung dari cue yang sudah selesai; selama jumlah seluruh
 * cue-nya belum diketahui, nilainya nol supaya layar menampilkan bar yang
 * bergerak tanpa angka, bukan angka yang menyesatkan.
 */
class ProgresTerjemahanTest {

    @Test
    fun persenNolSaatTotalBelumDiketahui() {
        assertEquals(0, ProgresTerjemahan(0, 0).persen)
        assertEquals(0, ProgresTerjemahan(5, 0).persen)
    }

    @Test
    fun persenMengikutiCueYangSelesai() {
        assertEquals(0, ProgresTerjemahan(0, 100).persen)
        assertEquals(50, ProgresTerjemahan(50, 100).persen)
        assertEquals(100, ProgresTerjemahan(100, 100).persen)
    }

    @Test
    fun persenTidakMelewatiSeratus() {
        assertEquals(100, ProgresTerjemahan(120, 100).persen)
    }
}
