package com.rout.app.data.runningman.model

/**
 * Satu anggota, baik yang masih aktif maupun yang sudah keluar.
 *
 * [foto] berisi URL gambarnya. Dua anggota yang fotonya hanya ada di repo
 * rout-web dibiarkan null, gambarnya dibundel di aplikasi.
 *
 * [kredit] wajib diisi kalau fotonya bukan milik SBS, karena lisensi Creative
 * Commons meminta nama fotografer dan lisensinya ikut disebut.
 */
data class Anggota(
    val kunci: String,
    val latin: String,
    val hangul: String,
    val aktif: Boolean,
    val keluar: String?,
    val karier: List<String>,
    val foto: String? = null,
    val sapaan: String? = null,
    val deskripsi: List<String> = emptyList(),
    val kredit: String? = null,
)
