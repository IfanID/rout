package com.rout.app.data.runningman.viu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uji pembacaan jawaban `/playback/distribute`, tanpa memanggil jaringan.
 *
 * Bentuk jawabannya mengikuti jawaban sungguhan dari Viu: `stream.airplayurl`
 * berisi kunci `sXXXp`, dan tiap nilainya master playlist yang siap diserahkan
 * ke pemutar. Yang diuji hanya pemetaannya ke [AliranViu], bukan pemanggilan Viu.
 */
class ResolverViuTest {

    private fun contoh(nama: String): String {
        val aliran = checkNotNull(javaClass.classLoader?.getResourceAsStream(nama)) {
            "Berkas uji $nama tidak ada"
        }
        return aliran.bufferedReader().use { it.readText() }
    }

    @Test
    fun bacaMengambilSemuaMutuAirplayurlTerurut() {
        val aliran = checkNotNull(ResolverViu.baca(contoh("distribute.json")))

        assertEquals(listOf("240p", "480p", "720p", "1080p"), aliran.mutu.map { it.label })
        assertEquals("https://contoh/mutu-240.m3u8", aliran.mutu.first().url)
        assertEquals("https://www.viu.com/", aliran.referer)
    }

    @Test
    fun bacaMenolakJawabanYangDitolak() {
        assertNull(ResolverViu.baca("""{"status":{"code":1,"message":"denied"}}"""))
        // Kode penolakan yang Viu kirim saat episode berbayar diminta tanpa
        // akun: bentuknya tetap JSON yang sah, tapi tidak ada `data`.
        assertNull(
            ResolverViu.baca(
                """{"status":{"code":200003,"message":"Access violated"}}""",
            ),
        )
    }

    @Test
    fun bacaMenolakBentukYangTidakDikenal() {
        assertNull(ResolverViu.baca("bukan json"))
        assertNull(ResolverViu.baca("""{"status":{"code":0}}"""))
        assertNull(ResolverViu.baca("""{"status":{"code":0},"data":{}}"""))
    }
}
