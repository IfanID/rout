package com.rout.app.runningman.viu

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Uji pasca-pemrosesan terjemahan.
 *
 * Tiap bagian aturan punya satu uji yang menandai janjinya: tanda baca dirapatkan
 * tanpa merusak tanda pisah dialog, sapaan diseragamkan, istilah acara
 * dilindungi, nama dikapitalkan, dan bentuk baku diganti ragam lisan.
 *
 * Kamus di uji ini sengaja kecil dan ditulis langsung, bukan dibaca dari berkas
 * `.db`, supaya yang diuji perilaku penggantiannya. Isi kamus aslinya diperiksa
 * terpisah terhadap korpus subtitle resmi.
 */
class PascapemrosesanTerjemahanTest {

    private val aturan = AturanTerjemahan(
        istilah = listOf(
            GantiTerjemahan.frasa("menjalankan pria", "Running Man"),
            GantiTerjemahan.frasa("orang yang berlari", "Running Man"),
        ),
        sapaan = listOf(
            GantiTerjemahan.frasa("kamu semua", "kalian"),
            GantiTerjemahan.frasa("anda", "kamu"),
            GantiTerjemahan.frasa("saya", "aku"),
        ),
        ragam = listOf(
            GantiTerjemahan.frasa("benar-benar", "bener-bener"),
            GantiTerjemahan.frasa("terima kasih", "makasih"),
            GantiTerjemahan.frasa("tidak", "nggak"),
            GantiTerjemahan.frasa("tak", "nggak"),
            GantiTerjemahan.frasa("sudah", "udah"),
            GantiTerjemahan.frasa("bagaimana", "gimana"),
            GantiTerjemahan.frasa("mengapa", "kenapa"),
            GantiTerjemahan.frasa("begitu", "gitu"),
            GantiTerjemahan.frasa("saja", "aja"),
            GantiTerjemahan.frasa("tahu", "tau"),
            GantiTerjemahan.frasa("lihat", "liat"),
            GantiTerjemahan.frasa("benar", "bener"),
            GantiTerjemahan.frasa("seperti", "kayak"),
            GantiTerjemahan.frasa("sedang", "lagi"),
            GantiTerjemahan.frasa("untuk", "buat"),
            GantiTerjemahan.frasa("harus", "mesti"),
            GantiTerjemahan.frasa("saat", "pas"),
            GantiTerjemahan.frasa("ayo", "yuk"),
            GantiTerjemahan.frasa("karena", "karna"),
            GantiTerjemahan.frasa("tahun", "taun"),
            GantiTerjemahan.frasa("suka", "demen"),
            GantiTerjemahan.frasa("makan", "maem"),
            GantiTerjemahan.frasa("keren", "kece"),
            GantiTerjemahan.frasa("kuno", "jadul"),
            GantiTerjemahan.frasa("berlebihan", "lebay"),
            GantiTerjemahan.frasa("berkhayal", "halu"),
        ),
        nama = listOf(
            GantiTerjemahan.frasa("chaeryeeong", "Chaeryeong"),
            GantiTerjemahan.frasa("jae seok", "Jae Seok"),
            GantiTerjemahan.frasa("seok jin", "Seok Jin"),
            GantiTerjemahan.frasa("haha", "Haha"),
        ),
        lindungi = listOf(
            GantiTerjemahan.frasa("ukuran sedang", "ukuran sedang"),
            GantiTerjemahan.frasa("sedang dan", "sedang dan"),
            GantiTerjemahan.frasa("saat ini", "saat ini"),
            GantiTerjemahan.frasa("tahu goreng", "tahu goreng"),
        ),
        // Partikel daerah diuji terpisah supaya uji lapisan lain tidak ikut
        // bergeser karena penyisipan partikel acak.
        partikel = emptyList(),
    )

    private fun rapikan(teks: String) = PascapemrosesanTerjemahan.rapikan(teks, aturan)

    @Test
    fun tandaBacaDirapatkanTanpaMerusakPisahDialog() {
        assertEquals("- Apa itu? - Iya.", rapikan("- Apa itu ? - Iya ."))
        // Spasi setelah tanda pisah dialog tidak boleh ikut terpotong.
        assertEquals(
            "- ...mutiara ajaib... - Apa itu?",
            rapikan("- ...mutiara ajaib... - Apa itu ?"),
        )
    }

    @Test
    fun spasiGandaDirapikan() {
        assertEquals("Halo semua.", rapikan("Halo   semua."))
    }

    @Test
    fun sapaanBakuJadiKamuDanAku() {
        assertEquals("Kamu bener.", rapikan("Anda benar."))
        assertEquals("Aku manusia.", rapikan("Saya manusia."))
        assertEquals("kamu tau", rapikan("anda tahu"))
    }

    @Test
    fun frasaAmbiguDilindungi() {
        assertEquals("Kami punya ukuran sedang.", rapikan("Kami punya ukuran sedang."))
        assertEquals("Sedang dan ekstra besar.", rapikan("Sedang dan ekstra besar."))
        assertEquals("nasi kepal tahu goreng", rapikan("nasi kepal tahu goreng"))
    }

