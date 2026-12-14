package com.rout.app.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpananAliranTest {

    @Test
    fun `satu penanda yang memuat rentang dianggap tertutup`() {
        val penanda = listOf(0L to 1_000L)
        assertTrue(rentangTertutup(penanda, posisi = 200L, panjang = 300L))
    }

    @Test
    fun `rentang yang melewati ujung penanda tidak tertutup`() {
        // Kasus yang dulu membuat bar penuh: satu potong berkas tersimpan,
        // padahal segmen yang ditanyakan ada di luar potongan itu.
        val penanda = listOf(0L to 390_480L)
        assertFalse(rentangTertutup(penanda, posisi = 390_480L, panjang = 324_304L))
    }

    @Test
    fun `rentang yang mulai sebelum penanda tidak tertutup`() {
        val penanda = listOf(390_480L to 324_304L)
        assertFalse(rentangTertutup(penanda, posisi = 300_000L, panjang = 100_000L))
    }

    @Test
    fun `penanda tanpa panjang menjangkau sampai ujung berkas`() {
        val penanda = listOf(0L to -1L)
        assertTrue(rentangTertutup(penanda, posisi = 900_000L, panjang = 50_000L))
    }

    @Test
    fun `daftar penanda kosong tidak menutup apa pun`() {
        assertFalse(rentangTertutup(emptyList(), posisi = 0L, panjang = 10L))
    }

    @Test
    fun `penanda yang menutup tepat di ujung masih dianggap tertutup`() {
        val penanda = listOf(0L to 500L)
        assertTrue(rentangTertutup(penanda, posisi = 400L, panjang = 100L))
    }
}
