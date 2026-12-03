package com.rout.app.aktivitas

/**
 * Jenis peristiwa yang diumumkan lewat notifikasi Rout.
 *
 * Nilai [kunci] yang disimpan ke disk, bukan nama enumnya, supaya isi simpanan
 * tidak ikut rusak kalau nama konstantanya kelak diubah.
 */
enum class JenisAktivitas(val kunci: String) {
    TAYANG("tayang"),
    VIU("viu");

    companion object {
        fun dariKunci(kunci: String): JenisAktivitas? = entries.firstOrNull { it.kunci == kunci }
    }
}

/**
 * Satu peristiwa yang pernah muncul sebagai kartu notifikasi.
 *
 * Yang disimpan jenis dan nomor episodenya, bukan kalimat jadi. Kalimatnya
 * disusun ulang saat ditampilkan, jadi entri lama ikut benar ketika teksnya
 * kelak berubah. Bentuknya sengaja sama dengan riwayat di rout-web.
 */
data class Aktivitas(
    val id: Long,
    val jenis: JenisAktivitas,
    val nomor: Int,
    val pada: Long,
    val dibaca: Boolean,
)
