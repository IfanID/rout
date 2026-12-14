package com.rout.app.runningman.sbs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.KerangkaSkeleton
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManLazyPage
import com.rout.app.runningman.ui.SkeletonBaris
import com.rout.app.runningman.ui.SkeletonBlok

private val BentukKecil = RoundedCornerShape(8.dp)
private val BentukPil = RoundedCornerShape(999.dp)

/**
 * Kerangka halaman arsip video asli SBS selama daftarnya diunduh.
 *
 * Judul dan sub ditulis apa adanya karena teksnya tetap. Bentuknya mengikuti
 * tata letak akhir, termasuk kotak cari yang dipaku di bawah, supaya halaman
 * tidak melompat saat datanya masuk.
 */
@Composable
internal fun KerangkaSbs() {
    KerangkaSkeleton {
        RunningManLazyPage(
            bar = { side ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(start = side, top = 10.dp, end = side, bottom = 12.dp),
                ) {
                    SkeletonBlok(Modifier.fillMaxWidth(0.5f).height(12.dp))
                    Spacer(Modifier.height(10.dp))
                    SkeletonBlok(Modifier.fillMaxWidth().height(48.dp), BentukKecil)
                }
            },
        ) {
            item {
                SkeletonBlok(Modifier.width(120.dp).height(48.dp), BentukKecil)
                PageTitle(stringResource(R.string.rm_sbs_judul))
                PageSub(stringResource(R.string.rm_sbs_sub), iconRes = R.drawable.ic_tv)

                Spacer(Modifier.height(16.dp))
                SkeletonBlok(Modifier.width(180.dp).height(30.dp), BentukPil)
                Spacer(Modifier.height(10.dp))
                SkeletonBlok(Modifier.width(96.dp).height(14.dp))
                Spacer(Modifier.height(12.dp))
                SkeletonBlok(Modifier.fillMaxWidth().height(58.dp), BentukKecil)

                Spacer(Modifier.height(24.dp))
                SkeletonBlok(Modifier.width(56.dp).height(14.dp))
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { SkeletonBaris() }
                }
            }
        }
    }
}
