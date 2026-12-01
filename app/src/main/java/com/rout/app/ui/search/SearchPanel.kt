package com.rout.app.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R
import com.rout.app.ui.CloseButton

/** Isi di atas kotak input panel. */
internal sealed interface SearchPanelMessage {
    /** Tidak ada apa pun: kueri masih kosong, atau hasilnya sudah ada. */
    data object None : SearchPanelMessage

    /** Kuerinya belum cukup panjang untuk dicari. */
    data object Short : SearchPanelMessage

    /** Kueri sedang diproses. */
    data object Searching : SearchPanelMessage

    /** Sudah selesai dicari dan tetap nol. */
    data class Empty(val query: String) : SearchPanelMessage
}

private val PanelShape = RoundedCornerShape(12.dp)
private val FieldShape = RoundedCornerShape(8.dp)

/** Jarak pesan keadaan ke tepi atas panel. */
private val MessageGap = 12.dp

/**
 * Panel pencarian: kolom ketik beserta pesan keadaannya.
 *
 * Bukan jendela dialog lagi. Panel ini dulu mengapung di tengah layar dengan
 * tirai gelap di belakangnya; sekarang ia menempel di dasar halaman dan tirai
 * itu dibuang, supaya halaman di belakangnya tetap terlihat: hasil pencarian
 * yang berubah saat mengetik justru itu gunanya.
 *
 * Karena bukan dialog, penempatannya diserahkan ke pemanggil lewat [modifier]:
 * panel berada di dasar, dan [SearchScreen] yang mengangkatnya saat keyboard
 * muncul.
 */
@Composable
internal fun SearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    message: SearchPanelMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Kolom langsung terisi fokus begitu panel dibuka, jadi keyboard ikut
    // muncul tanpa satu ketukan lagi.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    StackAbove(
        modifier = modifier,
        message = { PanelMessage(message) },
        content = {
            PanelBox(
                query = query,
                onQueryChange = onQueryChange,
                onDismiss = onDismiss,
                focusRequester = focusRequester,
            )
        },
    )
}

/**
 * Menaruh [message] tepat di atas [content], tanpa ikut menentukan tinggi
 * kotaknya. Tinggi tumpukan karena itu sama dengan tinggi panel saja, jadi
 * tepi bawah panel tidak bergeser saat pesannya muncul.
 */
@Composable
private fun StackAbove(
    message: @Composable () -> Unit,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            content()
            message()
        },
    ) { measurables, constraints ->
        val panel = measurables[0].measure(constraints)
        // Saat tidak ada pesan, komposabelnya tidak menghasilkan node sama
        // sekali, jadi daftar ini hanya berisi panel. Mengindeks buta ke [1]
        // membuat panel gagal dibuka justru pada keadaan yang paling sering,
        // kueri masih kosong.
        val note = measurables.getOrNull(1)?.measure(
            constraints.copy(minWidth = panel.width, maxWidth = panel.width),
        )

        layout(panel.width, panel.height) {
            panel.place(0, 0)
            if (note != null) {
                note.place(0, -note.height - MessageGap.roundToPx())
            }
        }
    }
}

@Composable
private fun PanelMessage(message: SearchPanelMessage) {
    val colors = MaterialTheme.colorScheme

    when (message) {
        SearchPanelMessage.None -> Unit

        SearchPanelMessage.Short -> Text(
            text = stringResource(R.string.cari_terlalu_pendek),
            fontSize = 14.sp,
            lineHeight = 22.4.sp,
            color = colors.onSurfaceVariant,
        )

        SearchPanelMessage.Searching -> Text(
            text = stringResource(R.string.cari_memuat),
            fontSize = 14.sp,
            lineHeight = 22.4.sp,
            color = colors.onSurfaceVariant,
        )

        is SearchPanelMessage.Empty -> Column {
            Text(
                text = stringResource(R.string.cari_tak_ada, message.query).uppercase(),
                fontSize = 13.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.08.em,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.cari_saran),
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 14.sp,
                lineHeight = 22.4.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PanelBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    focusRequester: FocusRequester,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        // Ketukan di dalam panel tidak boleh menembus ke hasil di belakangnya.
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures { } },
        color = colors.surfaceContainerHigh,
        shape = PanelShape,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cari_panel).uppercase(),
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.08.em,
                    color = colors.onSurfaceVariant,
                )
                CloseButton(onClick = onDismiss)
            }

            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                onSubmit = onDismiss,
                focusRequester = focusRequester,
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val borderColor = if (focused) colors.primary else colors.outline
    val glow = colors.primary.copy(alpha = 0.2f)
    val label = stringResource(R.string.cari_label_input)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Cincin fokus digambar di bawah kotak input: yang terlihat hanya
            // separuh luarnya, jadi bentuknya lingkaran cahaya, bukan garis
            // kedua di atas bordernya.
            .drawBehind {
                if (focused) {
                    drawRoundRect(
                        color = glow,
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = label }
                .clip(FieldShape)
                .background(colors.background)
                .border(1.dp, borderColor, FieldShape)
                .padding(start = 14.dp, end = 48.dp, top = 10.dp, bottom = 10.dp),
            textStyle = TextStyle(
                color = colors.onSurface,
                fontSize = 15.sp,
                lineHeight = 24.sp,
            ),
            singleLine = true,
            cursorBrush = SolidColor(colors.primary),
            interactionSource = interaction,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.cari_placeholder),
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    inner()
                }
            },
        )

        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .clickable(role = Role.Button, onClick = { onQueryChange("") }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cari_bersihkan),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
