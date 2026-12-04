package com.rout.app.data.lokasi

import android.content.Context

/**
 * Saklar fitur "ingat" di layar Pengaturan.
 *
 * Dipisah dari [LokasiTerakhir] supaya keadaan saklar tidak tercampur dengan
 * nilai lokasi yang disimpan. Nilai lokasi tetap dibiarkan walau saklarnya
 * dimatikan, jadi menyalakannya lagi tidak menghilangkan apa pun.
 */
object SetelanIngat {

    private const val BERKAS = "rout_setelan_ingat"
    private const val KUNCI_HALAMAN = "ingat_halaman"
    private const val KUNCI_GULIR = "ingat_gulir"

    /** Ingat tab dan halaman terakhir. Menyala secara bawaan. */
    fun halaman(konteks: Context): Boolean = prefs(konteks).getBoolean(KUNCI_HALAMAN, true)

    /** Menyimpan keadaan saklar halaman terakhir. */
    fun simpanHalaman(konteks: Context, nyala: Boolean) {
        prefs(konteks).edit().putBoolean(KUNCI_HALAMAN, nyala).apply()
    }

    /** Ingat posisi gulir lintas tutup aplikasi. Mati secara bawaan. */
    fun gulir(konteks: Context): Boolean = prefs(konteks).getBoolean(KUNCI_GULIR, false)

    /** Menyimpan keadaan saklar posisi gulir. */
    fun simpanGulir(konteks: Context, nyala: Boolean) {
        prefs(konteks).edit().putBoolean(KUNCI_GULIR, nyala).apply()
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
