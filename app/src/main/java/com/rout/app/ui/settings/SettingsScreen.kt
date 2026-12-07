package com.rout.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R
import com.rout.app.runningman.viu.ModelTerjemahanViu
import com.rout.app.runningman.viu.StatusModelTerjemahan
import com.rout.app.runningman.viu.siapkanModelTerjemahanViu
import com.rout.app.runningman.viu.unduhUlangModelTerjemahanViu
import kotlinx.coroutines.launch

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
 * beberapa kontrol pengaturan.
 *
 * Judul dan tombol bahasa duduk di satu baris dengan judul diratakan ke atas,
 * bukan ke tengah: meratakan ke tengah akan menurunkan judul sekitar 5 dp
 * dari posisinya di layar lain, karena tombolnya setinggi 48 dp.
 */
@Composable
fun SettingsScreen(
    ingatHalaman: Boolean,
    ingatGulir: Boolean,
    onIngatHalamanChange: (Boolean) -> Unit,
    onIngatGulirChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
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

                Text(
                    text = stringResource(R.string.pengaturan_ingat).uppercase(),
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    fontSize = 13.sp,
                    lineHeight = 20.8.sp,
                    letterSpacing = 0.08.em,
                    color = colors.onSurfaceVariant,
                )

                SaklarBaris(
                    judul = stringResource(R.string.pengaturan_ingat_halaman),
                    keterangan = stringResource(R.string.pengaturan_ingat_halaman_ket),
                    nyala = ingatHalaman,
                    onUbah = onIngatHalamanChange,
                )
                SaklarBaris(
                    judul = stringResource(R.string.pengaturan_ingat_gulir),
                    keterangan = stringResource(R.string.pengaturan_ingat_gulir_ket),
                    nyala = ingatGulir,
                    onUbah = onIngatGulirChange,
                )

                Text(
                    text = stringResource(R.string.pengaturan_terjemahan).uppercase(),
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                    fontSize = 13.sp,
                    lineHeight = 20.8.sp,
                    letterSpacing = 0.08.em,
                    color = colors.onSurfaceVariant,
                )

                BarisModelTerjemahan()
            }
        }
    }
}

/**
 * Satu baris saklar: judul dan keterangannya di kiri, saklarnya di kanan.
 *
 * Seluruh barisnya bisa ditekan, bukan cuma kotak saklarnya, dan tingginya
 * dipatok minimal 48 dp supaya nyaman disentuh. Saklarnya sendiri diberi
 * `onCheckedChange` kosong supaya tekanannya ditangani barisnya, jadi pembaca
 * layar tidak mengumumkan dua kontrol untuk hal yang sama.
 */
@Composable
private fun SaklarBaris(
    judul: String,
    keterangan: String,
    nyala: Boolean,
    onUbah: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = nyala,
                role = Role.Switch,
                onValueChange = onUbah,
            )
            .heightIn(min = 48.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
        ) {
            Text(
                text = judul,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Text(
                text = keterangan,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Switch(
            checked = nyala,
            onCheckedChange = null,
        )
    }
}

/**
 * Baris status model terjemahan ML Kit: keadaannya di kiri, aksinya di kanan.
 *
 * Keadaan sesungguhnya ditanyakan langsung ke Play services saat baris ini
 * dibuka, karena pekerjaan latar bisa selesai selagi aplikasi tertutup. Tombol
 * aksi hanya muncul saat modelnya belum ada atau unduhannya pernah gagal; saat
 * unduhan berjalan dipakai penanda putar, dan saat sudah siap tidak ada aksi.
 *
 * Modelnya disiapkan di perangkat lewat Play services, bukan ditanam di APK:
 * sekitar 30 MB sekali unduh, setelah itu terjemahan berjalan tanpa jaringan.
 */
@Composable
private fun BarisModelTerjemahan() {
    val colors = MaterialTheme.colorScheme
    val konteks = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by ModelTerjemahanViu.status.collectAsState()

    LaunchedEffect(Unit) { ModelTerjemahanViu.periksa(konteks) }

    val keterangan = when (status) {
        StatusModelTerjemahan.BELUM -> stringResource(R.string.pengaturan_model_belum)
        StatusModelTerjemahan.MENYIAPKAN -> stringResource(R.string.pengaturan_model_menyiapkan)
        StatusModelTerjemahan.TERUNDUH -> stringResource(R.string.pengaturan_model_terunduh)
        StatusModelTerjemahan.GAGAL -> stringResource(R.string.pengaturan_model_gagal)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.pengaturan_model_judul),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Text(
                text = keterangan,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onSurfaceVariant,
            )
        }

        when (status) {
            StatusModelTerjemahan.BELUM -> TextButton(
                onClick = { siapkanModelTerjemahanViu(konteks, paksa = true) },
            ) {
                Text(stringResource(R.string.pengaturan_model_unduh))
            }

            StatusModelTerjemahan.GAGAL -> TextButton(
                onClick = { siapkanModelTerjemahanViu(konteks, paksa = true) },
            ) {
                Text(stringResource(R.string.pengaturan_model_cobaLagi))
            }

            StatusModelTerjemahan.MENYIAPKAN -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
            )

            StatusModelTerjemahan.TERUNDUH -> Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { scope.launch { ModelTerjemahanViu.hapus(konteks) } }) {
                    Text(stringResource(R.string.pengaturan_model_hapus))
                }
                TextButton(
                    onClick = { scope.launch { unduhUlangModelTerjemahanViu(konteks) } },
                ) {
                    Text(stringResource(R.string.pengaturan_model_unduh_ulang))
                }
            }
        }
    }
}
