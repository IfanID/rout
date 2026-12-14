package com.rout.app.player

import org.junit.Assert.assertEquals
import org.junit.Test

class KeadaanPemutarTest {

    @Test
    fun `bagian penyangga nol saat durasi belum diketahui`() {
        assertEquals(0f, bagianPenyangga(penyangga = 30_000, durasi = 0L), 0.0001f)
    }

    @Test
    fun `bagian penyangga dihitung terhadap durasi`() {
        assertEquals(0.25f, bagianPenyangga(penyangga = 15_000, durasi = 60_000), 0.0001f)
    }

    @Test
    fun `bagian penyangga tidak pernah lebih dari satu`() {
        assertEquals(1f, bagianPenyangga(penyangga = 90_000, durasi = 60_000), 0.0001f)
    }

    @Test
    fun `penyangga yang tertinggal sesudah geser tidak jadi nilai negatif`() {
        assertEquals(0f, bagianPenyangga(penyangga = -1, durasi = 60_000), 0.0001f)
    }

    @Test
    fun `rentang simpanan tidak dihitung saat durasi belum diketahui`() {
        val rentang = listOf(RentangSimpanan(mulaiMs = 0, akhirMs = 30_000))
        assertEquals(emptyList<ClosedFloatingPointRange<Float>>(), bagianRentang(rentang, durasi = 0L))
    }

    @Test
    fun `rentang simpanan dipetakan ke panjang bar`() {
        val rentang = listOf(RentangSimpanan(mulaiMs = 15_000, akhirMs = 30_000))
        val hasil = bagianRentang(rentang, durasi = 60_000)
        assertEquals(1, hasil.size)
        assertEquals(0.25f, hasil.first().start, 0.0001f)
        assertEquals(0.5f, hasil.first().endInclusive, 0.0001f)
    }

    @Test
    fun `rentang simpanan bisa berlubang`() {
        val rentang = listOf(
            RentangSimpanan(mulaiMs = 0, akhirMs = 15_000),
            RentangSimpanan(mulaiMs = 45_000, akhirMs = 60_000),
        )
        val hasil = bagianRentang(rentang, durasi = 60_000)
        assertEquals(2, hasil.size)
        assertEquals(0f, hasil[0].start, 0.0001f)
        assertEquals(0.25f, hasil[0].endInclusive, 0.0001f)
        assertEquals(0.75f, hasil[1].start, 0.0001f)
        assertEquals(1f, hasil[1].endInclusive, 0.0001f)
    }

    @Test
    fun `rentang simpanan yang melewati durasi dijepit ke ujung bar`() {
        val rentang = listOf(RentangSimpanan(mulaiMs = 45_000, akhirMs = 120_000))
        val hasil = bagianRentang(rentang, durasi = 60_000)
        assertEquals(1, hasil.size)
        assertEquals(0.75f, hasil.first().start, 0.0001f)
        assertEquals(1f, hasil.first().endInclusive, 0.0001f)
    }

    @Test
    fun `rentang simpanan yang kosong tidak digambar`() {
        val rentang = listOf(
            RentangSimpanan(mulaiMs = 20_000, akhirMs = 20_000),
            RentangSimpanan(mulaiMs = 40_000, akhirMs = 30_000),
        )
        assertEquals(emptyList<ClosedFloatingPointRange<Float>>(), bagianRentang(rentang, durasi = 60_000))
    }
}
