package com.rout.app.runningman.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.rout.app.runningman.R

// Tautan keluar selalu dibuka di aplikasi lain, bukan di dalam Rout: modul
// ini tidak memuat pemutar maupun peramban sendiri. Kegagalan dilaporkan
// lewat pesan singkat supaya ketukan yang tidak menghasilkan apa pun tidak
// terbaca sebagai aplikasi yang menggantung.
internal fun bukaTautan(context: Context, alamat: String) {
    val niat = Intent(Intent.ACTION_VIEW, Uri.parse(alamat))
    try {
        context.startActivity(niat)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.rm_tautan_gagal, Toast.LENGTH_SHORT).show()
    }
}
