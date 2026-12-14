package com.rout.app.runningman.viu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.Badge
import com.rout.app.runningman.ui.EpisodeTerakhirBadge
import com.rout.app.runningman.ui.nomorTiga
import com.rout.app.runningman.ui.sorot

/**
 * Satu baris episode Viu: sampul bernomor, nomor episode, tanggal, dan durasi.
 *
 * [kueri] mengisi sorotan nomor saat halaman sedang mencari; di daftar biasa
 * nilainya kosong. [palingBaru] menandai episode dengan nomor terbesar, dipakai
 * di layar menonton.
 */
@Composable
internal fun ViuRow(
    episode: EpisodeViu,
    kueri: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    palingBaru: Boolean = false,
    terakhir: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.rm_viu_buka_episode, episode.nomor),
                onClick = onOpen,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SampulViu(episode.nomor, episode.sampul)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (palingBaru) {
                Text(
                    text = stringResource(R.string.rm_tonton_paling_baru),
                    fontSize = 12.sp,
                    lineHeight = 16.8.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
                Spacer(Modifier.height(2.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sorot(
                        teks = stringResource(R.string.rm_episode, nomorTiga(episode.nomor)),
                        kueri = kueri,
                        warna = colors.primary,
                    ),
                    modifier = Modifier.weight(1f, fill = false),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (episode.premium) {
                    Spacer(Modifier.width(8.dp))
                    Badge(stringResource(R.string.rm_viu_premium))
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = keteranganViu(episode),
                fontSize = 13.sp,
                lineHeight = 18.2.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (terakhir) {
            Spacer(Modifier.width(10.dp))
            EpisodeTerakhirBadge()
        }
    }
}
