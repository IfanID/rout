package com.rout.app.data.runningman.model

import java.time.LocalDate

/**
 * Satu episode yang bisa ditonton, beserta mutu gambar yang tersedia.
 *
 * Isinya datang dari abyss.to. [tanggal] diambil dari waktu unggah berkasnya,
 * bukan jadwal tayang SBS: yang dicatat abyss memang kapan videonya masuk,
 * dan tanggal itu yang paling dekat dengan kenyataan yang bisa dipastikan
 * dari sana.
 */
data class Episode(
    val nomor: Int,
    val tanggal: LocalDate,
    val ukuranMb: Int,
    val resolusi: List<String>,
    /**
     * Alamat halaman pemutarnya di abyss, dibuka di WebView. Berisi id
     * berkasnya, bukan id foldernya: yang punya video adalah berkasnya.
     */
    val pemutar: String,
    /** Benar kalau berkas videonya punya subtitle yang menempel di abyss. */
    val adaSubtitle: Boolean = false,
)
