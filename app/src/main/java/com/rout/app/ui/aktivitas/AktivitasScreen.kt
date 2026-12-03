package com.rout.app.ui.aktivitas

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R
import com.rout.app.aktivitas.Aktivitas
import com.rout.app.aktivitas.JenisAktivitas

// Kerangka isi halaman. Nilainya ditulis ulang di sini alih-alih dipakai
// bersama layar Cari dan Pengaturan: ketiganya harus tampak identik hari ini,
// tetapi satu layar tidak boleh ikut bergeser saat layar lain diubah.
private val ContentMaxWidth = 1152.dp
private val SideNarrow = 16.dp
private val SideWide = 24.dp
private val SideBreakpoint = 480.dp
private val TopNarrow = 24.dp
private val TopWide = 32.dp
private val BottomNarrow = 48.dp
private val BottomWide = 64.dp

/** Saringan jenis peristiwa di halaman riwayat. */
private enum class FilterAktivitas(@StringRes val label: Int) {
    SEMUA(R.string.aktivitas_filter_semua),
    TAYANG(R.string.aktivitas_filter_tayang),
    VIU(R.string.aktivitas_filter_viu),
}

/**
 * Layar riwayat aktivitas: seluruh peristiwa yang pernah diumumkan lewat
 * notifikasi di perangkat ini.
 *
 * Halaman ini yang menandai semua entri terbaca, bukan panel lonceng: yang
 * tampil di panel cuma ringkasan, dan titik yang hilang sebelum isinya benar
 * terbaca tidak memberi kabar apa pun.
 *
 * Isinya masuk sebagai parameter, bukan dibaca sendiri, supaya layarnya tetap
 * bisa dipratinjau tanpa simpanan.
 */
@Composable
fun AktivitasScreen(
    aktivitas: List<Aktivitas>,
    onTandaiSemua: () -> Unit,
    onHapus: (Long) -> Unit,
    onKosongkan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { onTandaiSemua() }

    var filter by rememberSaveable { mutableStateOf(FilterAktivitas.SEMUA) }
    var konfirmasi by rememberSaveable { mutableStateOf(false) }

    val tersaring = remember(aktivitas, filter) {
        when (filter) {
            FilterAktivitas.SEMUA -> aktivitas
            FilterAktivitas.TAYANG -> aktivitas.filter { it.jenis == JenisAktivitas.TAYANG }
            FilterAktivitas.VIU -> aktivitas.filter { it.jenis == JenisAktivitas.VIU }
        }
    }
    // Kelompok tanggal, dari yang terbaru. Di dalam kelompoknya urutannya
    // sudah menurun karena simpanannya menyimpan yang baru di depan.
    val kelompok = remember(tersaring) {
        tersaring
            .groupBy { tanggalLokal(it.pada) }
            .toSortedMap(compareByDescending { it })
    }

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
                    text = stringResource(R.string.aktivitas_judul),
                    fontSize = 30.sp,
                    lineHeight = 37.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em,
                    color = colors.onSurface,
                )

                if (aktivitas.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.aktivitas_jumlah, aktivitas.size),
                        modifier = Modifier.padding(top = 12.dp),
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = colors.onSurfaceVariant,
                    )
                    BarisFilter(
                        selected = filter,
                        onSelect = { filter = it },
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }

                when {
                    aktivitas.isEmpty() -> Text(
                        text = stringResource(R.string.aktivitas_kosong),
                        modifier = Modifier.padding(top = 16.dp),
                        fontSize = 15.sp,
                        lineHeight = 22.5.sp,
                        color = colors.onSurfaceVariant,
                    )

                    tersaring.isEmpty() -> Text(
                        text = stringResource(R.string.aktivitas_kosong_filter),
                        modifier = Modifier.padding(top = 24.dp),
                        fontSize = 15.sp,
                        lineHeight = 22.5.sp,
                        color = colors.onSurfaceVariant,
                    )

                    else -> kelompok.forEach { (tanggal, isi) ->
                        Text(
                            text = labelTanggal(tanggal).uppercase(),
                            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            color = colors.onSurfaceVariant,
                        )
                        isi.forEachIndexed { index, entri ->
                            if (index > 0) GarisPemisah()
                            key(entri.id) { BarisGeser(entri = entri, onHapus = onHapus) }
                        }
                    }
                }

                if (aktivitas.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    TombolHapusSemua(onClick = { konfirmasi = true })
                }
            }
        }
    }

    if (konfirmasi) {
        KonfirmasiHapusDialog(
            onKonfirmasi = {
                konfirmasi = false
                onKosongkan()
            },
            onBatal = { konfirmasi = false },
        )
    }
}

