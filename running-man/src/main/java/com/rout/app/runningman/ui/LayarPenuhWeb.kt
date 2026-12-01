package com.rout.app.runningman.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.webkit.WebChromeClient.CustomViewCallback
import android.widget.FrameLayout

/** Activity terdekat dari sebuah Context, atau null kalau tidak ada. */
internal fun aktifitasDari(konteks: Context): Activity? {
    var sekarang: Context? = konteks
    while (sekarang is ContextWrapper) {
        if (sekarang is Activity) return sekarang
        sekarang = sekarang.baseContext
    }
    return null
}

/**
 * Pengelola layar penuh milik WebView.
 *
 * Permintaan layar penuh datang sebagai View terpisah, biasanya SurfaceView yang
 * menggambar videonya. View itu tidak bisa ditaruh di dalam Compose, jadi ia
 * ditempelkan ke dekor jendela, satu lapis di atas seluruh isi aplikasi. Dengan
 * begitu video menutupi bar info dan seluruh isi layar, dan yang tampak
 * benar-benar penuh.
 *
 * Saat layar penuh, layarnya diputar mendatar dan bilah sistem disembunyikan.
 * Activity yang menampungnya sudah menangani perubahan konfigurasi, jadi putaran
 * ini tidak membangun ulang WebView-nya dan videonya tidak berhenti.
 *
 * Dipakai bersama pemutar Viu dan pemutar abyss.
 */
internal class LayarPenuh(private val aktifitas: Activity) {

    private var kotak: FrameLayout? = null
    private var panggilBalik: CustomViewCallback? = null

    /** Memasang view layar penuh di atas seluruh isi jendela. */
    fun masuk(view: View, callback: CustomViewCallback) {
        if (kotak != null) {
            // Sudah di layar penuh: permintaan kedua dianggap batal.
            callback.onCustomViewHidden()
            return
        }

        val dekor = aktifitas.window.decorView as? ViewGroup
        if (dekor == null) {
            callback.onCustomViewHidden()
            return
        }

        val wadah = FrameLayout(aktifitas).apply { setBackgroundColor(AndroidColor.BLACK) }
        wadah.addView(view, FrameLayout.LayoutParams(Isi, Isi))
        dekor.addView(wadah, ViewGroup.LayoutParams(Isi, Isi))
        aturBarSistem(tampil = false)
        aktifitas.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        kotak = wadah
        panggilBalik = callback
    }

    /** Melepas view layar penuh. Aman dipanggil berkali-kali. */
    fun lepas() {
        val wadah = kotak ?: return
        kotak = null
        panggilBalik = null

        (wadah.parent as? ViewGroup)?.removeView(wadah)
        wadah.removeAllViews()
        aturBarSistem(tampil = true)
        aktifitas.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    /**
     * Dipanggil dari tombol kembali. Halamannya diminta keluar lebih dulu, lalu
     * view-nya dilepas; kalau halamannya tidak menjawab, pelepasan di sini yang
     * berlaku.
     */
    fun mintaKeluar() {
        val callback = panggilBalik
        panggilBalik = null
        callback?.onCustomViewHidden()
        lepas()
    }

    private fun aturBarSistem(tampil: Boolean) {
        val pengendali = aktifitas.window.insetsController ?: return
        if (tampil) {
            pengendali.show(WindowInsets.Type.systemBars())
        } else {
            pengendali.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            pengendali.hide(WindowInsets.Type.systemBars())
        }
    }

    private companion object {
        const val Isi = ViewGroup.LayoutParams.MATCH_PARENT
    }
}
