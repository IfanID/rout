package com.rout.app.data.runningman.viu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji pembacaan daftar track subtitle dari master playlist Viu, tanpa jaringan.
 *
 * Bentuk master di sini mengikuti master Viu: grup subtitle dideklarasikan
 * lewat `#EXT-X-MEDIA:TYPE=SUBTITLES`, dan tiap `URI`-nya menunjuk berkas
 * subtitle. Baris bertipe lain, misalnya `AUDIO`, tidak boleh ikut terbaca.
 */
class SubtitleViuTest {

    private val master = """
        #EXTM3U
        #EXT-X-VERSION:6
        #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aud",NAME="Indonesia",DEFAULT=YES,LANGUAGE="id",URI="audio-id.m3u8"
        #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="English",DEFAULT=YES,AUTOSELECT=YES,FORCED=NO,LANGUAGE="en",URI="https://contoh/ep/en.vtt"
        #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="简体中文",DEFAULT=NO,AUTOSELECT=YES,FORCED=NO,LANGUAGE="zh",URI="zh.vtt"
        #EXT-X-STREAM-INF:BANDWIDTH=3000000,SUBTITLES="subs"
        1080p.m3u8
    """.trimIndent()

    @Test
    fun bacaSubtitleMengambilHanyaTrackSubtitle() {
        val daftar = ResolverViu.bacaSubtitle(master, "https://contoh/ep/master.m3u8")

        assertEquals(listOf("en", "zh"), daftar.map { it.bahasa })
        assertEquals(listOf("English", "简体中文"), daftar.map { it.label })
    }

    @Test
    fun bacaSubtitleMenyelesaikanAlamatRelatifTerhadapMaster() {
        val daftar = ResolverViu.bacaSubtitle(master, "https://contoh/ep/master.m3u8")

        assertEquals("https://contoh/ep/en.vtt", daftar[0].url)
        assertEquals("https://contoh/ep/zh.vtt", daftar[1].url)
    }

    @Test
    fun bacaSubtitleMengabaikanMasterTanpaTrack() {
        val tanpa = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000000\n1080p.m3u8\n"

        assertTrue(ResolverViu.bacaSubtitle(tanpa, "https://contoh/master.m3u8").isEmpty())
    }

    @Test
    fun segmenPlaylistMembuangBarisTag() {
        val playlist = "#EXTM3U\n#EXT-X-VERSION:3\nep-1.vtt\n\nep-2.vtt\n"

        assertEquals(listOf("ep-1.vtt", "ep-2.vtt"), SumberSubtitleViu.segmenPlaylist(playlist))
    }

    @Test
    fun terlihatVttMengenaliBerkasDanMenolakPlaylist() {
        assertTrue(SumberSubtitleViu.terlihatVtt("\uFEFFWEBVTT\n\n1\n00:00:01.000 --> 00:00:02.000\nHalo\n"))
        assertTrue(SumberSubtitleViu.terlihatVtt("00:00:01.000 --> 00:00:02.000\nHalo\n"))
        assertFalse(SumberSubtitleViu.terlihatVtt("#EXTM3U\n#EXT-X-VERSION:3\nen.vtt\n"))
    }
}
