package com.rout.app.data.runningman.sbs.vod

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji pembacaan jawaban arsip VOD SBS, tanpa memanggil jaringan.
 *
 * Bentuk jawabannya mengikuti jawaban sungguhan: daftar seluruh arsip di `list`
 * dan detail putar di `vod.source.mediasource`. Yang diuji cuma pemetaannya ke
 * [EpisodeSbs] dan [HasilAliranSbs], bukan pemanggilan SBS.
 */
class ResolverSbsTest {

    private fun contoh(nama: String): String {
        val aliran = checkNotNull(javaClass.classLoader?.getResourceAsStream(nama)) {
            "Berkas uji $nama tidak ada"
        }
        return aliran.bufferedReader().use { it.readText() }
    }

    private fun putar(
        label: String,
        service: String = "Y",
        url: String = "https://contoh/$label.m3u8",
        gratis: Boolean? = null,
    ): String {
        val penanda = if (gratis == null) "" else ",\"free\":$gratis"
        return """{"vod":{"info":{"service_yn":"$service"$penanda},"source":{"mediasource":""" +
            """{"quality":"$label","mediaurl":"$url"}}}}"""
    }

    @Test
    fun bacaDaftarMelewatiBarisRusakDanMenandaiSpesial() {
        val daftar = ResolverSbs.bacaDaftar(contoh("sbs-daftar.json"))

        // Enam baris di berkas uji; yang tanpa `mediaid` dan tanpa nomor dilewati.
        assertEquals(4, daftar.size)
        assertEquals(listOf(279, 278, 277, 1), daftar.map { it.nomor })
        assertEquals("22000155405", daftar.first().mdaId)
        assertEquals("런닝맨 X 2015 2탄", daftar.first().judul)
        assertEquals(LocalDate.of(2015, 12, 27), daftar.first().tanggal)

        // Sampul dari endpoint ini sudah absolut; baris tanpa gambar tetap ikut
        // dengan alamat kosong.
        assertEquals(
            "https://img2.sbs.co.kr/img/sbs_cms/SR/2017/12/21/SR85078731_w1280_h720.JPG",
            daftar.first().gambar,
        )
        assertEquals("", daftar[1].gambar)

        // Nomor 1 dipakai episode khusus 2022, bukan episode 2010: penandanya
        // yang memisahkan keduanya.
        assertEquals(listOf(false, false, false, true), daftar.map { it.spesial })

        // Penanda gratis datang dari `free`; baris yang tidak menyebutkannya
        // dianggap gratis, bukan dicap berbayar tanpa dasar.
        assertEquals(listOf(true, true, false, true), daftar.map { it.gratis })
    }

    @Test
    fun bacaDaftarMenolakJawabanYangTidakDikenal() {
        assertTrue(ResolverSbs.bacaDaftar("bukan json").isEmpty())
        assertTrue(ResolverSbs.bacaDaftar("""{"list":{}}""").isEmpty())
        assertTrue(ResolverSbs.bacaDaftar("""{"media":{}}""").isEmpty())
    }

    @Test
    fun bacaSumberMengambilMutuDanPerujuk() {
        val hasil = ResolverSbs.bacaSumber(putar("720p"))

        val siap = hasil as HasilAliranSbs.Siap
        assertEquals(listOf("720p"), siap.mutu.map { it.label })
        assertEquals("https://contoh/720p.m3u8", siap.mutu.single().url)
        assertEquals(RefererSbs, siap.referer)
    }

    @Test
    fun bacaSumberMenandaiEpisodePratinjau() {
        // Episode yang tidak gratis cuma dilayani sebagai cuplikan satu menit,
        // dan `free` di jawaban detail inilah penanda yang dipakai pemutar.
        val pratinjau = ResolverSbs.bacaSumber(putar("1080p", gratis = false))
        assertTrue((pratinjau as HasilAliranSbs.Siap).pratinjau)

        val bebas = ResolverSbs.bacaSumber(putar("720p", gratis = true))
        assertFalse((bebas as HasilAliranSbs.Siap).pratinjau)

        // Penanda yang tidak disebutkan tidak dicap pratinjau tanpa dasar.
        val tanpaPenanda = ResolverSbs.bacaSumber(putar("720p"))
        assertFalse((tanpaPenanda as HasilAliranSbs.Siap).pratinjau)
    }

