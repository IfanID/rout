package com.rout.app.runningman.viu

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.rout.app.runningman.ui.SampulJaringan
import com.rout.app.runningman.ui.muatSampul

/** Viu menolak gambarnya kalau perujuknya bukan ranah Viu. */
private const val RefererViu = "https://www.viu.com/"

/**
 * Sampul satu episode Viu, memakai pemuat gambar bersama dan jatuh ke kotak
 * bernomor selama gambarnya belum turun atau gagal dimuat.
 */
@Composable
internal fun SampulViu(nomor: Int, alamat: String, modifier: Modifier = Modifier) {
    SampulJaringan(nomor, alamat, RefererViu, modifier)
}

/**
 * Sampul besar untuk layar sapaan pemutar.
 *
 * Beda dari [SampulViu], di sini tidak ada kotak pengganti: kalau gambarnya
 * belum turun atau gagal, ruangnya dibiarkan kosong dan teksnya tetap terbaca.
 */
@Composable
internal fun SampulLayar(alamat: String, modifier: Modifier = Modifier) {
    val gambar by produceState<Bitmap?>(null, alamat) {
        value = muatSampul(alamat, RefererViu)
    }

    val isi = gambar ?: return
    Image(
        bitmap = isi.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}
