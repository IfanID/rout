package com.rout.app.data.runningman.sbs.vod

/**
 * Satu mutu gambar yang bisa diputar dari satu episode SBS.
 *
 * [label] datang dari jawaban SBS (`720p`, `480p`) dan dipakai sebagai nama
 * pilihan di panel mutu pemutar, sedangkan [url] sudah lengkap dan siap
 * diserahkan ke pemutar.
 */
data class MutuSbs(
    val label: String,
    val url: String,
)

/**
 * Hasil meminta aliran putar satu episode SBS.
 *
 * Tiga keadaannya sengaja dipisah. [TakTersedia] berarti SBS mengenal
 * episodenya tetapi menolak melayaninya (`service_yn` bukan `Y`), dan itu beda
 * dari [Gagal] yang berarti permintaannya tidak sampai atau jawabannya tidak
 * terbaca. Kalimat yang ditampilkan ke pemakai pun berbeda.
 *
 * [Siap] membawa [referer] sekalian, sebab perujuk itu wajib ikut di setiap
 * permintaan berkas dan pemanggilnya tidak perlu tahu dari mana asalnya.
 *
 * [pratinjau] menandai episode yang oleh SBS cuma dilayani sebagai cuplikan
 * satu menit, bukan episode penuh. Daftar arsip memang sudah punya penanda
 * sendiri, tetapi penanda itu tidak akurat; jawaban detail yang dipakai di sini.
 */
sealed interface HasilAliranSbs {
    data class Siap(
        val mutu: List<MutuSbs>,
        val referer: String,
        val pratinjau: Boolean = false,
    ) : HasilAliranSbs
    data object TakTersedia : HasilAliranSbs
    data object Gagal : HasilAliranSbs
}
