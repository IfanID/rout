package com.rout.app.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.rout.app.R

private val TriggerShape = RoundedCornerShape(8.dp)
private val MenuShape = RoundedCornerShape(12.dp)
private val OptionShape = RoundedCornerShape(8.dp)
private val MenuGap = 6.dp
private val MenuEdge = 16.dp
private val TouchTarget = 48.dp

/** Lebar tetap area kode bahasa. Kode selalu dua huruf, jadi lebar tetap ini
 *  membuat tombol tidak berubah bentuk saat bahasanya diganti. */
private val CodeWidth = 28.dp

/**
 * Pemilih bahasa: satu tombol di pojok kanan baris judul, lalu menu yang
 * muncul tepat di bawahnya, rata kanan supaya tidak keluar layar.
 *
 * Aplikasi ini hanya berbahasa Indonesia, jadi memilih bahasa di sini baru
 * mengganti kode di tombolnya; teks halaman belum ikut berubah. Menunya tetap
 * dibuat lengkap supaya tata letaknya siap saat terjemahan menyusul.
 */
@Composable
internal fun LocaleSwitcher(
    languages: List<LanguageOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val gapPx = with(density) { MenuGap.roundToPx() }
    val edgePx = with(density) { MenuEdge.roundToPx() }
    val label = stringResource(R.string.pengaturan_pilih_bahasa)

    val arrow by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "arrow",
    )

    Box(modifier) {
        // Area sentuh 48 dp, sedangkan kotak visualnya lebih pendek. Tombol
        // duduk di baris judul, jadi memperbesar kotak visualnya akan
        // menenggelamkan judulnya sendiri.
        Box(
            modifier = Modifier
                .heightIn(min = TouchTarget)
                .clickable(role = Role.Button, onClick = { open = !open }),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    // Kode bahasa dan ikonnya diwakili satu label yang utuh
                    // bagi pembaca layar.
                    .clearAndSetSemantics { contentDescription = label }
                    .border(1.dp, colors.outline, TriggerShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_languages),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = selected.uppercase(),
                    modifier = Modifier.width(CodeWidth),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.04.em,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(14.dp)
                        .rotate(arrow),
                )
            }
        }

        if (open) {
            Popup(
                popupPositionProvider = remember(gapPx, edgePx) {
                    MenuPosition(gapPx = gapPx, edgePx = edgePx)
                },
                onDismissRequest = { open = false },
                properties = PopupProperties(
                    focusable = true,
                    // `usePlatformDefaultWidth = false` wajib supaya lebar
                    // menu mengikuti isinya, bukan lebar bawaan platform.
                    usePlatformDefaultWidth = false,
                ),
            ) {
                LocaleMenu(
                    languages = languages,
                    selected = selected,
                    onSelect = {
                        onSelect(it)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun LocaleMenu(
    languages: List<LanguageOption>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        color = colors.surfaceContainerHigh,
        shape = MenuShape,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 8.dp,
    ) {
        // Lebar menu mengikuti opsi terpanjang, bukan lebar layar: mark
        // latar opsi aktif harus selebar barisnya, jadi barisnya yang
        // disamakan lebar, bukan barisnya yang dibiarkan seadanya.
        Column(
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .padding(6.dp),
        ) {
            languages.forEach { language ->
                val active = language.code == selected

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(OptionShape)
                        .background(
                            if (active) colors.primary.copy(alpha = 0.06f) else Color.Transparent,
                        )
                        .clickable(role = Role.Button) { onSelect(language.code) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(language.name),
                        fontSize = 15.sp,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = language.code.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.06.em,
                        color = colors.onSurfaceVariant,
                    )
                    if (active) {
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Menu menempel 6 dp di bawah tombol dan tepi kanannya sejajar dengan tepi
 * kanan tombol, jadi ia tumbuh ke kiri dan tidak pernah keluar layar.
 */
private class MenuPosition(
    private val gapPx: Int,
    private val edgePx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - edgePx - popupContentSize.width).coerceAtLeast(edgePx)
        val x = (anchorBounds.right - popupContentSize.width).coerceIn(edgePx, maxX)
        return IntOffset(x, anchorBounds.bottom + gapPx)
    }
}
