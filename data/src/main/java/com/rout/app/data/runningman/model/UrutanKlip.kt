package com.rout.app.data.runningman.model

/** Urutan daftar klip yang bisa dipilih pemakai. */
enum class UrutanKlip { TERBARU, TERLAMA, TERPOPULER }

/** Klip sesuai urutan yang dipilih pemakai. */
fun List<Klip>.terurut(urutan: UrutanKlip): List<Klip> = when (urutan) {
    UrutanKlip.TERBARU -> sortedByDescending { it.tanggal }
    UrutanKlip.TERLAMA -> sortedBy { it.tanggal }
    UrutanKlip.TERPOPULER -> sortedByDescending { it.populer }
}
