package com.rout.app.data.runningman.model

/** Satu anggota, baik yang masih aktif maupun yang sudah keluar. */
data class Anggota(
    val kunci: String,
    val latin: String,
    val hangul: String,
    val aktif: Boolean,
    val keluar: String?,
    val karier: List<String>,
)
