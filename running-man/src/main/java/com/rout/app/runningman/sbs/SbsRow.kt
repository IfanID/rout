package com.rout.app.runningman.sbs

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
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.Badge
import com.rout.app.runningman.ui.EpisodeTerakhirBadge
import com.rout.app.runningman.ui.sorot
import com.rout.app.runningman.ui.tanggalPendek

/**
 * Satu baris daftar Arsip SBS: sampul, nomor episode, judul, dan tanggal
 * tayangnya.
 *
 * Judulnya ditulis apa adanya dari SBS, dan memang berbahasa Korea; penanda
 * episodenya yang bisa dibaca pemakai, dan episode khusus ditulis "Spesial"
 * tanpa nomor lewat [labelSbs]. [kueri] mengisi sorotan nomor saat halaman
 * sedang mencari, sedangkan di daftar biasa nilainya kosong. [terakhir]
 * menandai baris yang terakhir dibuka, sama seperti daftar abyss dan Viu.
 *
 * Baris yang tidak gratis diberi label "Pratinjau", sebab di Rout yang bisa
 * diputar cuma cuplikan satu menitnya. Penandanya datang dari [EpisodeSbs.gratis],
 * dan itu cuma petunjuk dari daftar SBS: keputusan sebenarnya dibaca dari
 * jawaban detail di layar menonton.
 */
@Composable
internal fun SbsRow(
    episode: EpisodeSbs,
    kueri: String,
    onOpen: () -> Unit,
    terakhir: Boolean = false,
    modifier: Modifier = Modifier,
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
                onClickLabel = bukaLabelSbs(episode),
                onClick = onOpen,
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SampulSbs(episode.nomor, episode.gambar, tampilNomor = !episode.spesial)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sorot(
                        teks = labelSbs(episode),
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
                if (!episode.gratis) {
                    Spacer(Modifier.width(8.dp))
                    Badge(stringResource(R.string.rm_sbs_pratinjau))
                }
            }
            if (episode.judul.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                // Judulnya dipangkas satu baris supaya tinggi barisnya seragam
                // walau judul Korea-nya panjang; judul lengkapnya ada di kartu
                // keterangan layar menonton.
                Text(
                    text = episode.judul,
                    fontSize = 13.sp,
                    lineHeight = 18.2.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val tanggal = episode.tanggal
            if (tanggal != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tanggalPendek(tanggal),
                    fontSize = 12.sp,
                    lineHeight = 16.8.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (terakhir) {
            Spacer(Modifier.width(10.dp))
            EpisodeTerakhirBadge()
        }
    }
}