@Composable
private fun BarisFilter(
    selected: FilterAktivitas,
    onSelect: (FilterAktivitas) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterAktivitas.entries.forEach { opsi ->
            ChipFilter(
                label = stringResource(opsi.label),
                selected = opsi == selected,
                onClick = { onSelect(opsi) },
            )
        }
    }
}

@Composable
private fun ChipFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    // Kotak visualnya 32 dp, tetapi area sentuhnya 48 dp: chip yang setinggi
    // target sentuh akan terlihat berat, sedangkan 32 dp terlalu kecil untuk
    // jari.
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(if (selected) colors.primary else Color.Transparent)
                .border(1.dp, if (selected) colors.primary else colors.outline, shape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * Baris yang bisa digeser ke kiri untuk menghapus.
 *
 * Hapus lewat geser saja tidak terjangkau pembaca layar, jadi barisnya juga
 * membawa aksi khusus "Hapus aktivitas ini" yang bisa dipanggil TalkBack.
 */
@Composable
private fun BarisGeser(entri: Aktivitas, onHapus: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val state = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled,
        positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold,
    )

    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.error)
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = colors.onError,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        gesturesEnabled = true,
        onDismiss = { nilai ->
            if (nilai == SwipeToDismissBoxValue.EndToStart) onHapus(entri.id)
        },
    ) {
        BarisAktivitas(entri = entri, onHapus = onHapus)
    }
}

@Composable
private fun BarisAktivitas(entri: Aktivitas, onHapus: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hapus = stringResource(R.string.aktivitas_hapus_satu)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Latar wajib pekat: tanpa ini warna hapus di belakang geseran
            // tembus lewat padding barisnya.
            .background(colors.background)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(hapus) {
                        onHapus(entri.id)
                        true
                    },
                )
            }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconJenis(
            jenis = entri.jenis,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = pesanAktivitas(entri),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = jamMenit(entri.pada),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onSurfaceVariant,
            )
        }
        if (!entri.dibaca) {
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(6.dp)
                    .background(colors.primary, CircleShape),
            )
        }
    }
}

@Composable
private fun GarisPemisah() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.outlineVariant),
    )
}

@Composable
private fun TombolHapusSemua(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .border(1.dp, colors.error, shape)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.aktivitas_hapus),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.error,
        )
    }
}

/** Kalimat satu peristiwa. Dipakai halaman ini dan panel lonceng. */
@Composable
internal fun pesanAktivitas(entri: Aktivitas): String = when (entri.jenis) {
    JenisAktivitas.TAYANG -> stringResource(R.string.aktivitas_tayang, entri.nomor)
    JenisAktivitas.VIU -> stringResource(R.string.aktivitas_viu, entri.nomor)
}

/** Ikon jenis peristiwa. Dipakai halaman ini dan panel lonceng. */
@Composable
internal fun IconJenis(jenis: JenisAktivitas, tint: Color, modifier: Modifier) {
    when (jenis) {
        JenisAktivitas.TAYANG -> Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )

        JenisAktivitas.VIU -> Icon(
            painter = painterResource(R.drawable.ic_film),
            contentDescription = null,
            tint = tint,
            modifier = modifier,
        )
    }
}
