package com.rout.app.runningman.viu

import com.rout.app.data.runningman.viu.EpisodeViu

/**
 * Indeks baris satu episode di daftar malas halaman Episode by.viu, atau null
 * kalau episodenya tidak ada di daftar.
 *
 * Urutannya meniru persis cara halaman itu menyusun barisnya: satu baris kepala,
 * lalu tiap tahun yang berjudul dan isinya (tahun yang tertutup cuma menyisakan
 * judulnya), dan akhirnya penutup yang tidak dihitung karena berada setelah
 * semua episode.
 *
 * Dipisah dari halaman supaya bisa diuji tanpa Compose. Ini juga satu-satunya
 * tempat angka indeks itu ditulis: kalau susunan baris halamannya berubah, fungsi
 * ini ikut disesuaikan.
 */
internal fun indeksBarisViu(
    perTahun: Map<Int, List<EpisodeViu>>,
    tahunTertutup: Set<Int>,
    nomor: Int,
): Int? {
    var indeks = 1 // Baris kepala di ujung atas daftar.

    for ((tahun, isiTahun) in perTahun) {
        indeks += 1 // Judul tahun selalu tampil, tertutup atau terbuka.
        if (tahun in tahunTertutup) continue
        val posisi = isiTahun.indexOfFirst { it.nomor == nomor }
        if (posisi >= 0) return indeks + posisi
        indeks += isiTahun.size
    }

    return null
}
