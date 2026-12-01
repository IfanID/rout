package com.rout.app.data.runningman.viu

import android.content.Context

/**
 * Catatan nomor episode Viu terbesar yang sudah diketahui di perangkat ini.
 *
 * Dipakai bersama dua pihak. Halaman Episode by.viu mencatat nomor terbesar
 * setiap kali daftarnya berhasil dibaca, dan pemeriksa latar belakang
 * membandingkan nomor terbaru dengannya untuk memutuskan ada episode baru atau
 * tidak. Tanpa catatan ini "baru" tidak bisa dibedakan dari "sudah tahu", dan
 * notifikasinya akan menyebut episode lama sebagai baru.
 */
object SimpananViu {

    private const val BERKAS = "simpanan_viu"
    private const val KUNCI_NOMOR = "nomor_terakhir"

    /**
     * Nomor terbesar yang sudah diketahui, atau 0 kalau belum pernah tercatat.
     * Angka 0 dipakai sebagai penanda "belum ada catatan": nomor episode Viu
     * selalu positif.
     */
    fun baca(konteks: Context): Int =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
            .getInt(KUNCI_NOMOR, 0)

    /** Menyimpan nomor terbesar yang sudah diketahui. */
    fun simpan(konteks: Context, nomor: Int) {
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KUNCI_NOMOR, nomor)
            .apply()
    }
}
