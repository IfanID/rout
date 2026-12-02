package com.rout.app.data.runningman.model

/**
 * Seluruh isi halaman Running Man dalam satu bacaan. Dibentuk sekali oleh
 * repositori, lalu diteruskan ke halaman sebagai satu nilai, supaya tidak ada
 * halaman yang membaca sumbernya sendiri dan menampilkan isi yang berbeda.
 *
 * Daftar episodenya tidak ikut di sini: episode datang dari abyss.to dan baru
 * dibaca saat halaman episode dibuka, supaya beranda tidak menunggu unduhan
 * itu. Yang tinggal di sini hanya yang dibutuhkan seluruh halaman.
 */
data class IsiRunningMan(
    val acara: Acara,
    val jadwal: Jadwal,
    val anggota: List<Anggota>,
    val tentang: List<String>,
)
