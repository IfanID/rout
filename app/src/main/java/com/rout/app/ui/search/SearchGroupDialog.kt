package com.rout.app.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.rout.app.R
import com.rout.app.ui.CloseButton

private val DialogShape = RoundedCornerShape(12.dp)
private val DialogMaxWidth = 544.dp
private val DialogEdge = 16.dp
private val DialogMaxHeightCap = 704.dp

/**
 * Popup daftar lengkap satu kelompok hasil.
 *
 * Bukan halaman dan bukan tujuan baru: hasil campuran tetap ada di belakang,
 * dan popup hanya menampilkan kelompok yang tombolnya ditekan. Untuk kelompok
 * lain, popup ditutup lalu tombol "Lihat semua" di kelompok itu ditekan.
 */
@Composable
internal fun SearchGroupDialog(
    title: String,
    type: ResultType,
    results: List<SearchResult>,
    query: String,
    onResultClick: (SearchResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .padding(DialogEdge),
            contentAlignment = Alignment.Center,
        ) {
            val wide = maxWidth >= WideLayoutBreakpoint
            val maxHeight = minOf(maxHeight * 0.85f, DialogMaxHeightCap)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = DialogMaxWidth)
                    .heightIn(max = maxHeight)
                    // Bagian kosong panel tidak boleh menutup popup.
                    .pointerInput(Unit) { detectTapGestures { } },
                color = colors.surfaceContainerHigh,
                shape = DialogShape,
                border = BorderStroke(1.dp, colors.outline),
                shadowElevation = 8.dp,
            ) {
                Column {
                    DialogHeader(
                        title = title,
                        count = results.size,
                        onDismiss = onDismiss,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.outlineVariant),
                    )
                    DialogBody(
                        type = type,
                        results = results,
                        query = query,
                        wide = wide,
                        onResultClick = onResultClick,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogHeader(
    title: String,
    count: Int,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    // Padding vertikalnya 4 dp, bukan 12 dp seperti kotak visualnya: area
    // sentuh tombol tutup 48 dp sudah menyumbang 8 dp di atas dan di bawah
    // kotak 32 dp-nya, jadi kepala panel tetap setinggi 56 dp.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title.uppercase(),
                modifier = Modifier.alignByBaseline(),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.08.em,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = count.toString(),
                modifier = Modifier.alignByBaseline(),
                fontSize = 14.sp,
                lineHeight = 16.sp,
                color = colors.onSurfaceVariant,
            )
        }
        CloseButton(onClick = onDismiss)
    }
}

@Composable
private fun DialogBody(
    type: ResultType,
    results: List<SearchResult>,
    query: String,
    wide: Boolean,
    onResultClick: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    // Hanya klip yang ditampilkan bertahap: kelompok lain muat seluruhnya
    // sekaligus, jadi tombol "Muat lebih banyak" tidak punya arti di situ.
    val paginated = type == ResultType.CLIP
    var shown by remember { mutableIntStateOf(minOf(GROUP_PAGE_STEP, results.size)) }
    val visible = results.take(shown)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
    ) {
        visible.forEachIndexed { index, result ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            SearchResultRow(
                result = result,
                query = query,
                wide = wide,
                onClick = { onResultClick(result) },
            )
        }

        if (paginated && shown < results.size) {
            LoadMoreButton(
                shown = shown,
                total = results.size,
                onClick = { shown = minOf(shown + GROUP_PAGE_STEP, results.size) },
                modifier = Modifier.padding(top = 12.dp),
            )
        } else if (paginated && results.isNotEmpty()) {
            Text(
                text = stringResource(R.string.cari_selesai),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LoadMoreButton(
    shown: Int,
    total: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cari_muat_lagi, shown, total),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colors.onSurfaceVariant,
        )
    }
}
