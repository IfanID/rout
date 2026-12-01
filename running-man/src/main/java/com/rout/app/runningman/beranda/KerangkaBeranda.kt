package com.rout.app.runningman.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.KerangkaSkeleton
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.SkeletonBaris
import com.rout.app.runningman.ui.SkeletonBlok

private val BentukKartu = RoundedCornerShape(12.dp)
private val BentukPil = RoundedCornerShape(999.dp)

/**
 * Kerangka beranda selama isinya belum selesai dibaca.
 *
 * Judul dan nama bagian ditulis apa adanya, bukan jadi blok, karena teksnya
 * tetap dan tidak menunggu data. Yang jadi kerangka hanya bagian yang isinya
 * ditunggu: kartu tayang, rekap episode, kartu info acara, kartu kategori
 * episode, dan daftar klip.
 *
 * Bagian tayangan langsung tidak ikut: pemutar YouTube punya keadaan memuatnya
 * sendiri, jadi ia memang baru dipasang setelah isinya siap.
 */
@Composable
internal fun KerangkaBeranda() {
    KerangkaSkeleton {
        RunningManPage {
            PageTitle(stringResource(R.string.rm_judul))
            PageSub(stringResource(R.string.rm_sub), iconRes = R.drawable.ic_tv)

            Spacer(Modifier.height(24.dp))
            KerangkaTayang()

            Spacer(Modifier.height(12.dp))
            SkeletonBlok(
                modifier = Modifier.width(190.dp).height(30.dp),
                bentuk = BentukPil,
            )

            Spacer(Modifier.height(16.dp))
            SkeletonBlok(
                modifier = Modifier.fillMaxWidth().height(76.dp),
                bentuk = BentukKartu,
            )

            SectionHeading(stringResource(R.string.rm_bagian_daftar_episode))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    SkeletonBlok(
                        modifier = Modifier.weight(1f).height(166.dp),
                        bentuk = BentukKartu,
                    )
                }
            }

            SectionHeading(stringResource(R.string.rm_bagian_klip))
            SkeletonBlok(
                modifier = Modifier.width(220.dp).height(48.dp),
                bentuk = BentukPil,
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { SkeletonBaris() }
            }
        }
    }
}

/**
 * Kerangka kartu tayang berikutnya.
 *
 * Garis aksen di tepi atas ikut digambar dengan warna aksen yang sama seperti
 * kartu aslinya, supaya yang ditunggu tetap terbaca sebagai kartu tayang.
 */
@Composable
private fun KerangkaTayang() {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentukKartu)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, BentukKartu),
    ) {
        SkeletonBlok(
            modifier = Modifier.fillMaxWidth().height(3.dp),
            bentuk = RectangleShape,
            warna = colors.primary,
        )
        Column(Modifier.padding(20.dp)) {
            SkeletonBlok(Modifier.width(120.dp).height(10.dp))
            Spacer(Modifier.height(14.dp))
            SkeletonBlok(Modifier.fillMaxWidth(0.55f).height(16.dp))
            Spacer(Modifier.height(18.dp))
            SkeletonBlok(Modifier.fillMaxWidth(0.62f).height(13.dp))
            Spacer(Modifier.height(8.dp))
            SkeletonBlok(Modifier.fillMaxWidth(0.48f).height(13.dp))
        }
    }
}
