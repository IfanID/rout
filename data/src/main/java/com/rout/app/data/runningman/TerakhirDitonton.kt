package com.rout.app.data.runningman

import android.content.Context

/**
 * Episode terakhir yang dibuka pemakai, dipisah per sumber.
 *
 * Sumbernya beda, jadi catatannya juga beda: nomor di Arsip Episode (abyss)
 * tidak berarti apa-apa di daftar Viu, begitu juga sebaliknya. Arsip SBS
 * menyimpan id entrinya, bukan nomornya, karena satu nomor episode bisa punya
 * beberapa entri di sana. Nilainya dipakai untuk menandai satu baris di tiap
 * daftar.
 *
 * Catatan ini berdiri sendiri, tidak ikut saklar "Ingat": yang diingat di sini
 * posisi menonton, bukan halaman yang sedang dibuka.
 */
object TerakhirDitonton {

    private const val BERKAS = "rout_terakhir_ditonton"
    private const val KUNCI_ABYSS = "abyss"
    private const val KUNCI_VIU = "viu"
    private const val KUNCI_SBS = "sbs"

    /** Nomor episode abyss terakhir yang dibuka, atau null kalau belum ada. */
    fun abyss(konteks: Context): Int? = baca(konteks, KUNCI_ABYSS)

    /** Menyimpan nomor episode abyss yang baru dibuka. */
    fun simpanAbyss(konteks: Context, nomor: Int) = simpan(konteks, KUNCI_ABYSS, nomor)

    /** Nomor episode Viu terakhir yang dibuka, atau null kalau belum ada. */
    fun viu(konteks: Context): Int? = baca(konteks, KUNCI_VIU)

    /** Menyimpan nomor episode Viu yang baru dibuka. */
    fun simpanViu(konteks: Context, nomor: Int) = simpan(konteks, KUNCI_VIU, nomor)

    /** Id entri arsip SBS terakhir yang dibuka, atau null kalau belum ada. */
    fun sbs(konteks: Context): String? = bacaTeks(konteks, KUNCI_SBS)

    /** Menyimpan id entri arsip SBS yang baru dibuka. */
    fun simpanSbs(konteks: Context, mdaId: String) = simpanTeks(konteks, KUNCI_SBS, mdaId)

    // Nomor episode selalu positif, jadi "belum pernah" dibedakan lewat
    // ada-tidaknya kunci, bukan lewat angka penanda.
    private fun baca(konteks: Context, kunci: String): Int? {
        val prefs = prefs(konteks)
        return if (prefs.contains(kunci)) prefs.getInt(kunci, 0) else null
    }

    private fun simpan(konteks: Context, kunci: String, nomor: Int) {
        prefs(konteks).edit().putInt(kunci, nomor).apply()
    }

    private fun bacaTeks(konteks: Context, kunci: String): String? =
        prefs(konteks).getString(kunci, null)?.takeIf { it.isNotEmpty() }

    private fun simpanTeks(konteks: Context, kunci: String, nilai: String) {
        prefs(konteks).edit().putString(kunci, nilai).apply()
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