    @Test
    fun gabungMutuMembawaPenandaPratinjau() {
        // Dua permintaan mutu menyentuh episode yang sama; satu saja yang
        // bilang pratinjau sudah cukup untuk menandai hasil gabungannya.
        val campuran = ResolverSbs.gabungMutu(
            listOf(
                ResolverSbs.bacaSumber(putar("1080p", url = "https://contoh/a.m3u8", gratis = false)),
                ResolverSbs.bacaSumber(putar("480p", url = "https://contoh/b.m3u8", gratis = true)),
            ),
        )
        assertTrue((campuran as HasilAliranSbs.Siap).pratinjau)

        val bebas = ResolverSbs.gabungMutu(
            listOf(ResolverSbs.bacaSumber(putar("720p", gratis = true))),
        )
        assertFalse((bebas as HasilAliranSbs.Siap).pratinjau)
    }

    @Test
    fun bacaSumberMenganggapPenolakanSebagaiTakTersedia() {
        // `service_yn` bukan `Y` berarti SBS mengenal episodenya tetapi menolak
        // melayaninya, dan itu beda dari jawaban yang tidak terbaca.
        assertEquals(
            HasilAliranSbs.TakTersedia,
            ResolverSbs.bacaSumber(putar("720p", service = "N")),
        )
        assertEquals(
            HasilAliranSbs.TakTersedia,
            ResolverSbs.bacaSumber(putar("720p", url = "")),
        )
        assertEquals(HasilAliranSbs.TakTersedia, ResolverSbs.bacaSumber("""{"vod":{}}"""))
    }

    @Test
    fun bacaSumberMenganggapJawabanRusakSebagaiGagal() {
        // Jawaban yang tidak terbaca beda dari penolakan: yang rusak bisa
        // membaik saat dicoba lagi, yang ditolak tidak.
        assertEquals(HasilAliranSbs.Gagal, ResolverSbs.bacaSumber("bukan json"))
        assertEquals(HasilAliranSbs.Gagal, ResolverSbs.bacaSumber("""{"bukan":"vod"}"""))
    }

    @Test
    fun gabungMutuMembuangLabelYangSama() {
        // Episode yang baru tayang menjawab 1080p untuk kedua permintaan, jadi
        // label yang sama muncul dua kali dan hanya satu yang dipakai.
        val hasil = ResolverSbs.gabungMutu(
            listOf(
                ResolverSbs.bacaSumber(putar("1080p", url = "https://contoh/a.m3u8")),
                ResolverSbs.bacaSumber(putar("1080p", url = "https://contoh/b.m3u8")),
            ),
        )

        val siap = hasil as HasilAliranSbs.Siap
        assertEquals(1, siap.mutu.size)
        assertEquals("https://contoh/a.m3u8", siap.mutu.single().url)
    }

    @Test
    fun gabungMutuMengutamakanMutuYangTersedia() {
        // Satu permintaan menjawab penolakan, yang lain berhasil: hasilnya tetap
        // siap, bukan tak tersedia.
        val hasil = ResolverSbs.gabungMutu(
            listOf(
                ResolverSbs.bacaSumber(putar("480p")),
                HasilAliranSbs.TakTersedia,
            ),
        )

        assertEquals(1, (hasil as HasilAliranSbs.Siap).mutu.size)
    }

    @Test
    fun gabungMutuMemisahkanTakTersediaDariGagal() {
        assertEquals(
            HasilAliranSbs.TakTersedia,
            ResolverSbs.gabungMutu(listOf(HasilAliranSbs.TakTersedia, HasilAliranSbs.Gagal)),
        )
        assertEquals(
            HasilAliranSbs.Gagal,
            ResolverSbs.gabungMutu(listOf(HasilAliranSbs.Gagal, HasilAliranSbs.Gagal)),
        )
    }

