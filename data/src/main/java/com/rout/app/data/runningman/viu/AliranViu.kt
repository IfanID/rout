package com.rout.app.data.runningman.viu

/**
 * Satu mutu gambar yang bisa diputar dari satu episode Viu.
 *
 * [label] diambil dari kunci jawaban Viu (`s240p` jadi `240p`) dan dipakai
 * sebagai nama pilihan di pemutar, sedangkan [url] sudah lengkap dan siap
 * diserahkan ke pemutar.
 */
data class MutuViu(
    val label: String,
    val url: String,
)

/**
 * Satu episode Viu yang sudah siap diputar tanpa WebView.
 *
 * [mutu] berisi alamat master playlist per mutu. Tiap master itu sekaligus
 * membawa track subtitle Viu, jadi pemutar tidak perlu alamat subtitle
 * terpisah. [referer] wajib ikut di setiap permintaan berkasnya. Yang menyusun
 * semuanya [ResolverViu] di modul ini, dan yang memutar pemutar Media3 di layar.
 */
data class AliranViu(
    val mutu: List<MutuViu>,
    val referer: String,
)
