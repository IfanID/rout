package com.rout.app.runningman.episode

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import com.rout.app.data.runningman.abyss.AbyssRepositori
import com.rout.app.data.runningman.model.Episode
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.MediaPlaceholder
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.QualityRow
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.nomorTiga
import com.rout.app.runningman.ui.tanggalPendek

// Jumlah stream lain yang ditampilkan. Satu layar lebih dari cukup, dan
// daftar yang lebih panjang hanya mengulang arsip.
private const val JumlahStreamLain = 8

private val BentukPemutar = RoundedCornerShape(12.dp)

/** Halaman menonton satu episode, dengan tetangga dan stream lain. */
@Composable
internal fun StreamingPage(
    repositori: AbyssRepositori,
    nomor: Int,
    onBack: () -> Unit,
    onOpenEpisode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Daftarnya dipakai untuk pemutar dan untuk tetangga episode. Daftar yang
    // sama sudah diunduh halaman episode, jadi repositorinya menjawab dari
    // tahanan memori dan halaman ini tidak menunggu unduhan baru.
    AbyssGate(
        repositori = repositori,
        modifier = modifier,
        tampilMemuat = { m ->
            IsiMemuat(
                pesan = stringResource(R.string.rm_episode_memuat),
                modifier = m,
                kerangka = { KerangkaEpisode() },
            )
        },
        tampilGagal = { cobaLagi, m ->
            IsiGagal(stringResource(R.string.rm_episode_gagal), cobaLagi, m)
        },
    ) { daftar ->
        IsiTonton(
            daftar = daftar,
            nomor = nomor,
            onBack = onBack,
            onOpenEpisode = onOpenEpisode,
        )
    }
}

/** Isi halaman menonton setelah daftarnya siap. */
@Composable
private fun IsiTonton(
    daftar: List<Episode>,
    nomor: Int,
    onBack: () -> Unit,
    onOpenEpisode: (Int) -> Unit,
) {
    val diputar = daftar.firstOrNull { it.nomor == nomor }

    val sebelum = daftar.filter { it.nomor < nomor }.maxByOrNull { it.nomor }
    val sesudah = daftar.filter { it.nomor > nomor }.minByOrNull { it.nomor }
    val lain = daftar
        .filter { it.nomor != nomor }
        .sortedByDescending { it.nomor }
        .take(JumlahStreamLain)

    RunningManPage(
        tetap = {
            BackRow(stringResource(R.string.rm_kembali_episode), onBack)
            PageTitle(stringResource(R.string.rm_tonton_judul, nomor))
            PageSub(stringResource(R.string.rm_tonton_sub))

            Spacer(Modifier.height(24.dp))
            // Pemutar abyss dimuat di dalam kotak 16:9 yang sebelumnya berisi
            // keterangan. Kendali putarnya tetap milik abyss, sama seperti halaman
            // web Rout. Pemutar sengaja ditaruh di bagian tetap, di luar area
            // bergulir: halaman pemutar melarang gulir lewat `touch-action: none`
            // pada bar kemajuannya, dan larangan itu tidak dihormati gulir
            // Compose, sehingga geseran bar direbut gulir halaman. Tingginya
            // mengikuti ruang yang tersisa supaya di layar pendek pemutar ikut
            // menyusut dan daftar di bawahnya tetap bisa digulir.
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val rasio = 16f / 9f
                val tinggi = minOf(maxWidth / rasio, maxHeight)
                Box(
                    modifier = Modifier
                        .width(tinggi * rasio)
                        .height(tinggi)
                        .clip(BentukPemutar)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    if (diputar != null) {
                        AbyssPlayer(
                            pemutar = diputar.pemutar,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        MediaPlaceholder(
                            label = stringResource(R.string.rm_tonton_tak_ada),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        },
    ) {
        if (diputar != null) {
            Spacer(Modifier.height(16.dp))
            InfoDiputar(diputar)
        }

        if (sebelum != null || sesudah != null) {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (sebelum != null) {
                    SecondaryButton(
                        text = stringResource(R.string.rm_tonton_sebelum, sebelum.nomor),
                        onClick = { onOpenEpisode(sebelum.nomor) },
                        iconRes = R.drawable.ic_arrow_left,
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (sesudah != null) {
                    SecondaryButton(
                        text = stringResource(R.string.rm_tonton_sesudah, sesudah.nomor),
                        onClick = { onOpenEpisode(sesudah.nomor) },
                        iconRes = R.drawable.ic_arrow_right,
                        iconAtEnd = true,
                    )
                }
            }
        }

        if (lain.isNotEmpty()) {
            SectionHeading(stringResource(R.string.rm_tonton_lain))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lain.forEach { satu ->
                    StreamLainRow(
                        episode = satu,
                        palingBaru = satu.nomor == daftar.maxOf { it.nomor },
                        onClick = { onOpenEpisode(satu.nomor) },
                    )
                }
            }
        }
    }
}

/** Kartu keterangan episode yang sedang diputar. */
@Composable
private fun InfoDiputar(episode: Episode) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val numberShape = RoundedCornerShape(8.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(16f / 9f)
                .clip(numberShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outline, numberShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = nomorTiga(episode.nomor),
                fontSize = 15.sp,
                lineHeight = 15.sp,
                color = colors.primary,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            MicroLabel(stringResource(R.string.rm_tonton_sedang))
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.rm_episode_terbit, tanggalPendek(episode.tanggal)),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        QualityRow(episode.resolusi)
    }
}

/** Baris satu stream lain: nomor, peran, judul, dan mutunya. */
@Composable
private fun StreamLainRow(
    episode: Episode,
    palingBaru: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = nomorTiga(episode.nomor),
            fontSize = 13.sp,
            lineHeight = 18.2.sp,
            color = colors.primary,
        )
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
            Text(
                text = stringResource(R.string.rm_judul),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        QualityRow(episode.resolusi)
    }
}