    @Test
    fun bacaDaftarMelewatiTanggalYangBentuknyaAneh() {
        val daftar = ResolverSbs.bacaDaftar(
            """{"list":[{"mediaid":"1","broaddate":"7/12/2015",""" +
                """"content":{"contentnumber":7,"contenttitle":"x","division":""}}]}""",
        )

        assertEquals(1, daftar.size)
        assertNull(daftar.single().tanggal)
        assertNull(daftar.single().tahun)
    }

    @Test
    fun bacaPratinjauMembacaPenandaDariJawabanDetail() {
        // Pemeriksaan batas daftar cuma butuh penanda ini, bukan seluruh daftar
        // mutunya.
        assertTrue(ResolverSbs.bacaPratinjau(putar("720p", gratis = false))!!)
        assertFalse(ResolverSbs.bacaPratinjau(putar("720p", gratis = true))!!)

        // Penanda yang tidak disebutkan tidak dicap pratinjau tanpa dasar, dan
        // jawaban yang tidak terbaca tidak bisa dipakai memutuskan apa pun.
        assertFalse(ResolverSbs.bacaPratinjau(putar("720p"))!!)
        assertNull(ResolverSbs.bacaPratinjau("bukan json"))
        assertNull(ResolverSbs.bacaPratinjau("""{"bukan":"vod"}"""))
        assertNull(ResolverSbs.bacaPratinjau("""{"vod":{}}"""))
    }

    @Test
    fun tambalBatasPratinjauMenandaiBarisYangMelesetDiBatas() {
        // Daftar menandai 780–783 gratis padahal jawaban detailnya berbayar;
        // yang benar-benar gratis barisnya 779 dan yang lama.
        val daftar = listOf(
            episode("831", 831, gratis = false),
            episode("784", 784, gratis = false),
            episode("783", 783, gratis = true),
            episode("782", 782, gratis = true),
            episode("781", 781, gratis = true),
            episode("780", 780, gratis = true),
            episode("779", 779, gratis = true),
            episode("700", 700, gratis = true),
        )

        val hasil = ResolverSbs.tambalBatasPratinjau(daftar, diperiksa = 4)
        assertEquals(listOf(831, 784, 783, 782, 781, 780, 779, 700), hasil.map { it.nomor })
        assertEquals(
            listOf(false, false, false, false, false, false, true, true),
            hasil.map { it.gratis },
        )
    }

    @Test
    fun tambalBatasPratinjauTidakMenyentuhYangSudahBenar() {
        val daftar = listOf(
            episode("831", 831, gratis = false),
            episode("830", 830, gratis = true),
            episode("779", 779, gratis = true),
        )

        // Tidak ada baris yang perlu ditambal: penandanya sudah cocok.
        assertSame(daftar, ResolverSbs.tambalBatasPratinjau(daftar, diperiksa = 0))

        // Baris pertama sudah tertulis gratis berarti tidak ada ujung berbayar
        // yang bisa dilebarkan, walau pemeriksaannya bilang berbayar.
        val dariAtas = listOf(episode("831", 831, gratis = true), episode("830", 830, gratis = true))
        assertSame(dariAtas, ResolverSbs.tambalBatasPratinjau(dariAtas, diperiksa = 2))

        // Hasil pemeriksaan yang kelebihan tidak boleh melewati ujung daftar.
        val pendek = listOf(
            episode("831", 831, gratis = false),
            episode("830", 830, gratis = true),
        )
        val hasil = ResolverSbs.tambalBatasPratinjau(pendek, diperiksa = 9)
        assertEquals(listOf(false, false), hasil.map { it.gratis })
    }

    /** Episode contoh tanpa tanggal: yang diuji cuma penanda gratisnya. */
    private fun episode(mdaId: String, nomor: Int, gratis: Boolean): EpisodeSbs =
        EpisodeSbs(
            mdaId = mdaId,
            nomor = nomor,
            judul = "contoh",
            tanggal = null,
            gambar = "",
            gratis = gratis,
        )
}
