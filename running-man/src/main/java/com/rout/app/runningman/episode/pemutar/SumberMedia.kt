package com.rout.app.runningman.episode.pemutar

import com.rout.app.data.runningman.abyss.AliranAbyss
import com.rout.app.data.runningman.viu.AliranViu

/** Satu mutu gambar yang bisa diputar, apa pun asal sumbernya. */
data class MutuMedia(
    val label: String,
    val url: String,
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
)

/**
 * Bahan satu pemutaran Media3, apa pun sumbernya.
 *
 * Abyss dan Viu sama-sama menyusun ini: abyss dari hasil bongkar halaman
 * pemutarnya, Viu dari jawaban distribute. Mesin pemutarnya tidak perlu tahu
 * asalnya, jadi satu kelas bisa melayani keduanya.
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

/** Pemetaan aliran abyss jadi bahan pemutar bersama. */
fun AliranAbyss.keSumberMedia(): SumberMedia = SumberMedia(
    mutu = mutu.map { MutuMedia(label = it.label, url = it.url) },
    referer = referer,
    subtitle = subtitle.map { SubtitleMedia(bahasa = it.bahasa, url = it.url) },
)

/**
 * Pemetaan aliran Viu jadi bahan pemutar bersama.
 *
 * [terjemahan] diisi track hasil terjemahan EN ke ID saat Viu belum punya
 * subtitle Indo resmi. Isinya disisipkan paling akhir supaya muncul di bawah
 * pada panel "Bahasa subtitle", dan tidak ditandai bawaan supaya tidak
 * menggantikan pilihan pemakai.
 */
fun AliranViu.keSumberMedia(terjemahan: SubtitleMedia? = null): SumberMedia = SumberMedia(
    mutu = mutu.map { MutuMedia(label = it.label, url = it.url) },
    referer = referer,
    subtitle = listOfNotNull(terjemahan),
    // Subtitle Viu menempel di HLS dan bahasa Inggris yang bertanda default;
    // Indonesia dipilih lebih dulu supaya penonton di sini tidak perlu menggantinya.
    bahasaSubtitleUtama = "id",
)
