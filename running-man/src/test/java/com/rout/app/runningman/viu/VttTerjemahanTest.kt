package com.rout.app.runningman.viu

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji penyusunan VTT terjemahan, tanpa ML Kit.
 *
 * Mesin terjemahannya diganti peta teks contoh, jadi yang diuji cuma janji
 * penyusunnya: penanda waktu dan struktur cue tidak berubah, sedangkan baris
 * teksnya diganti hasil terjemahan.
 */
class VttTerjemahanTest {

    private val contohTerjemahan = mapOf(
        "- It's very windy. - It's chilly." to "- Anginnya kencang. - Dingin.",
        "Hello!" to "Halo!",
    )

    private fun terjemah(teks: String): String = contohTerjemahan[teks] ?: "ID:$teks"

    @Test
    fun menerjemahkanTeksDanMenjagaPenandaWaktu() = runBlocking {
        val vtt = "\uFEFFWEBVTT\n\n\ufeff1\n00:00:09.080 --> 00:00:11.120\n" +
            "- It's very windy. - It's chilly.\n\n" +
            "2\n00:00:11.380 --> 00:00:13.450\nHello!\n"

        val hasil = VttTerjemahan.keIndonesia(vtt, AturanTerjemahan.KOSONG, ::terjemah)

        assertTrue(hasil.startsWith("WEBVTT"))
        assertTrue(hasil.contains("00:00:09.080 --> 00:00:11.120"))
        assertTrue(hasil.contains("- Anginnya kencang. - Dingin."))
        assertTrue(hasil.contains("00:00:11.380 --> 00:00:13.450"))
        assertTrue(hasil.contains("Halo!"))
        assertFalse(hasil.contains("\uFEFF"))
    }

    @Test
    fun pelangganTanpaNomorTetapDikenali() = runBlocking {
        val vtt = "WEBVTT\n\n00:00:05.000 --> 00:00:06.000 align:start position:0%\nHello!\n"

        val hasil = VttTerjemahan.keIndonesia(vtt, AturanTerjemahan.KOSONG, ::terjemah)

        assertTrue(hasil.contains("00:00:05.000 --> 00:00:06.000 align:start position:0%"))
        assertTrue(hasil.contains("Halo!"))
    }

    @Test
    fun blokNoteDanGayaDiteruskanUtuh() = runBlocking {
        val vtt = "WEBVTT\n\nNOTE ini catatan\n\n" +
            "STYLE\n::cue { color: yellow }\n\n" +
            "00:00:01.000 --> 00:00:02.000\nHello!\n"

        val hasil = VttTerjemahan.keIndonesia(vtt, AturanTerjemahan.KOSONG, ::terjemah)

        assertTrue(hasil.contains("NOTE ini catatan"))
        assertTrue(hasil.contains("STYLE"))
        assertTrue(hasil.contains("::cue { color: yellow }"))
        assertTrue(hasil.contains("Halo!"))
    }

    @Test
    fun barisKosongDiDalamPelangganTidakIkutDiterjemahkan() = runBlocking {
        val vtt = "WEBVTT\n\n1\n00:00:01.000 --> 00:00:02.000\nHello!\n\nHello!\n"

        val hasil = VttTerjemahan.keIndonesia(vtt, AturanTerjemahan.KOSONG, ::terjemah)

        // Dua baris teks cue jadi dua terjemahan, dan tidak ada baris kosong
        // yang berubah jadi teks terjemahan.
        assertFalse(hasil.contains("ID:"))
        assertTrue(hasil.contains("Halo!"))
    }

    @Test
    fun progresDilaporkanSatuLangkahPerCue() = runBlocking {
        val vtt = "WEBVTT\n\n1\n00:00:01.000 --> 00:00:02.000\nHello!\n\n" +
            "2\n00:00:03.000 --> 00:00:04.000\nHello!\n"
        val langkah = mutableListOf<Pair<Int, Int>>()

        VttTerjemahan.keIndonesia(vtt, AturanTerjemahan.KOSONG, ::terjemah) { selesai, total ->
            langkah += selesai to total
        }

        // Totalnya sudah diketahui sejak langkah pertama, jadi pemanggilnya bisa
        // melaporkan persentase tanpa menebak.
        assertEquals(listOf(1 to 2, 2 to 2), langkah)
    }
}
