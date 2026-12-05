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
    /** Subtitle luar; Viu tidak memakainya karena track-nya menempel di HLS. */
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

/** Pemetaan aliran Viu jadi bahan pemutar bersama. */
fun AliranViu.keSumberMedia(): SumberMedia = SumberMedia(
    mutu = mutu.map { MutuMedia(label = it.label, url = it.url) },
    referer = referer,
    // Subtitle Viu menempel di HLS dan bahasa Inggris yang bertanda default;
    // Indonesia dipilih lebih dulu supaya penonton di sini tidak perlu menggantinya.
    bahasaSubtitleUtama = "id",
)
