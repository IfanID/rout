package com.rout.app.runningman.klip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.model.Klip
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.durasi
import com.rout.app.runningman.ui.tanggalPendek

private val RowShape = RoundedCornerShape(12.dp)

/**
 * Daftar klip. Dipakai tiga halaman, jadi bentuknya satu kali di sini:
 * beranda memakainya dengan [tinggiMaks] supaya kotaknya tidak memanjang,
 * sedangkan halaman klip dan satu klip membiarkannya ikut meninggi bersama
 * halamannya.
 */
@Composable
internal fun KlipList(
    daftar: List<Klip>,
    onOpen: (Klip) -> Unit,
    modifier: Modifier = Modifier,
    tinggiMaks: Dp? = null,
) {
    val isi: @Composable () -> Unit = {
        daftar.forEachIndexed { posisi, klip ->
            if (posisi > 0) Spacer(Modifier.height(8.dp))
            KlipRow(klip = klip, onClick = { onOpen(klip) })
        }
    }

    if (tinggiMaks == null) {
        Column(modifier) { isi() }
    } else {
        Column(
            modifier = modifier
                .heightIn(max = tinggiMaks)
                .verticalScroll(rememberScrollState()),
        ) { isi() }
    }
}

/** Satu baris klip: thumbnail 16:9, judul, dan keterangan episode-tanggal. */
@Composable
private fun KlipRow(klip: Klip, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, RowShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(klip.detik)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = klip.judul,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = keteranganKlip(klip),
                fontSize = 13.sp,
                lineHeight = 18.2.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Pengganti thumbnail: kotak bergaris 16:9 berisi ikon putar. Gambar asli
 * belum ada, dan kotak kosong lebih jujur daripada gambar karangan.
 */
@Composable
private fun Thumbnail(detik: Int) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .width(96.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_play),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = durasi(detik),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 4.dp, vertical = 1.dp),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            color = Color.White,
        )
    }
}

/** Episode dan tanggal digabung jadi satu baris, dan tanggal yang kosong pun
 *  masih terbaca sebagai keterangan yang utuh. */
@Composable
private fun keteranganKlip(klip: Klip): String =
    stringResource(R.string.rm_episode, klip.nomorEpisode) + " · " + tanggalPendek(klip.tanggal)
