package com.rout.app.data.runningman.model

import java.time.LocalDate

/**
 * Satu klip pendek, bagian dari sebuah episode.
 *
 * Nomor episode dan tanggalnya boleh kosong. Klip lama dari 2010 belum punya
 * nomor episode di SBS, dan sebagian tanggalnya tidak terbaca; membiarkannya
 * null lebih benar daripada mengarang angka nol atau tanggal yang tidak ada.
 */
data class Klip(
    val id: String,
    val judul: String,
    val nomorEpisode: Int?,
    val tanggal: LocalDate?,
    val detik: Int,
    /** Alamat thumbnail 16:9, sudah dipaksa jadi `https`. */
    val gambar: String?,
)
