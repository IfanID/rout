package com.rout.app.runningman.viu

/**
 * Pasca-pemrosesan teks hasil terjemahan mesin supaya terdengar seperti orang
 * Indonesia ngomong, bukan bahasa buku.
 *
 * Kamusnya tidak ditulis di sini, melainkan dibaca dari berkas SQLite lewat
 * [PembacaAturanTerjemahan] sebagai [AturanTerjemahan]. Yang tinggal di kode
 * cuma urutan penerapan dan bentuk penggantiannya.
 *
 * Urutan lapisan penting: tanda baca dulu, lalu istilah, sapaan, ragam santai,
 * dan kapitalisasi nama paling akhir supaya nama tetap rapi setelah semua
 * penggantian.
 */
internal object PascapemrosesanTerjemahan {

    /**
     * Teks satu baris cue yang sudah dirapikan. Baris kosong dikembalikan apa
     * adanya supaya pemanggilnya tidak perlu memeriksa lagi.
     */
    fun rapikan(teks: String, aturan: AturanTerjemahan): String {
        if (teks.isBlank()) return teks
        // Tanda baca dirapikan lebih dulu, baru frasa ambigu dibentengi, supaya
        // spasi sebelum tanda baca ikut dibersihkan walau di sebelah frasa yang
        // dibentengi (kalau dibentengi dulu, penanda benteng menghalangi).
        var hasil = rapikanTandaBaca(teks)
        val (dilindungi, peta) = bentengi(hasil, aturan.lindungi)
        hasil = gantiJagaHuruf(dilindungi, aturan.istilah)
        hasil = gantiJagaAwalKalimat(hasil, aturan.sapaan)
        hasil = renggangkanSangat(hasil)
        hasil = gantiJagaHuruf(hasil, aturan.ragam)
        hasil = gantiBaku(hasil, aturan.nama)
        return hiasiPartikel(bukaBenteng(hasil, peta), aturan)
    }

    // ── Partikel daerah ───────────────────────────────────────────────────

