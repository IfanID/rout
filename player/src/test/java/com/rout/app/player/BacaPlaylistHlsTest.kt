package com.rout.app.player

import org.junit.Assert.assertEquals
import org.junit.Test

class BacaPlaylistHlsTest {

    private fun segmen(jumlah: Int, durasiMs: Long = 6_000): List<SegmenHls> =
        (0 until jumlah).map { indeks ->
            SegmenHls(
                url = "segmen$indeks.ts",
                mulaiMs = indeks * durasiMs,
                durasiMs = durasiMs,
            )
        }

    @Test
    fun `batas di tengah segmen memilih segmen yang memuatnya`() {
        val daftar = segmen(jumlah = 5)
        // Batas 14.000 jatuh di segmen ketiga (12.000-18.000).
        assertEquals(2, indeksSelepasBatas(daftar, batasMs = 14_000, mulai = 0))
    }

    @Test
    fun `batas tepat di ujung segmen memilih segmen berikutnya`() {
        val daftar = segmen(jumlah = 5)
        // Ujung segmen pertama tepat 6.000: tidak perlu diulang.
        assertEquals(1, indeksSelepasBatas(daftar, batasMs = 6_000, mulai = 0))
    }

    @Test
    fun `batas sebelum segmen pertama memilih segmen pertama`() {
        val daftar = segmen(jumlah = 5)
        assertEquals(0, indeksSelepasBatas(daftar, batasMs = 0, mulai = 0))
    }

    @Test
    fun `indeks yang sudah lewat tidak pernah mundur`() {
        val daftar = segmen(jumlah = 5)
        assertEquals(3, indeksSelepasBatas(daftar, batasMs = 6_000, mulai = 3))
    }

    @Test
    fun `batas melewati seluruh segmen menghasilkan indeks di ujung`() {
        val daftar = segmen(jumlah = 5)
        assertEquals(5, indeksSelepasBatas(daftar, batasMs = 60_000, mulai = 0))
    }

    @Test
    fun `daftar kosong tidak menghasilkan indeks`() {
        assertEquals(0, indeksSelepasBatas(emptyList(), batasMs = 10_000, mulai = 0))
    }

    @Test
    fun `segmen tanpa byterange memakai seluruh berkas`() {
        val isi = """
            #EXTM3U
            #EXT-X-TARGETDURATION:6
            #EXTINF:6.000,
            seg0.ts
            #EXTINF:6.000,
            seg1.ts
        """.trimIndent()

        val hasil = BacaPlaylistHls.segmenDari(isi, "https://cdn.example/playlist.m3u8")

        assertEquals(2, hasil.size)
        assertEquals("https://cdn.example/seg0.ts", hasil[0].url)
        assertEquals(0L, hasil[0].posisi)
        assertEquals(-1L, hasil[0].panjang)
        assertEquals(6_000L, hasil[1].mulaiMs)
    }

    @Test
    fun `byterange memakai offset yang ditulis`() {
        val isi = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="https://cdn.example/getkey?sn=1"
            #EXTINF:6.006,
            #EXT-X-BYTERANGE:390480@0
            output.ts?sign=a
            #EXTINF:6.006,
            #EXT-X-BYTERANGE:324304@390480
            output.ts?sign=b
        """.trimIndent()

        val hasil = BacaPlaylistHls.segmenDari(isi, "https://cdn.example/vod/playlist.m3u8")

        assertEquals(2, hasil.size)
        // Kueri dibuang saat menghitung jalur relatif, kecuali yang ada di dalamnya.
        assertEquals("https://cdn.example/vod/output.ts?sign=a", hasil[0].url)
        assertEquals(0L, hasil[0].posisi)
        assertEquals(390_480L, hasil[0].panjang)
        assertEquals(390_480L, hasil[1].posisi)
        assertEquals(324_304L, hasil[1].panjang)
    }

    @Test
    fun `byterange tanpa offset menyambung segmen sebelumnya pada berkas yang sama`() {
        val isi = """
            #EXTM3U
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:100@0
            output.ts
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:200
            output.ts
        """.trimIndent()

        val hasil = BacaPlaylistHls.segmenDari(isi, "https://cdn.example/playlist.m3u8")

        assertEquals(0L, hasil[0].posisi)
        assertEquals(100L, hasil[1].posisi)
        assertEquals(200L, hasil[1].panjang)
    }

    @Test
    fun `offset tanpa byterange berlanjut walau kueri tanda tangannya berganti`() {
        val isi = """
            #EXTM3U
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:100@0
            output.ts?sign=a
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:200
            output.ts?sign=b
        """.trimIndent()

        val hasil = BacaPlaylistHls.segmenDari(isi, "https://cdn.example/playlist.m3u8")

        assertEquals(100L, hasil[1].posisi)
    }

    @Test
    fun `berkas baru mengulang perhitungan offset dari nol`() {
        val isi = """
            #EXTM3U
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:100@0
            satu.ts
            #EXTINF:6.000,
            #EXT-X-BYTERANGE:50
            dua.ts
        """.trimIndent()

        val hasil = BacaPlaylistHls.segmenDari(isi, "https://cdn.example/playlist.m3u8")

        assertEquals(0L, hasil[0].posisi)
        assertEquals(0L, hasil[1].posisi)
    }
}
