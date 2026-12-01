package com.rout.app.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.R
import com.rout.app.ui.CloseButton
import kotlinx.coroutines.launch

private val TriggerShape = RoundedCornerShape(8.dp)
private val CardShape = RoundedCornerShape(8.dp)
private val SheetShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

/** Lebar maksimum panel, sama dengan popup hasil pencarian. */
private val SheetMaxWidth = 544.dp

/**
 * Pemilih isi slot tengah: baris pemicu yang menampilkan mark dan nama opsi
 * aktif, lalu panel yang naik dari dasar layar berisi pilihan berbentuk kartu.
 *
 * Pilihan yang ditekan hanya disimpan sebagai keadaan layar ini; navbar belum
 * ikut berubah. Itu disengaja untuk tahap ini.
 */
@Composable
internal fun SlotPicker(
    options: List<SlotOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }

    val current = options.firstOrNull { it.id == selected } ?: options.first()
    val arrow by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "arrow",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(TriggerShape)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outline, TriggerShape)
            .clickable(role = Role.Button, onClick = { open = true })
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlotMark(option = current, tint = colors.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(
            text = stringResource(current.label),
            modifier = Modifier.weight(1f),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(arrow),
        )
    }

    if (open) {
        SlotSheet(
            options = options,
            selected = selected,
            onSelect = {
                onSelect(it)
                open = false
            },
            onDismiss = { open = false },
        )
    }
}

/**
 * Panel pilihan slot yang naik dari dasar layar. Tirai gelap di belakangnya
 * memang disengaja: pilihan harus diambil atau dibatalkan sebelum kembali ke
 * halaman, dan panelnya mengambang di atas navbar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlotSheet(
    options: List<SlotOption>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Menutup dari dalam panel memakai animasi turun dulu, baru dilepas dari
    // komposisi. Tanpa ini panelnya hilang mendadak saat tombol tutup ditekan.
    fun tutup(after: () -> Unit) {
        scope.launch {
            sheetState.hide()
            after()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = SheetMaxWidth,
        shape = SheetShape,
        containerColor = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        // Kepala panel sudah punya tombol tutup, jadi handle geser tidak perlu.
        dragHandle = null,
        // Jarak sistem diatur sendiri. Bawaan Material menambah jarak atas yang
        // membuat kepala panel menggantung di panel yang pendek seperti ini.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        SlotSheetHeader(onDismiss = { tutup(onDismiss) })
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        SlotGrid(
            options = options,
            selected = selected,
            onSelect = { option -> tutup { onSelect(option) } },
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        )
        // Ruang untuk gesture bar supaya baris terakhir tidak tertutup.
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun SlotSheetHeader(onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    // Padding vertikalnya 4 dp, bukan 16 dp seperti panel lain: area sentuh
    // tombol tutup 48 dp sudah menyumbang 8 dp di atas dan di bawah kotak
    // 32 dp-nya, jadi kepala panel tetap setinggi 56 dp.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.pengaturan_pilih_slot),
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        CloseButton(onClick = onDismiss)
    }
}

@Composable
private fun SlotGrid(
    options: List<SlotOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        // Dua kolom, bukan satu daftar baris: empat kartu yang bentuknya
        // berulang membuat panel lebih pendek dan ritmenya tidak terbaca
        // sebagai tembok teks.
        options.chunked(2).forEachIndexed { rowIndex, pair ->
            if (rowIndex > 0) Spacer(Modifier.height(8.dp))

            // Tinggi baris ditetapkan lebih dulu lewat intrinsik minimum, lalu
            // kartu mengisi penuh, supaya semua kartu dalam satu baris sama
            // tinggi dan border bawahnya rata.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                pair.forEachIndexed { columnIndex, option ->
                    if (columnIndex > 0) Spacer(Modifier.width(8.dp))
                    SlotCard(
                        option = option,
                        active = option.id == selected,
                        onClick = { onSelect(option.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                // Baris terakhir yang hanya berisi satu kartu disisipi spacer,
                // supaya kartunya tetap selebar kolom kiri.
                if (pair.size == 1) {
                    Spacer(Modifier.width(8.dp))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SlotCard(
    option: SlotOption,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .clip(CardShape)
            .background(if (active) colors.primary.copy(alpha = 0.06f) else Color.Transparent)
            // Border ada sejak awal, bukan hanya saat terpilih: kalau hanya
            // muncul saat terpilih, kartunya terlihat melompat dan isi panel
            // ikut bergeser.
            .border(1.dp, if (active) colors.primary else colors.outlineVariant, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.align(Alignment.TopCenter),
                contentAlignment = Alignment.Center,
            ) {
                SlotMark(option = option, tint = colors.onSurfaceVariant, size = 28.dp)
            }
            // Centang di sudut, bukan di tengah: di tengah ia menambah satu
            // baris dan membuat kartu terpilih terlihat lebih penuh.
            if (active) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(option.label),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(option.description),
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            // Keterangan dipangkas dua baris supaya panjangnya yang berbeda
            // tidak membuat tinggi kartu ikut berbeda.
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
