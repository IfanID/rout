package com.rout.app.data.runningman.viu

import java.time.LocalDate

/**
 * Satu episode Running Man seperti yang terdaftar di Viu.
 *
 * [tahun] disimpan terpisah dari [tanggal] karena penomoran episode berlanjut
 * lintas tahun, sedangkan tanggal tayangnya bisa saja tidak dikirim sumbernya.
 * Kalau itu terjadi, tahun musimnya yang dipakai supaya episodenya tetap masuk
 * kelompok tahun yang benar, bukan jatuh ke kelompok tanpa tahun.
 */
data class EpisodeViu(
    val nomor: Int,
    /** Judul episode dari Viu, misalnya "Running Man - Episode 828". */
    val judul: String,
    val tahun: Int,
    /** Tanggal tayang, atau null kalau sumbernya tidak mengirimkannya. */
    val tanggal: LocalDate?,
    /** Alamat halaman episode di Viu, yang dipakai pemutarnya. */
    val tautan: String,
    /**
     * Id produk sisi pemutaran Viu. Bukan [tautan] dan bukan `product_id`: yang
     * ini yang diminta `/playback/distribute` untuk membentuk alamat berkasnya,
     * dan Viu mengirimkannya sekalian di daftar episode.
     */
    val ccsProductId: String,
    /** Alamat gambar sampulnya, kosong kalau sumbernya tidak mengirimkannya. */
    val sampul: String,
    val durasiDetik: Int,
    /**
     * Episode hanya bisa ditonton dengan akun Viu. Sumbernya `user_level` dari
     * Viu: nilainya 2 untuk episode berbayar, 0 untuk yang gratis.
     */
    val premium: Boolean = false,
) : java.io.Serializable
