package com.rout.app.data.runningman

import android.content.Context

/**
 * Posisi tontonan tiap episode Arsip Episode, supaya menutup pemutar dan
 * membukanya lagi tidak memulai dari awal.
 *
 * Catatan ini berdiri sendiri, tidak ikut saklar "Ingat": yang diingat di sini
 * posisi menonton, bukan halaman atau gulir. Kuncinya memuat nomor episode
 * sekaligus penanda sumber, jadi episode Viu tidak pernah tertukar dengan
 * episode abyss.
 *
 * Nilai yang tidak berguna dibuang, bukan disimpan: posisi beberapa detik
 * pertama dianggap belum menonton, dan posisi yang sudah mendekati akhir
 * dianggap selesai, sehingga episode berikutnya dibuka dari awal dengan wajar.
 */
object PosisiTontonan {

    private const val BERKAS = "rout_posisi_tontonan"

    /** Detik paling awal yang dianggap tontonan berjalan. */
    private const val AWAL_MINIMAL_MS = 15_000L

    /** Sisa waktu paling akhir yang masih dianggap belum selesai. */
    private const val SISA_AKHIR_MS = 30_000L

    /** Posisi tersimpan dalam milidetik, atau 0 kalau belum ada. */
    fun ambil(konteks: Context, kunci: String): Long {
        val prefs = prefs(konteks)
        if (!prefs.contains(kunci)) return 0L
        return prefs.getLong(kunci, 0L).coerceAtLeast(0L)
    }

    /** Menyimpan posisi, atau menghapusnya kalau sudah tidak berarti. */
    fun simpan(konteks: Context, kunci: String, posisi: Long, durasi: Long) {
        val prefs = prefs(konteks)
        if (posisi < AWAL_MINIMAL_MS || durasi <= 0 || posisi > durasi - SISA_AKHIR_MS) {
            prefs.edit().remove(kunci).apply()
            return
        }
        prefs.edit().putLong(kunci, posisi).apply()
    }

    /** Membuang posisi satu episode, misalnya saat episode dihapus dari daftar. */
    fun hapus(konteks: Context, kunci: String) {
        prefs(konteks).edit().remove(kunci).apply()
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
