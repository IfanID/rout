package com.rout.app.player

import android.content.Context
import android.content.SharedPreferences

/** Batas kecepatan tahan layar; batas atas sama dengan batas kecepatan putar. */
const val KECEPATAN_TAHAN_MIN = 1.25f
const val KECEPATAN_TAHAN_MAX = 4f

/** Batas jeda lompat ketuk ganda, dalam detik. */
const val JEDA_KETUK_GANDA_MIN = 5
const val JEDA_KETUK_GANDA_MAX = 30

/**
 * Setelan perilaku pemutar yang bisa diatur pemakai.
 *
 * Nama dan arti tiap pilihan mengikuti layar kontrol video VLC, sama seperti
 * di pemutar acuan. Semua pilihan punya nilai bawaan yang menyalin perilaku
 * pemutar sebelum setelan ini ada, jadi pemakai lama tidak merasakan
 * perbedaan apa pun sampai ia mengubahnya sendiri.
 */
data class SetelanPemutar(
    /** Geser vertikal di sisi kanan mengubah volume. */
    val gesturVolume: Boolean = true,
    /** Geser vertikal di sisi kiri mengubah kecerahan. */
    val gesturKecerahan: Boolean = true,
    /** Bila aktif, kecerahan yang diatur gestur dipertahankan saat pemutar ditutup. */
    val simpanKecerahan: Boolean = false,
    /** Geser mendatar untuk melompat. */
    val geserCari: Boolean = true,
    /** Ketuk ganda di tepi layar untuk melompat. */
    val ketukGandaCari: Boolean = true,
    /** Besar lompatan ketuk ganda, dalam detik. */
    val jedaKetukGandaDetik: Int = 10,
    /** Ketuk ganda di tengah layar untuk putar atau jeda. */
    val ketukGandaPutar: Boolean = true,
    /** Tahan layar untuk menaikkan kecepatan putar sementara. */
    val tahanCepat: Boolean = true,
    /** Kecepatan tahan layar, dalam kelipatan kecepatan normal. */
    val kecepatanTahan: Float = 2f,
    /** Melanjutkan episode dari posisi terakhir, bukan dari awal. */
    val lanjutkanTontonan: Boolean = true,
    /**
     * Menurunkan mutu satu tingkat kalau gambar tersendat lama.
     *
     * Sumber yang mengirim di bawah bitrate videonya tidak membaik dengan
     * menunggu lebih lama. Turun ke mutu berikutnya membuat gambar jalan lagi;
     * pemakai selalu bisa menaikkannya sendiri dari panel Mutu.
     */
    val turunkanMutuOtomatis: Boolean = true,
    /** Orientasi layar saat pemutar dibuka. */
    val orientasi: OrientasiPemutar = OrientasiPemutar.OTOMATIS,
)

/**
 * Setelan pemutar yang bertahan antar pemutaran.
 *
 * Tiap pilihan disimpan dengan nama sederhana; nilai yang tidak dikenali,
 * misalnya setelah pilihan berganti nama, diabaikan lalu diganti nilai bawaan,
 * sehingga setelan lama tidak pernah membuat pemutaran gagal.
 */
object SetelanPemutarPrefs {

    private const val BERKAS = "rout_setelan_pemutar"
    private const val KUNCI_VOLUME = "gestur_volume"
    private const val KUNCI_KECERAHAN = "gestur_kecerahan"
    private const val KUNCI_SIMPAN_KECERAHAN = "simpan_kecerahan"
    private const val KUNCI_GESER_CARI = "geser_cari"
    private const val KUNCI_KETUK_CARI = "ketuk_ganda_cari"
    private const val KUNCI_JEDA_KETUK = "jeda_ketuk_ganda"
    private const val KUNCI_KETUK_PUTAR = "ketuk_ganda_putar"
    private const val KUNCI_TAHAN_CEPAT = "tahan_cepat"
    private const val KUNCI_KECEPATAN_TAHAN = "kecepatan_tahan"
    private const val KUNCI_LANJUT = "lanjutkan_tontonan"
    private const val KUNCI_TURUN_MUTU = "turunkan_mutu_otomatis"
    private const val KUNCI_ORIENTASI = "orientasi"

    fun baca(konteks: Context): SetelanPemutar {
        val prefs = prefs(konteks)
        return SetelanPemutar(
            gesturVolume = prefs.getBoolean(KUNCI_VOLUME, true),
            gesturKecerahan = prefs.getBoolean(KUNCI_KECERAHAN, true),
            simpanKecerahan = prefs.getBoolean(KUNCI_SIMPAN_KECERAHAN, false),
            geserCari = prefs.getBoolean(KUNCI_GESER_CARI, true),
            ketukGandaCari = prefs.getBoolean(KUNCI_KETUK_CARI, true),
            jedaKetukGandaDetik = prefs.getInt(KUNCI_JEDA_KETUK, 10)
                .coerceIn(JEDA_KETUK_GANDA_MIN, JEDA_KETUK_GANDA_MAX),
            ketukGandaPutar = prefs.getBoolean(KUNCI_KETUK_PUTAR, true),
            tahanCepat = prefs.getBoolean(KUNCI_TAHAN_CEPAT, true),
            kecepatanTahan = prefs.getFloat(KUNCI_KECEPATAN_TAHAN, 2f)
                .coerceIn(KECEPATAN_TAHAN_MIN, KECEPATAN_TAHAN_MAX),
            lanjutkanTontonan = prefs.getBoolean(KUNCI_LANJUT, true),
            turunkanMutuOtomatis = prefs.getBoolean(KUNCI_TURUN_MUTU, true),
            orientasi = bacaEnum(prefs, KUNCI_ORIENTASI, OrientasiPemutar.entries, OrientasiPemutar.OTOMATIS),
        )
    }

    fun simpan(konteks: Context, setelan: SetelanPemutar) {
        prefs(konteks).edit()
            .putBoolean(KUNCI_VOLUME, setelan.gesturVolume)
            .putBoolean(KUNCI_KECERAHAN, setelan.gesturKecerahan)
            .putBoolean(KUNCI_SIMPAN_KECERAHAN, setelan.simpanKecerahan)
            .putBoolean(KUNCI_GESER_CARI, setelan.geserCari)
            .putBoolean(KUNCI_KETUK_CARI, setelan.ketukGandaCari)
            .putInt(KUNCI_JEDA_KETUK, setelan.jedaKetukGandaDetik)
            .putBoolean(KUNCI_KETUK_PUTAR, setelan.ketukGandaPutar)
            .putBoolean(KUNCI_TAHAN_CEPAT, setelan.tahanCepat)
            .putFloat(KUNCI_KECEPATAN_TAHAN, setelan.kecepatanTahan)
            .putBoolean(KUNCI_LANJUT, setelan.lanjutkanTontonan)
            .putBoolean(KUNCI_TURUN_MUTU, setelan.turunkanMutuOtomatis)
            .putString(KUNCI_ORIENTASI, setelan.orientasi.name)
            .apply()
    }

    private fun <T : Enum<T>> bacaEnum(
        prefs: SharedPreferences,
        kunci: String,
        daftar: List<T>,
        bawaan: T,
    ): T {
        val tersimpan = prefs.getString(kunci, null) ?: return bawaan
        return daftar.firstOrNull { it.name == tersimpan } ?: bawaan
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
