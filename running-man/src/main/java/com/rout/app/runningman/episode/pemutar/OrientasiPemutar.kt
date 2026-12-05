package com.rout.app.runningman.episode.pemutar

import android.content.pm.ActivityInfo

/**
 * Pilihan orientasi layar pemutar.
 *
 * [OTOMATIS] memilih potret atau lanskap dari bentuk video yang sedang diputar
 * supaya video vertikal tidak dilihat miring. Dua mode lain memaksa orientasi
 * tetap tanpa peduli isi videonya.
 */
enum class OrientasiPemutar {
    OTOMATIS,
    LANSKAP,
    POTRET;

    /** Nilai yang diteruskan ke `Activity.requestedOrientation`. */
    fun layarUntuk(lebarVideo: Int, tinggiVideo: Int): Int = when (this) {
        OTOMATIS -> when {
            lebarVideo <= 0 || tinggiVideo <= 0 ->
                ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR

            lanskap(lebarVideo, tinggiVideo) ->
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

            else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }

        LANSKAP -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        POTRET -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
    }

    /** Mode berikutnya untuk tombol HUD: otomatis, lanskap, potret. */
    val berikutnya: OrientasiPemutar
        get() = when (this) {
            OTOMATIS -> LANSKAP
            LANSKAP -> POTRET
            POTRET -> OTOMATIS
        }

    private companion object {
        /**
         * Bentuk video dengan toleransi 10 persen. Video hampir persegi
         * dihitung potret supaya tidak berubah arah di sekitar titik tengah.
         */
        fun lanskap(lebar: Int, tinggi: Int): Boolean =
            lebar > 0 && tinggi > 0 && lebar * 10 >= tinggi * 11
    }
}
