package com.rout.app.runningman.episode.pemutar

import com.rout.app.data.runningman.GayaSubtitle

/** Satu track audio atau subtitle yang dilaporkan ExoPlayer. */
data class TrackPemutar(
    val id: Int,
    val nama: String,
)

/** Cara gambar video dipaskan ke kotaknya, mengikuti daftar skala pemutar. */
enum class SkalaPemutar {
    IKUT_BINGKAI,
    POTONG_PENUH,
    RENGGANG,
    ASLI,
}

/**
 * Seluruh keadaan satu pemutaran, satu sumber kebenaran untuk lapisan Compose.
 *
 * Lapisan UI tidak pernah menyentuh ExoPlayer langsung: ia membaca salinan
 * keadaan ini, dan perintah dikirim lewat fungsi [PemutarMedia]. Dengan begitu
 * tidak ada UI yang bergantung pada mesin pemutar, dan satu tempat saja yang
 * perlu diubah kalau mesinnya berganti.
 */
data class KeadaanPemutar(
    val siap: Boolean = false,
    val diputar: Boolean = false,
    val memuat: Boolean = true,
    val habis: Boolean = false,
    val galat: String? = null,
    val posisi: Long = 0L,
    val durasi: Long = 0L,
    val kecepatan: Float = 1f,
    val kendaliTampil: Boolean = true,
    val terkunci: Boolean = false,
    val judul: String = "",
    val trackAudio: List<TrackPemutar> = emptyList(),
    val trackSubtitle: List<TrackPemutar> = emptyList(),
    /**
     * Track terjemahan otomatis, dipisah dari [trackSubtitle] supaya tidak
     * bercampur dengan subtitle resmi sumbernya. Biasanya hanya berisi satu
     * track, atau kosong saat terjemahannya belum ada.
     */
    val trackTerjemahan: List<TrackPemutar> = emptyList(),
    val audioTerpilih: Int = -1,
    val subtitleTerpilih: Int = -1,
    val skala: SkalaPemutar = SkalaPemutar.IKUT_BINGKAI,
    /** Tampilan subtitle yang dipilih pemakai. */
    val gayaSubtitle: GayaSubtitle = GayaSubtitle(),
    /** Perilaku pemutar yang dipilih pemakai. */
    val setelan: SetelanPemutar = SetelanPemutar(),
    /** Teks subtitle yang sedang tampil, null kalau tidak ada. */
    val teksSubtitle: String? = null,
    val lebarVideo: Int = 0,
    val tinggiVideo: Int = 0,
    /** Label mutu dari abyss yang tersedia, misalnya 720p atau 1080p. */
    val daftarMutu: List<String> = emptyList(),
    /** Indeks mutu yang sedang dipakai di [daftarMutu]. */
    val mutuTerpilih: Int = 0,
)
