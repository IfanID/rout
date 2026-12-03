package com.rout.app.ui.beranda

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R

// Kerangka isi halaman, sama dengan layar Cari dan Pengaturan.
private val ContentMaxWidth = 1152.dp
private val SideNarrow = 16.dp
private val SideWide = 24.dp
private val SideBreakpoint = 480.dp
private val TopNarrow = 24.dp
private val TopWide = 32.dp
private val BottomNarrow = 48.dp
private val BottomWide = 64.dp

/**
 * Layar Beranda.
 *
 * Isinya masih rangka: judul dan keterangan kerangka proyek, belum ada bagian
 * fitur yang berjalan.
 */
@Composable
fun BerandaScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(modifier.fillMaxSize()) {
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val top = if (maxWidth <= SideBreakpoint) TopNarrow else TopWide
        val bottom = if (maxWidth <= SideBreakpoint) BottomNarrow else BottomWide

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .padding(start = side, end = side, top = top, bottom = bottom)
                    .align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = stringResource(R.string.nav_beranda),
                    fontSize = 30.sp,
                    lineHeight = 37.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.penanda_keterangan),
                    modifier = Modifier.padding(top = 12.dp),
                    fontSize = 15.sp,
                    lineHeight = 22.5.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
