package com.rout.app.runningman.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.runningman.R

/**
 * Judul satu tahun di daftar episode yang dikelompokkan per tahun. Bisa diketuk
 * untuk menutup atau membuka isinya.
 *
 * Dipakai daftar Episode by.viu dan arsip video asli SBS, jadi bentuknya satu
 * tempat. Jumlah episode selalu terlihat, jadi saat tertutup pemakai tetap tahu
 * ada berapa episode yang sedang disembunyikan. Chevron menunjuk ke bawah saat
 * terbuka dan ke kanan saat tertutup, jadi keadaannya terbaca tanpa warna.
 */
@Composable
internal fun JudulTahun(
    tahun: Int,
    jumlah: Int,
    tertutup: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(
                    if (tertutup) R.string.rm_buka_tahun else R.string.rm_tutup_tahun,
                    tahun,
                ),
                onClick = onClick,
            )
            .drawBehind {
                val garis = 1.dp.toPx()
                val y = size.height - garis / 2f
                drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), garis)
            }
            .padding(top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tahun.toString(),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (tertutup) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            text = stringResource(R.string.rm_jumlah_episode, jumlah),
            modifier = Modifier.padding(start = 8.dp),
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (tertutup) -90f else 0f),
        )
    }
}
