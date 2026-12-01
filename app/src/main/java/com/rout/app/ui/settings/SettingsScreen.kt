package com.rout.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R

// Kerangka isi halaman. Nilainya sengaja ditulis ulang di sini alih-alih
// dipakai bersama layar Cari: keduanya harus tampak identik hari ini, tetapi
// satu layar tidak boleh ikut bergeser saat layar lain diubah.
private val ContentMaxWidth = 1152.dp
private val SideNarrow = 16.dp
private val SideWide = 24.dp
private val SideBreakpoint = 480.dp
private val TopNarrow = 24.dp
private val TopWide = 32.dp
private val BottomNarrow = 48.dp
private val BottomWide = 64.dp

/**
 * Layar Pengaturan.
 *
 * Kerangkanya sama dengan layar Cari: judul 30 sp bold di kiri atas, kolom
 * isi maksimum 1152 dp, dan jarak tepi yang sama. Yang berbeda cuma isinya:
 * dua kontrol pengaturan.
 *
 * Judul dan tombol bahasa duduk di satu baris dengan judul diratakan ke atas,
 * bukan ke tengah: meratakan ke tengah akan menurunkan judul sekitar 5 dp
 * dari posisinya di layar lain, karena tombolnya setinggi 48 dp.
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    // Pilihan ini hidup selama aplikasi dipakai. Belum disimpan ke disk, dan
    // pemilih slot belum mengubah navbar.
    var selectedSlot by rememberSaveable { mutableStateOf(defaultSlotId) }
    var selectedLanguage by rememberSaveable { mutableStateOf(defaultLanguageCode) }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = stringResource(R.string.nav_pengaturan),
                        fontSize = 30.sp,
                        lineHeight = 37.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em,
                        color = colors.onSurface,
                    )
                    LocaleSwitcher(
                        languages = languageOptions,
                        selected = selectedLanguage,
                        onSelect = { selectedLanguage = it },
                    )
                }

                Text(
                    text = stringResource(R.string.pengaturan_slot).uppercase(),
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    fontSize = 13.sp,
                    lineHeight = 20.8.sp,
                    letterSpacing = 0.08.em,
                    color = colors.onSurfaceVariant,
                )

                SlotPicker(
                    options = slotOptions,
                    selected = selectedSlot,
                    onSelect = { selectedSlot = it },
                )
            }
        }
    }
}
