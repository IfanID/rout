package com.rout.app.runningman.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.runningman.R

/**
 * Keadaan memuat isi halaman: kerangka bentuk isi yang ditunggu.
 *
 * Kerangkanya digambar lebih dulu supaya tinggi halaman tidak melompat saat
 * datanya masuk, dan itulah bedanya dengan satu indikator di tengah layar yang
 * tidak memberi tahu apa yang sedang ditunggu.
 *
 * Kalimatnya diberikan pemanggil karena tiap sumber punya namanya sendiri:
 * "isi Running Man" dan "daftar episode Viu" bukan hal yang sama bagi pemakai.
 * Kalimat itu dipasang pada kontainernya supaya pembaca layar mendengarnya
 * sekali, bukan blok-blok kerangkanya satu per satu.
 */
@Composable
internal fun IsiMemuat(
    pesan: String,
    modifier: Modifier = Modifier,
    kerangka: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = pesan },
    ) {
        kerangka()
    }
}

/**
 * Keadaan gagal: sebabnya disebut apa adanya, lalu satu tombol untuk mencoba
 * lagi. Tombolnya sekunder, bukan utama, karena mencoba lagi adalah pilihan
 * kedua setelah pemakai tahu apa yang terjadi.
 *
 * [detail] menampilkan rincian teknis di bawah kalimat utama. Dipakai saat
 * sebabnya bisa dipastikan, misalnya benturan versi basis data, supaya pemakai
 * tahu persis apa yang salah, bukan cuma "gagal".
 */
@Composable
internal fun IsiGagal(
    pesan: String,
    onCobaLagi: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = pesan,
                fontSize = 15.sp,
                lineHeight = 22.5.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (detail != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = detail,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            Spacer(Modifier.height(16.dp))
            SecondaryButton(
                text = stringResource(R.string.rm_cobaLagi),
                onClick = onCobaLagi,
            )
        }
    }
}
