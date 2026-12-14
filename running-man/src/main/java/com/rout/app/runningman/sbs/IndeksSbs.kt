package com.rout.app.runningman.sbs

import com.rout.app.data.runningman.sbs.vod.EpisodeSbs

/**
 * Indeks baris satu episode di daftar malas halaman Arsip SBS, atau null kalau
 * episodenya tidak ada di daftar.
 *
 * Urutannya meniru persis cara halaman itu menyusun barisnya: satu baris kepala,
 * lalu tiap tahun yang berjudul dan isinya (tahun yang tertutup cuma menyisakan
 * judulnya), lalu kelompok tanpa tanggal, dan akhirnya penutup yang tidak dihitung
 * karena berada setelah semua episode.
 *
 * Dipisah dari halaman supaya bisa diuji tanpa Compose. Ini juga satu-satunya
 * tempat angka indeks itu ditulis: kalau susunan baris halamannya berubah, fungsi
 * ini ikut disesuaikan.
 */
internal fun indeksBarisSbs(
    perTahun: Map<Int, List<EpisodeSbs>>,
    tanpaTahun: List<EpisodeSbs>,
    tahunTertutup: Set<Int>,
    mdaId: String,
): Int? {
    var indeks = 1 // Baris kepala di ujung atas daftar.

    for ((tahun, isiTahun) in perTahun) {
        indeks += 1 // Judul tahun selalu tampil, tertutup atau terbuka.
        if (tahun in tahunTertutup) continue
        val posisi = isiTahun.indexOfFirst { it.mdaId == mdaId }
        if (posisi >= 0) return indeks + posisi
        indeks += isiTahun.size
    }

    if (tanpaTahun.isNotEmpty()) {
        indeks += 1 // Label "Tanpa tanggal tayang".
        val posisi = tanpaTahun.indexOfFirst { it.mdaId == mdaId }
        if (posisi >= 0) return indeks + posisi
    }

    return null
}
