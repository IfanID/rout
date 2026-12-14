package com.rout.app.runningman.sbs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rout.app.data.runningman.sbs.vod.RefererSbs
import com.rout.app.runningman.ui.SampulJaringan

/**
 * Sampul satu episode SBS, memakai pemuat gambar bersama dan jatuh ke kotak
 * bernomor selama gambarnya belum turun atau gagal dimuat.
 *
 * Alamatnya dilewatkan apa adanya; SBS mengirimnya sudah absolut. [tampilNomor]
 * dimatikan untuk episode khusus, karena nomornya bentrok dengan episode lama.
 */
@Composable
internal fun SampulSbs(
    nomor: Int,
    alamat: String,
    modifier: Modifier = Modifier,
    tampilNomor: Boolean = true,
) {
    SampulJaringan(nomor, alamat, RefererSbs, modifier, tampilNomor = tampilNomor)
}
