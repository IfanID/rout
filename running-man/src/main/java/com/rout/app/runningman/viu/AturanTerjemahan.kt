package com.rout.app.runningman.viu

/**
 * Satu aturan penggantian teks hasil terjemahan.
 *
 * [pola] sudah dikompilasi saat aturan dimuat, bukan saat tiap baris cue
 * diproses, supaya penerjemahan ribuan baris tidak mengompilasi regex berulang.
 */
internal class GantiTerjemahan(
    val pola: Regex,
    val ganti: String,
) {
    companion object {
        private const val BATAS_KIRI = "(?<![\\p{L}\\p{N}])"
        private const val BATAS_KANAN = "(?![\\p{L}\\p{N}])"

        /** Frasa biasa, dicocokkan utuh sebagai satu kata atau rangkaian kata. */
        fun frasa(cocok: String, ganti: String) =
            GantiTerjemahan(
                Regex(BATAS_KIRI + Regex.escape(cocok) + BATAS_KANAN, RegexOption.IGNORE_CASE),
                ganti,
            )

        /** Pola regex mentah, untuk aturan yang tak bisa ditulis sebagai frasa biasa. */
        fun pola(cocok: String, ganti: String) =
            GantiTerjemahan(Regex(cocok, RegexOption.IGNORE_CASE), ganti)
    }
}

/**
 * Seluruh aturan pasca-pemrosesan, dikelompokkan menurut cara penerapannya.
 *
 * [istilah] dan [nama] hasil penggantiannya selalu bentuk baku, sedangkan
 * [sapaan] dan [ragam] meniru besar-kecil huruf aslinya. [lindungi] adalah
 * frasa yang dibentengi dari semua penggantian, dipakai untuk kata yang punya
 * arti lain. [partikel] adalah partikel daerah (Jawa/Sunda) yang disisipkan di
 * akhir kalimat berita. Isinya dibaca dari berkas SQLite di
 * [PembacaAturanTerjemahan], bukan ditulis di kode.
 */
internal class AturanTerjemahan(
    val istilah: List<GantiTerjemahan>,
    val sapaan: List<GantiTerjemahan>,
    val ragam: List<GantiTerjemahan>,
    val nama: List<GantiTerjemahan>,
    val lindungi: List<GantiTerjemahan>,
    val partikel: List<String>,
    /** Rata-rata satu partikel tiap sekian kalimat berita; 0 mematikannya. */
    val partikelJarak: Int = 10,
) {
    companion object {
        /** Tanpa aturan apa pun; dipakai uji yang hanya memeriksa struktur VTT. */
        val KOSONG = AturanTerjemahan(
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
            emptyList(),
        )
    }
}
