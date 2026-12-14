package com.rout.app.player

/** Satu mutu gambar yang bisa diputar, apa pun asal sumbernya. */
data class MutuMedia(
    val label: String,
    val url: String,
    /**
     * Ukuran berkas mutu ini dalam byte, kalau sumbernya berupa satu berkas
     * utuh. Negatif berarti sumbernya terbagi jadi banyak segmen seperti HLS,
     * dan ukurannya hanya diketahui dari playlist.
     */
    val ukuran: Long = -1L,
)

/** Satu berkas subtitle luar, untuk sumber yang tidak menempelkan track-nya. */
data class SubtitleMedia(
    val bahasa: String,
    val url: String,
    /**
     * Ditandai sebagai track bawaan pemutar. Track HLS Viu yang resmi memang
     * bawaan, sedangkan track hasil terjemahan tidak boleh merebut pilihan
     * pemakai, jadi nilainya berbeda.
     */
    val bawaan: Boolean = true,
    /** Kode bahasa untuk pemilihan otomatis, misalnya `id`. */
    val bahasaKode: String? = null,
    /**
     * Jenis berkas subtitle, misalnya `text/vtt` atau `application/x-subrip`.
     * Null berarti VTT, jenis yang memang dipakai sumber resmi Viu.
     */
    val jenis: String? = null,
)

/**
 * Bahan satu pemutaran Media3, apa pun sumbernya.
 *
 * Abyss dan Viu sama-sama menyusun ini di modul pemanggilnya; mesin pemutarnya
 * tidak perlu tahu asalnya, jadi satu kelas bisa melayani keduanya.
 */
data class SumberMedia(
    val mutu: List<MutuMedia>,
    /** Perujuk yang wajib ikut di setiap permintaan berkas. */
    val referer: String,
    /**
     * Subtitle luar; Viu memakainya untuk track hasil terjemahan, karena
     * track subtitle resminya menempel di HLS.
     */
    val subtitle: List<SubtitleMedia> = emptyList(),
    /**
     * Kode bahasa subtitle yang dipilih lebih dulu, misalnya `id`.
     *
     * Viu menempelkan track subtitle di HLS-nya, dan yang bertanda default di
     * sana adalah bahasa Inggris. Pemutar menyetel ini supaya subtitle Indonesia
     * yang terpilih sejak awal, tanpa mengunci pilihan pemakainya.
     */
    val bahasaSubtitleUtama: String? = null,
)

/**
 * Menyingkirkan mutu yang labelnya sama.
 *
 * Abyss mengirim satu resolusi lebih dari sekali, yaitu salinan di node berbeda
 * dengan ukuran berbeda. Di panel pemutar pilihan seperti itu tampak ganda dan
 * tidak ada gunanya; yang dipertahankan hanya entri pertama tiap label, karena
 * itulah berkas utama yang dipakai sumbernya. Penyaringan ini dipasang di bahan
 * pemutar bersama, jadi berlaku untuk semua sumber, bukan hanya abyss.
 */
internal fun SumberMedia.tanpaMutuGanda(): SumberMedia {
    val sudah = HashSet<String>(mutu.size)
    val bersih = mutu.filter { sudah.add(it.label.trim().lowercase()) }
    return if (bersih.size == mutu.size) this else copy(mutu = bersih)
}
