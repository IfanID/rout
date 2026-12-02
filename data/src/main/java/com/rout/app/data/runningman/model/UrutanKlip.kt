package com.rout.app.data.runningman.model

/**
 * Urutan daftar klip yang bisa dipilih pemakai.
 *
 * Urutannya bukan hitungan di HP, melainkan milik SBS: [TERPOPULER] meminta
 * dataset yang sudah disusun SBS, jadi nilai [sort] diteruskan apa adanya ke
 * parameter `sort` permintaannya.
 */
enum class UrutanKlip(val sort: String) {
    TERBARU("new"),
    TERLAMA("old"),
    TERPOPULER("top"),
}
