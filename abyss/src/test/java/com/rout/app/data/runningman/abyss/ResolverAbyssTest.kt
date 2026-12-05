package com.rout.app.data.runningman.abyss

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Uji pembongkaran halaman pemutar abyss tanpa jaringan.
 *
 * Dua halaman contoh disimpan apa adanya di `src/test/resources`: satu episode
 * bermutu tunggal tanpa subtitle, dan satu episode bermutu banyak bersubtitle.
 * Nilai alamat yang diharapkan dihitung dari halaman yang sama dan sudah
 * diverifikasi bisa diunduh, jadi uji ini mengunci susunan token `/sora/` dan
 * alamat subtitle supaya perubahan yang tidak sengaja tidak lolos.
 */
class ResolverAbyssTest {

    private fun halaman(nama: String): String =
        requireNotNull(javaClass.getResourceAsStream("/$nama")) {
            "Berkas uji $nama tidak ditemukan"
        }.bufferedReader().use { it.readText() }

    @Test
    fun `slug terbaca dari alamat pemutar`() {
        assertEquals("OImAOdPnAh", ResolverAbyss.slugDari("https://player.abyssplayer.com/OImAOdPnAh"))
        assertEquals("YTygdWGeV", ResolverAbyss.slugDari("https://abyssplayer.com/?v=YTygdWGeV"))
        assertEquals("", ResolverAbyss.slugDari(""))
    }

    @Test
    fun `episode bermutu tunggal membentuk alamat yang benar`() {
        val aliran = assertNotNull(ResolverAbyss.baca(halaman("abyss1.html")))

        assertEquals(1, aliran.mutu.size)
        val mutu = aliran.mutu.first()
        assertEquals("720p", mutu.label)
        assertEquals(4, mutu.resId)
        assertEquals(1_720_801_812L, mutu.ukuran)
        assertEquals(
            "https://wal5as0it0.sssrr.org/sora/1720801812/" +
                "MDMwZW5acWE1akpDZlVORGpTc0EvZFFlc1Y0NkQxeHpKS1IzRDVZaHFGM2trQ1FsdFVDWg",
            mutu.url,
        )
        assertTrue(aliran.subtitle.isEmpty())
        assertEquals("https://abyssplayer.com/", aliran.referer)
    }

    @Test
    fun `episode bermutu banyak memuat semua mutu dan subtitle`() {
        val aliran = assertNotNull(ResolverAbyss.baca(halaman("abyss729.html")))

        assertEquals(4, aliran.mutu.size)
        assertEquals(
            listOf("480p", "720p", "1080p", "1080p"),
            aliran.mutu.map { it.label },
        )
        assertEquals(1, aliran.subtitle.size)
        assertEquals("Indonesian", aliran.subtitle.first().bahasa)
        assertEquals(
            "https://cdn.iamcdn.net/subtitle/32699473/n8rsqeXVa.vtt",
            aliran.subtitle.first().url,
        )
    }

    @Test
    fun `halaman asing dikembalikan sebagai null`() {
        assertEquals(null, ResolverAbyss.baca("<html><body>tidak ada apa-apa</body></html>"))
    }
}
