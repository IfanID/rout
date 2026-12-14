package com.rout.app.player

import com.rout.app.data.runningman.GayaSubtitle

/** Satu track audio atau subtitle yang dilaporkan ExoPlayer. */
data class TrackPemutar(
    val id: Int,
    val nama: String,
)

/**
 * Satu rentang waktu yang datanya sudah ada di simpanan disk, dalam milidetik.
 *
 * Simpanan bisa berlubang, jadi bagian yang tersimpan tidak cukup diwakili satu
 * angka seperti penyangga memori.
 */
data class RentangSimpanan(
    val mulaiMs: Long,
    val akhirMs: Long,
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
    /** Akhir bagian yang sedang ditahan penyangga memori ExoPlayer. */
    val penyangga: Long = 0L,
    /**
     * Bagian yang datanya sudah tersimpan di disk. Terpisah dari [penyangga]
     * karena simpanannya hidup lebih lama daripada pemutarnya: ia tetap ada
     * setelah episode ditutup, dan bisa berlubang setelah lompatan jauh.
     */
    val penyanggaDisk: List<RentangSimpanan> = emptyList(),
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

/**
 * Bagian penyangga memori terhadap durasi, bernilai 0 sampai 1.
 *
 * Durasi belum diketahui saat aliran baru dibuka, jadi pembaginya dijaga: tanpa
 * durasi, penanda penyangganya tidak digambar sama sekali.
 */
internal fun bagianPenyangga(penyangga: Long, durasi: Long): Float =
    if (durasi > 0L) (penyangga.toDouble() / durasi).coerceIn(0.0, 1.0).toFloat() else 0f

/**
 * Rentang simpanan yang dipetakan ke panjang bar, bernilai 0 sampai 1.
 *
 * Rentang yang kosong atau terbalik dibuang: bar tidak boleh menggambar penanda
 * yang tidak punya arti, dan saat durasinya belum diketahui tidak ada satu pun
 * rentang yang bisa dihitung.
 */
internal fun bagianRentang(
    rentang: List<RentangSimpanan>,
    durasi: Long,
): List<ClosedFloatingPointRange<Float>> =
    if (durasi <= 0L) {
        emptyList()
    } else {
        rentang.mapNotNull { satu ->
            val mulai = (satu.mulaiMs.toDouble() / durasi).coerceIn(0.0, 1.0).toFloat()
            val akhir = (satu.akhirMs.toDouble() / durasi).coerceIn(0.0, 1.0).toFloat()
            if (akhir > mulai) mulai..akhir else null
        }
    }
