package com.rout.app.notif

import android.content.Context

/**
 * Pilihan pemakai soal pengingat tayang.
 *
 * Bawaannya menyala: pengingat episode terbaru dipasang sendiri saat aplikasi
 * dibuka, tanpa perlu menekan lonceng di kartu jadwal. Menekan loncengnya untuk
 * melepas pengingat menyimpan pilihan itu, jadi pembukaan berikutnya tidak
 * memasangnya lagi.
 *
 * Simpanannya terpisah dari waktu alarmnya, karena berkas waktu itu ikut
 * dihapus saat pengingatnya dibatalkan; kalau pilihannya menumpang di berkas
 * yang sama, pilihan "mati" tidak bisa dibedakan dari "belum pernah dipasang".
 */
internal object PilihanPengingat {

    private const val SIMPANAN = "pengingat_pilihan"
    private const val KUNCI_NYALA = "nyala"

    /** Pilihan sekarang; pemakai yang belum pernah menekan loncengnya dianggap
     *  menyala. */
    fun nyala(konteks: Context): Boolean =
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
            .getBoolean(KUNCI_NYALA, true)

    /** Menyimpan pilihan terakhir. */
    fun simpan(konteks: Context, nyala: Boolean) {
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KUNCI_NYALA, nyala)
            .apply()
    }
}
