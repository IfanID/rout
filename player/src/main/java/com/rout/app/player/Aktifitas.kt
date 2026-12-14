package com.rout.app.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Activity terdekat dari sebuah Context, atau null kalau tidak ada.
 *
 * Dipakai pemutar untuk mengubah orientasi, menyetel kecerahan, dan menyembunyikan
 * bilah sistem: semuanya hanya bisa lewat Activity, sedangkan Compose cuma
 * menyediakan Context.
 */
fun aktifitasDari(konteks: Context): Activity? {
    var sekarang: Context? = konteks
    while (sekarang is ContextWrapper) {
        if (sekarang is Activity) return sekarang
        sekarang = sekarang.baseContext
    }
    return null
}
