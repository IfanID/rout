package com.rout.app.data.runningman.abyss

/**
 * Satu mutu gambar yang bisa diputar dari satu episode abyss.
 *
 * [label] diambil apa adanya dari abyss (`480p`, `720p`, `1080p`) dan dipakai
 * sebagai nama pilihan di pemutar. [ukuran] dalam byte dipakai menyusun token
 * alamat, sedangkan [url] sudah lengkap dan siap diserahkan ke pemutar.
 */
data class MutuAbyss(
    val label: String,
    val resId: Int,
    val ukuran: Long,
    val url: String,
)

/** Satu berkas subtitle abyss beserta nama bahasanya. */
data class SubtitleAbyss(
    val bahasa: String,
    val url: String,
)

/**
 * Satu episode abyss yang sudah siap diputar tanpa WebView.
 *
 * Isinya hasil dekripsi halaman pemutar: daftar mutu, subtitle, dan perujuk
 * yang wajib ikut di setiap permintaan berkas videonya. Yang menyusunnya
 * [ResolverAbyss] di modul ini, dan yang memutar pemutar Media3 di layar.
 */
data class AliranAbyss(
    val mutu: List<MutuAbyss>,
    val subtitle: List<SubtitleAbyss>,
    val referer: String,
)