    // Partikel Jawa/Sunda disisipkan di akhir sebagian kalimat berita pendek
    // saja, supaya berbumbu daerah tanpa jadi berlebihan dan tidak menggantung
    // aneh di kalimat panjang atau berkoma. Pemilihannya diturunkan dari teks,
    // jadi kalimat yang sama selalu dapat partikel yang sama; jarak
    // kemunculannya diatur lewat kolom meta "partikel_jarak".
    private val ADA_PARTIKEL = Regex(
        """(?<![\p{L}\p{N}])(lho|loh|mah|atuh|euy|dong|sih|nih|deh|kok|kan)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE,
    )

    private const val KATA_MAKS_PARTIKEL = 6

    private fun hiasiPartikel(teks: String, aturan: AturanTerjemahan): String {
        if (aturan.partikel.isEmpty() || aturan.partikelJarak <= 0) return teks
        val isi = teks.trimEnd()
        if (isi.isEmpty() || !isi.endsWith(".") || isi.endsWith("...")) return teks
        if (ADA_PARTIKEL.containsMatchIn(isi)) return teks
        val badan = isi.dropLast(1).trim()
        if (badan.isEmpty() || badan.contains(',') || badan.split(' ').size > KATA_MAKS_PARTIKEL) {
            return teks
        }
        val sidik = isi.hashCode()
        if (Math.floorMod(sidik, aturan.partikelJarak) != 0) return teks
        val pilih = aturan.partikel[Math.floorMod(sidik / aturan.partikelJarak, aturan.partikel.size)]
        return isi.dropLast(1) + " $pilih." + teks.drop(isi.length)
    }

    // ── Benteng frasa ─────────────────────────────────────────────────────

    // Frasa yang dilindungi ditukar dulu dengan penanda unik supaya lapisan
    // penggantian tidak menyentuhnya. Setelah semua lapisan selesai, penanda
    // ditukar kembali dengan frasa aslinya, lengkap dengan besar-kecil huruf.
    // Dipakai untuk kata berambiguitas seperti "sedang" (ukuran) dan "tahu"
    // (makanan) yang kalau ikut disantai-kan jadi salah arti.
    private const val PENANDA_AWAL = '\uE000'
    private const val PENANDA_AKHIR = '\uE001'

    private fun bentengi(
        teks: String,
        aturan: List<GantiTerjemahan>,
    ): Pair<String, Map<String, String>> {
        if (aturan.isEmpty()) return teks to emptyMap()
        var s = teks
        val peta = mutableMapOf<String, String>()
        for (a in aturan) {
            val masukan = s
            s = a.pola.replace(masukan) { m ->
                val kunci = buildString {
                    append(PENANDA_AWAL)
                    append(peta.size)
                    append(PENANDA_AKHIR)
                }
                peta[kunci] = m.value
                kunci
            }
        }
        return s to peta
    }

    private fun bukaBenteng(teks: String, peta: Map<String, String>): String {
        var s = teks
        for ((kunci, asli) in peta) s = s.replace(kunci, asli)
        return s
    }

    // ── Tanda baca ────────────────────────────────────────────────────────

    // Spasi sebelum tanda baca dibuang. Lookbehind-nya memastikan spasi itu
    // memang datang setelah huruf/angka/tanda tutup, jadi tanda pisah dialog
    // seperti "- ..." tidak ikut terpotong jadi "-...".
    private val RAPAT_TANDA = Regex("""(?<=[\p{L}\p{N}»”’"')])[ \t]+(\.{3}|[,?!])""")
    private val RAPAT_TITIK = Regex("""(?<=[\p{L}\p{N}»”’"')])[ \t]+\.(?=\s|$)""")
    private val RAPAT_SPASI = Regex("""[ \t]{2,}""")

    private fun rapikanTandaBaca(teks: String): String {
        var s = RAPAT_TANDA.replace(teks) { it.groupValues[1] }
        s = RAPAT_TITIK.replace(s, ".")
        s = RAPAT_SPASI.replace(s, " ")
        return s
    }

    // ── Penggantian ───────────────────────────────────────────────────────

    /** Penggantian yang hasilnya selalu bentuk baku, besar-kecil aslinya diabaikan. */
    private fun gantiBaku(teks: String, aturan: List<GantiTerjemahan>): String {
        var s = teks
        for (a in aturan) s = a.pola.replace(s, Regex.escapeReplacement(a.ganti))
        return s
    }

    /**
     * Penggantian yang meniru besar-kecil huruf aslinya. "TIDAK" tetap "NGGAK",
     * "Tidak" tetap "Nggak" walau ada di tengah judul atau nama diri.
     *
     * Dipakai untuk istilah dan ragam, sebab kata berhuruf besar di tengah
     * baris biasanya penanda judul atau nama, jadi kapitalnya harus ikut
     * dipertahankan (contohnya "Tahun" di "Pesta Akhir Tahun" tetap "Taun").
     */
    private fun gantiJagaHuruf(teks: String, aturan: List<GantiTerjemahan>): String {
        var s = teks
        for (a in aturan) {
            s = a.pola.replace(s) { m ->
                val asli = m.value
                val huruf = asli.filter(Char::isLetter)
                when {
                    huruf.isNotEmpty() && huruf.all(Char::isUpperCase) -> a.ganti.uppercase()
                    asli.firstOrNull()?.isUpperCase() == true ->
                        a.ganti.replaceFirstChar { it.uppercase() }
                    else -> a.ganti
                }
            }
        }
        return s
    }

    /**
     * Penggantian yang hanya mengapitalkan kalau kata aslinya berhuruf besar
     * dan berada di awal kalimat, sehingga "Tidak" di awal baris jadi "Nggak".
     *
     * Dipakai untuk sapaan: kata yang selalu kapital di tengah kalimat seperti
     * "Anda" dan "Saya" dengan sendirinya turun jadi "kamu" dan "aku", sebab
     * keduanya tidak perlu kapital di tengah kalimat.
     */
    private fun gantiJagaAwalKalimat(teks: String, aturan: List<GantiTerjemahan>): String {
        var s = teks
        for (a in aturan) {
            val masukan = s
            s = a.pola.replace(masukan) { m ->
                val asli = m.value
                val huruf = asli.filter(Char::isLetter)
                when {
                    huruf.isNotEmpty() && huruf.all(Char::isUpperCase) -> a.ganti.uppercase()
                    asli.firstOrNull()?.isUpperCase() == true &&
                        awalKalimat(masukan, m.range.first) ->
                        a.ganti.replaceFirstChar { it.uppercase() }
                    else -> a.ganti
                }
            }
        }
        return s
    }

    // Tanda yang menandai awal kalimat baru, dipakai untuk memutuskan apakah
    // kata pengganti perlu dikapitalkan.
    private val PEMBUKA_KALIMAT = charArrayOf(
        '.', '!', '?', '…', '-', '—', ':', '"', '“', '‘', '«',
    )

    /** Benar kalau [posisi] di [teks] berada di awal baris atau setelah akhir kalimat. */
    private fun awalKalimat(teks: String, posisi: Int): Boolean {
        val sebelum = teks.substring(0, posisi).trimEnd(' ', '\t')
        return sebelum.isEmpty() || sebelum.last() in PEMBUKA_KALIMAT
    }

    // ── Ragam santai ──────────────────────────────────────────────────────

    // "sangat" dipindah ke belakang kata yang diterangkan karena "banget bagus"
    // salah urut, sedangkan "bagus banget" yang benar. Kalau kata berikutnya
    // kata ingkar, kata ingkarnya yang dipindah ("nggak sopan banget"), bukan
    // "banget tidak sopan".
    private val SANGAT_INGKAR = Regex(
        """(?<![\p{L}\p{N}])[Ss]angat[ \t]+(tidak|tak|bukan)[ \t]+(\p{L}+(?:-\p{L}+)*)""",
        RegexOption.IGNORE_CASE,
    )
    private val SANGAT = Regex(
        """(?<![\p{L}\p{N}])[Ss]angat[ \t]+([\p{L}]+(?:-[\p{L}]+)*)""",
    )

    private fun renggangkanSangat(teks: String): String {
        var s = SANGAT_INGKAR.replace(teks) { m ->
            val ingkar = kapitalBilaPerlu(m.value, m.groupValues[1])
            "$ingkar ${m.groupValues[2]} banget"
        }
        s = SANGAT.replace(s) { m ->
            kapitalBilaPerlu(m.value, m.groupValues[1]) + " banget"
        }
        return s
    }

    /** Kata [kata] dikapitalkan kalau teks acuannya berawal huruf besar. */
    private fun kapitalBilaPerlu(acuan: String, kata: String): String =
        if (acuan.firstOrNull()?.isUpperCase() == true) {
            kata.replaceFirstChar { it.uppercase() }
        } else {
            kata
        }
}