    @Test
    fun sapaanKapitalHanyaDiAwalKalimat() {
        assertEquals("Kamu tau.", rapikan("Anda tahu."))
        assertEquals("Jadwal pribadi kamu.", rapikan("Jadwal pribadi Anda."))
        assertEquals("- Kamu tau?", rapikan("- Anda tahu?"))
    }

    @Test
    fun istilahAcaraDilindungi() {
        assertEquals("Running Man.", rapikan("Menjalankan pria."))
        assertEquals("Apa itu Running Man?", rapikan("Apa itu orang yang berlari?"))
    }

    @Test
    fun namaDikapitalkan() {
        assertEquals("Haha", rapikan("haha"))
        assertEquals("Chaeryeong", rapikan("Chaeryeeong"))
        assertEquals("Seok Jin datang.", rapikan("Seok jin datang."))
    }

    @Test
    fun bentukBakuJadiRagamLisan() {
        assertEquals("Nggak apa-apa.", rapikan("Tidak apa-apa."))
        assertEquals("Udah selesai.", rapikan("Sudah selesai."))
        assertEquals("Kenapa kamu gitu?", rapikan("Mengapa kamu begitu?"))
        assertEquals("Gimana?", rapikan("Bagaimana?"))
        assertEquals("Ini buat kamu.", rapikan("Ini untuk kamu."))
    }

    @Test
    fun sangatDipindahKeBelakangKataYangDiterangkan() {
        assertEquals("Tempat ini bagus banget.", rapikan("Tempat ini sangat bagus."))
        assertEquals("Bagus banget.", rapikan("Sangat bagus."))
        assertEquals("Nggak sopan banget.", rapikan("Sangat tidak sopan."))
        // Kata ulang berhubung harus pindah utuh, bukan terbelah di tanda hubung.
        assertEquals("Aku malu-malu banget.", rapikan("Saya sangat malu-malu."))
        assertEquals("Nggak sopan-santun banget.", rapikan("Sangat tidak sopan-santun."))
    }

    @Test
    fun kapitalHurufAsliDitiru() {
        assertEquals("NGGAK", rapikan("TIDAK"))
        assertEquals("Nggak", rapikan("Tidak"))
        assertEquals("nggak", rapikan("tidak"))
    }

    @Test
    fun hurufBesarDiTengahTetapDipertahankan() {
        // Kata berhuruf besar di tengah baris bisa penanda nama diri atau judul,
        // jadi kapitalnya tidak boleh ikut turun.
        assertEquals("Pesta Akhir Taun.", rapikan("Pesta Akhir Tahun."))
        assertEquals("Kuis Jangan Liat Sampai Akhir.", rapikan("Kuis Jangan Lihat Sampai Akhir."))
        assertEquals("Undangan Nggak Sesuai Rencana.", rapikan("Undangan Tidak Sesuai Rencana."))
        assertEquals("PERANG SERATUS TAUN", rapikan("PERANG SERATUS TAHUN"))
    }

    @Test
    fun barisKosongDibiarkan() {
        assertEquals("", rapikan(""))
        assertEquals("   ", rapikan("   "))
    }

    @Test
    fun kataUmumDanDaerahDisantaiKan() {
        assertEquals("Kamu mesti pergi.", rapikan("Kamu harus pergi."))
        assertEquals("Pas itu.", rapikan("Saat itu."))
        assertEquals("Karna hujan.", rapikan("Karena hujan."))
        assertEquals("Yuk maem.", rapikan("Ayo makan."))
        assertEquals("Aku demen ini.", rapikan("Aku suka ini."))
        assertEquals("Gaya ini jadul.", rapikan("Gaya ini kuno."))
        assertEquals("Jangan lebay.", rapikan("Jangan berlebihan."))
        assertEquals("Dia halu.", rapikan("Dia berkhayal."))
    }

    @Test
    fun saatIniTidakIkutDisantaiKan() {
        assertEquals("Saat ini aku sibuk.", rapikan("Saat ini aku sibuk."))
    }

    @Test
    fun partikelDaerahDisisipkanJarangDiKalimatBerita() {
        val berpartikel = AturanTerjemahan(
            istilah = emptyList(),
            sapaan = emptyList(),
            ragam = emptyList(),
            nama = emptyList(),
            lindungi = emptyList(),
            partikel = listOf("lho", "lho", "mah", "mah", "atuh", "euy"),
            partikelJarak = 8,
        )
        val rapikanBerpartikel = { t: String -> PascapemrosesanTerjemahan.rapikan(t, berpartikel) }

        assertEquals("Ini enak sekali lho.", rapikanBerpartikel("Ini enak sekali."))
        // Kalimat tanya tidak diberi partikel.
        assertEquals("Enak?", rapikanBerpartikel("Enak?"))
        // Baris yang sudah berpartikel tidak ditambah lagi.
        assertEquals("Ini enak sekali lho.", rapikanBerpartikel("Ini enak sekali lho."))
        // Kalimat berkoma atau panjang dibiarkan, partikelnya menggantung aneh.
        assertEquals("Aku pergi, kamu di rumah.", rapikanBerpartikel("Aku pergi, kamu di rumah."))
        assertEquals(
            "Ini kalimat yang panjangnya lebih dari enam kata.",
            rapikanBerpartikel("Ini kalimat yang panjangnya lebih dari enam kata."),
        )
    }
}
