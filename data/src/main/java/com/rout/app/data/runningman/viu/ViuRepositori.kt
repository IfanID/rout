package com.rout.app.data.runningman.viu

import java.io.IOException

/**
 * Jalan layar mengambil daftar episode Viu.
 *
 * Terpisah dari [RunningManRepositori] karena sumbernya berbeda: jadwal dan
 * arsip Running Man datang dari SBS, sedangkan daftar episode Viu datang dari
 * Viu. Kalau digabung, membuka beranda Running Man selalu ikut mengunduh daftar
 * Viu, padahal daftar itu hanya dibutuhkan saat halaman Viu dibuka.
 */
interface ViuRepositori {

    /** Seluruh episode Viu, terurut dari nomor terbaru. */
    suspend fun muat(): List<EpisodeViu>
}

/**
 * Repositori daftar episode Viu, langsung dari jaringan.
 *
 * Daftarnya selalu diunduh ulang setiap kali halaman Viu dibuka, supaya episode
 * yang baru muncul ikut terlihat tanpa menunggu apa pun. Hasil terakhir ditahan
 * di memori hanya sebagai cadangan: kalau pengunduhan ulang gagal sementara
 * daftar lama masih ada, yang lama itu yang dipakai. Daftar yang agak basi lebih
 * berguna daripada layar gagal padahal isinya baru saja ditampilkan.
 *
 * Daftarnya sengaja tidak disimpan ke basis data: yang dibutuhkan cuma dibaca
 * ulang dari jaringan, dan halaman yang memakainya sudah punya keadaan gagal
 * sendiri.
 */
internal class ViuJaringan : ViuRepositori {

    private var tersimpan: List<EpisodeViu>? = null

    override suspend fun muat(): List<EpisodeViu> {
        val dariJaringan = SumberViu.ambilSemua()
        if (dariJaringan == null) {
            return tersimpan ?: throw IOException("Daftar episode Viu tidak bisa diunduh")
        }

        tersimpan = dariJaringan
        return dariJaringan
    }
}

/** Perakitan di satu tempat, jadi pemanggil tidak perlu tahu kelas isinya. */
fun buatViuRepositori(): ViuRepositori = ViuJaringan()
