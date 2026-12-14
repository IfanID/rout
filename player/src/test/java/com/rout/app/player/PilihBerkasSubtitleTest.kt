package com.rout.app.player

import androidx.media3.common.MimeTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PilihBerkasSubtitleTest {

    @Test
    fun `ekstensi vtt dikenali`() {
        assertEquals(MimeTypes.TEXT_VTT, jenisSubtitle("film.vtt"))
    }

    @Test
    fun `ekstensi huruf besar tetap dikenali`() {
        assertEquals(MimeTypes.APPLICATION_SUBRIP, jenisSubtitle("Running Man E100.SRT"))
    }

    @Test
    fun `nama dengan beberapa titik dibaca dari ekstensi terakhir`() {
        assertEquals(MimeTypes.TEXT_SSA, jenisSubtitle("episode.2024.ass"))
    }

    @Test
    fun `ssa dan ass memakai jenis yang sama`() {
        assertEquals(MimeTypes.TEXT_SSA, jenisSubtitle("sub.ssa"))
        assertEquals(MimeTypes.TEXT_SSA, jenisSubtitle("sub.ass"))
    }

    @Test
    fun `berkas tanpa ekstensi ditolak`() {
        assertNull(jenisSubtitle("subtitle"))
    }

    @Test
    fun `berkas yang bukan subtitle ditolak`() {
        assertNull(jenisSubtitle("episode.mp4"))
    }
}
