package com.rout.app.data.runningman.model

import java.time.LocalDate

/** Satu klip pendek, bagian dari sebuah episode. */
data class Klip(
    val id: String,
    val judul: String,
    val nomorEpisode: Int,
    val tanggal: LocalDate,
    val detik: Int,
    /** Nilai pembanding untuk urutan terpopuler. */
    val populer: Int,
)
