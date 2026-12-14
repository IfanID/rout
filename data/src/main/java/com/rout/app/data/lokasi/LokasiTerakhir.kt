package com.rout.app.data.lokasi

import android.content.Context

/**
 * Penunjuk tempat terakhir yang dibuka pemakai.
 *
 * Dipakai supaya membuka aplikasi lagi mengembalikan pemakai ke tab dan halaman
 * terakhirnya, bukan selalu ke beranda. Yang disimpan cuma nama tempat (tab,
 * rute, urutan), bukan isi halamannya, jadi nilainya tetap masuk akal walau isi
 * itu berubah.
 *
 * Penyimpan ini mengembalikan nilai apa adanya; pemanggil yang bertanggung
 * jawab memeriksa apakah nilainya masih dikenal.
 */
object LokasiTerakhir {

    private const val BERKAS = "rout_lokasi"
    private const val KUNCI_SLOT = "slot"
    private const val KUNCI_RUTE = "rute"
    private const val KUNCI_ARGUMEN = "argumen"
    private const val KUNCI_URUTAN = "urutan"
    private const val KUNCI_GULIR_EPISODE = "gulir_episode"
    private const val KUNCI_GULIR_VIU_INDEX = "gulir_viu_index"
    private const val KUNCI_GULIR_VIU_OFFSET = "gulir_viu_offset"
    private const val KUNCI_GULIR_SBS_INDEX = "gulir_sbs_index"
    private const val KUNCI_GULIR_SBS_OFFSET = "gulir_sbs_offset"

    /** Tab navbar terakhir. 0 kalau belum pernah tercatat. */
    fun slot(konteks: Context): Int = prefs(konteks).getInt(KUNCI_SLOT, 0)

    /** Menyimpan tab navbar yang sedang dibuka. */
    fun simpanSlot(konteks: Context, slot: Int) {
        prefs(konteks).edit().putInt(KUNCI_SLOT, slot).apply()
    }

    /** Rute halaman Running Man terakhir, kosong kalau belum pernah tercatat. */
    fun rute(konteks: Context): String = prefs(konteks).getString(KUNCI_RUTE, "").orEmpty()

    /** Argumen rute, misalnya nomor episode. Kosong kalau belum pernah tercatat. */
    fun argumen(konteks: Context): String = prefs(konteks).getString(KUNCI_ARGUMEN, "").orEmpty()

    /** Menyimpan rute beserta argumennya sekaligus supaya keduanya sejalan. */
    fun simpanRute(konteks: Context, rute: String, argumen: String) {
        prefs(konteks).edit()
            .putString(KUNCI_RUTE, rute)
            .putString(KUNCI_ARGUMEN, argumen)
            .apply()
    }

    /** Nama urutan klip terakhir, misalnya "TERBARU". */
    fun urutan(konteks: Context): String = prefs(konteks).getString(KUNCI_URUTAN, "").orEmpty()

    /** Menyimpan urutan klip yang sedang dipakai. */
    fun simpanUrutan(konteks: Context, urutan: String) {
        prefs(konteks).edit().putString(KUNCI_URUTAN, urutan).apply()
    }

    /** Offset gulir daftar Arsip Episode, dalam piksel. */
    fun gulirEpisode(konteks: Context): Int = prefs(konteks).getInt(KUNCI_GULIR_EPISODE, 0)

    /** Menyimpan offset gulir daftar Arsip Episode. */
    fun simpanGulirEpisode(konteks: Context, offset: Int) {
        prefs(konteks).edit().putInt(KUNCI_GULIR_EPISODE, offset).apply()
    }

    /** Posisi gulir daftar Episode by.viu: baris pertama dan geserannya. */
    fun gulirViu(konteks: Context): Pair<Int, Int> =
        prefs(konteks).getInt(KUNCI_GULIR_VIU_INDEX, 0) to
            prefs(konteks).getInt(KUNCI_GULIR_VIU_OFFSET, 0)

    /** Menyimpan posisi gulir daftar Episode by.viu. */
    fun simpanGulirViu(konteks: Context, index: Int, offset: Int) {
        prefs(konteks).edit()
            .putInt(KUNCI_GULIR_VIU_INDEX, index)
            .putInt(KUNCI_GULIR_VIU_OFFSET, offset)
            .apply()
    }

    /** Posisi gulir daftar Arsip SBS: baris pertama dan geserannya. */
    fun gulirSbs(konteks: Context): Pair<Int, Int> =
        prefs(konteks).getInt(KUNCI_GULIR_SBS_INDEX, 0) to
            prefs(konteks).getInt(KUNCI_GULIR_SBS_OFFSET, 0)

    /** Menyimpan posisi gulir daftar Arsip SBS. */
    fun simpanGulirSbs(konteks: Context, index: Int, offset: Int) {
        prefs(konteks).edit()
            .putInt(KUNCI_GULIR_SBS_INDEX, index)
            .putInt(KUNCI_GULIR_SBS_OFFSET, offset)
            .apply()
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
