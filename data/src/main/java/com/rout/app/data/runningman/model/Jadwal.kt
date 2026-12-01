package com.rout.app.data.runningman.model

import java.time.LocalDate

/** Jadwal tayang satu episode. Jam disimpan dalam KST; WIB dihitung darinya. */
data class Jadwal(
    val nomor: Int,
    val tanggal: LocalDate,
    val jamKst: Int,
    val menit: Int,
    val selisihWib: Int,
)
