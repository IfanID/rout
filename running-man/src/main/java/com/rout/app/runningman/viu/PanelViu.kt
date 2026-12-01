package com.rout.app.runningman.viu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.nomorTiga

// Jumlah episode lain yang ditampilkan. Satu layar lebih dari cukup, dan daftar
// yang lebih panjang hanya mengulang arsip Viu.
private const val JumlahLainViu = 8

/**
 * Isi yang bisa digulir di bawah gambar video: keterangan episode yang sedang
 * diputar, jalan ke episode sebelum dan sesudah, lalu daftar episode lain.
 *
 * Susunannya meniru halaman streaming SBS supaya dua layar menonton Rout terasa
 * sama. Bedanya cuma isinya: Viu tidak memberi mutu gambar, jadi kartunya memakai
 * tanggal dan durasi.
 */
@Composable
internal fun PanelViu(
    daftar: List<EpisodeViu>,
    diputar: EpisodeViu,
    onBukaViu: () -> Unit,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val sebelum = daftar.filter { it.nomor < diputar.nomor }.maxByOrNull { it.nomor }
    val sesudah = daftar.filter { it.nomor > diputar.nomor }.minByOrNull { it.nomor }
    val terbaru = daftar.maxOfOrNull { it.nomor }
    val lain = daftar
        .filter { it.nomor != diputar.nomor }
        .sortedByDescending { it.nomor }
        .take(JumlahLainViu)

    val gulir = rememberScrollState()
    // Episode baru dimulai dari atas lagi, bukan meneruskan posisi episode lama.
    LaunchedEffect(diputar.nomor) { gulir.scrollTo(0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .verticalScroll(gulir)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.rm_viu_tonton_judul, diputar.nomor),
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val keterangan = keteranganViu(diputar)
        if (keterangan.isNotBlank()) {
            Text(
                text = keterangan,
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = stringResource(R.string.rm_viu_buka),
            onClick = onBukaViu,
            iconRes = R.drawable.ic_external_link,
            iconAtEnd = true,
        )

        Spacer(Modifier.height(20.dp))
        KartuDiputar(diputar)

        if (sebelum != null || sesudah != null) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (sebelum != null) {
                    SecondaryButton(
                        text = stringResource(R.string.rm_tonton_sebelum, sebelum.nomor),
                        onClick = { onPilih(sebelum.nomor) },
                        iconRes = R.drawable.ic_arrow_left,
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (sesudah != null) {
                    SecondaryButton(
                        text = stringResource(R.string.rm_tonton_sesudah, sesudah.nomor),
                        onClick = { onPilih(sesudah.nomor) },
                        iconRes = R.drawable.ic_arrow_right,
                        iconAtEnd = true,
                    )
                }
            }
        }

        if (lain.isNotEmpty()) {
            SectionHeading(stringResource(R.string.rm_viu_episode_lain))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lain.forEach { satu ->
                    ViuRow(
                        episode = satu,
                        kueri = "",
                        onOpen = { onPilih(satu.nomor) },
                        palingBaru = satu.nomor == terbaru,
                    )
                }
            }
        }
    }
}

/** Kartu keterangan episode yang sedang diputar: nomor, tanggal, dan durasi. */
@Composable
private fun KartuDiputar(episode: EpisodeViu) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val numberShape = RoundedCornerShape(8.dp)
    val keterangan = keteranganViu(episode)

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
            if (keterangan.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = keterangan,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
