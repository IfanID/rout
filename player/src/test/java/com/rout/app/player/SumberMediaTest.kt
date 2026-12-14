package com.rout.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SumberMediaTest {

    private fun sumber(mutu: List<MutuMedia>) =
        SumberMedia(mutu = mutu, referer = "https://contoh/")

    @Test
    fun `label sama disimpan sekali dan entri pertama yang menang`() {
        val hasil = sumber(
            listOf(
                MutuMedia("360p", "https://a/"),
                MutuMedia("360p", "https://b/"),
                MutuMedia("720p", "https://c/"),
            )
        ).tanpaMutuGanda()

        assertEquals(listOf("360p", "720p"), hasil.mutu.map { it.label })
        assertEquals("https://a/", hasil.mutu.first().url)
    }

    @Test
    fun `label berbeda dipertahankan semua`() {
        val hasil = sumber(
            listOf(
                MutuMedia("360p", "https://a/"),
                MutuMedia("720p", "https://b/"),
                MutuMedia("1080p", "https://c/"),
            )
        ).tanpaMutuGanda()

        assertEquals(3, hasil.mutu.size)
    }

    @Test
    fun `beda huruf besar kecil dianggap label yang sama`() {
        val hasil = sumber(
            listOf(
                MutuMedia("720p", "https://a/"),
                MutuMedia("720P", "https://b/"),
            )
        ).tanpaMutuGanda()

        assertEquals(1, hasil.mutu.size)
        assertEquals("https://a/", hasil.mutu.first().url)
    }

    @Test
    fun `tanpa duplikat tidak mengubah apa pun`() {
        val asal = sumber(listOf(MutuMedia("720p", "https://a/")))
        assertSame(asal, asal.tanpaMutuGanda())
    }
}
