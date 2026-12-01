package com.rout.app.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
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
import com.rout.app.ui.theme.Theme

/** Satu peristiwa yang tampil di panel lonceng. */
data class ActivityItem(
    val id: Int,
    val message: String,
    val read: Boolean,
)

// Ukuran header dan panel lonceng.
private val ContentMaxWidth = 1152.dp      // lebar isi maksimum
private val SideNarrow = 16.dp             // padding samping di layar sempit
private val SideWide = 24.dp               // padding samping di layar lebar
private val SideBreakpoint = 480.dp        // batas antara sempit dan lebar
private val EdgeZoneWidth = 56.dp          // lebar kotak tepi (merek dan lonceng)
private val HeaderRowHeight = 25.6.dp      // tinggi baris teks header
private val HeaderRowPadding = 3.dp        // padding atas-bawah baris
private val LogoGap = 8.dp                 // jarak ikon ke kata merek
private val BellBoxHeight = 24.dp          // ikon 18 dp + padding 3 dp atas-bawah
private val BellEndPadding = 7.dp          // jarak ikon ke tepi kanan kotak
private val BellRadius = 8.dp              // radius sudut kotak lonceng
private val PanelWidth = 320.dp            // lebar panel
private val PanelMaxHeight = 384.dp        // tinggi maksimum panel
private val PanelGap = 8.dp                // jarak panel ke bawah garis header
private val PanelEdgeMin = 16.dp           // jarak minimum panel ke tepi layar
private val PanelViewportReserve = 128.dp  // ruang yang disisakan di bawah panel

private val LineHeight = 25.6.sp

/**
 * Header atas: merek di kiri, judul layar di tengah, lonceng di kanan.
 *
 * Padding samping dan jarak antar kolom memakai satu nilai: 16 dp di layar
 * sempit dan 24 dp di layar lebar. Isinya dibatasi 1152 dp lalu dipusatkan,
 * supaya di layar lebar lonceng dan panel tetap duduk di dalam kolom isi,
 * tidak menempel ke dinding layar.
 *
 * Dua zona tepi sama lebar 56 dp - kotak merek dan kotak lonceng - supaya
 * header simetris dan kotak judul terpusat oleh konstruksi. Kotak lonceng
 * selebar zona merek itu, bukan persegi, jadi penanda tekannya lonjong dan
 * sejajar dengan merek di kiri.
 *
 * Tinggi header 32,6 dp: 3 dp + 25,6 dp + 3 dp + garis 1 dp.
 */
@Composable
fun Header(
    title: String,
    modifier: Modifier = Modifier,
    activities: List<ActivityItem> = emptyList(),
) {
    val colors = MaterialTheme.colorScheme
    val unread = activities.count { !it.read }
    var panelOpen by rememberSaveable { mutableStateOf(false) }

    val density = LocalDensity.current
    val windowHeight = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val contentWidth = minOf(ContentMaxWidth, maxWidth - side * 2).coerceAtLeast(0.dp)
        val contentInset = ((maxWidth - side * 2 - contentWidth) / 2).coerceAtLeast(0.dp)

        // Panel 320 dp yang rata kanan, tepinya 8 dp dari tepi layar, sama
        // dengan jarak atasnya ke garis header. Di layar yang lebih lebar dari
        // kolom isi, inset ikut menyesuaikan lewat contentInset.
        val panelWidth = minOf(PanelWidth, maxWidth - PanelEdgeMin * 2).coerceAtLeast(0.dp)
        val panelMaxHeight = minOf(PanelMaxHeight, windowHeight - PanelViewportReserve)
            .coerceAtLeast(0.dp)

        val panelRightInset = with(density) { (contentInset + PanelGap).roundToPx() }
        val panelLeftMin = with(density) { PanelEdgeMin.roundToPx() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainer)
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = side, vertical = HeaderRowPadding),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .width(contentWidth)
                        .height(HeaderRowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Brand()
                    Spacer(Modifier.width(side))
                    Text(
                        text = title,
                        modifier = Modifier.weight(1f),
                        fontSize = 16.sp,
                        lineHeight = LineHeight,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(side))
                    Bell(unread = unread, onToggle = { panelOpen = !panelOpen })
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )

            // Popup dianker ke kolom header, bukan ke kotak lonceng, supaya
            // tepi atasnya tepat di bawah garis header ini.
            if (panelOpen) {
                Popup(
                    popupPositionProvider = remember(panelRightInset, panelLeftMin) {
                        PanelPositionProvider(
                            belowPx = with(density) { PanelGap.roundToPx() },
                            rightPx = panelRightInset,
                            leftPx = panelLeftMin,
                        )
                    },
                    onDismissRequest = { panelOpen = false },
                    // `usePlatformDefaultWidth = false` wajib: tanpa itu
                    // platform yang mengatur lebar popup, sehingga provider
                    // posisi kita tidak dipakai penuh.
                    properties = PopupProperties(
                        focusable = true,
                        usePlatformDefaultWidth = false,
                    ),
                ) {
                    ActivityPanel(
                        width = panelWidth,
                        maxHeight = panelMaxHeight,
                        activities = activities,
                        onClose = { panelOpen = false },
                    )
                }
            }
        }
    }
}

/** Merek: ikon crosshair cyan lalu kata "Rout". Lebar kotak 56 dp supaya sama
 *  dengan kotak lonceng; isinya dibiarkan mengalir ke kanan supaya kata
 *  merek tidak pernah terpotong. */
@Composable
private fun Brand() {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.width(EdgeZoneWidth)) {
        Row(
            modifier = Modifier.wrapContentWidth(unbounded = true, align = Alignment.Start),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_crosshair),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(LogoGap))
            Text(
                text = stringResource(R.string.merek),
                fontSize = 16.sp,
                lineHeight = LineHeight,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.01).em,
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Tombol lonceng: kotak 56 kali 24 dp sama dengan kotak merek, ikon rata
 * kanan dengan padding 7 dp, lalu kotaknya digeser 7 dp ke kanan supaya ikon
 * berhenti 16 dp dari tepi kolom isi. Penanda tekan memakai cyan.
 */
@Composable
private fun Bell(
    unread: Int,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(BellRadius)

    // Jumlah yang belum dibaca ikut diucapkan, karena titik badge sendiri
    // tidak membawa teks.
    val label = if (unread > 0) {
        stringResource(R.string.notifikasi_buka_baru, unread)
    } else {
        stringResource(R.string.notifikasi_buka)
    }

    Box(
        modifier = Modifier
            .width(EdgeZoneWidth)
            .height(BellBoxHeight)
            .offset(x = BellEndPadding)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                role = Role.Button,
                onClick = onToggle,
            )
            // Cincin fokus untuk D-pad dan keyboard.
            .border(
                width = 2.dp,
                color = if (focused) colors.primary else Color.Transparent,
                shape = shape,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = label,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .padding(end = BellEndPadding)
                .size(18.dp),
        )
        if (unread > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 2.dp)
                    .size(8.dp)
                    .background(colors.primary, CircleShape)
                    .clearAndSetSemantics {},
            )
        }
    }
}

/**
 * Menempelkan panel 8 dp di bawah tepi pemberitanya, yaitu kolom header, dan
 * [rightPx] dari tepi kanan layar. [leftPx] adalah batas kiri, dipakai kalau
 * panelnya lebih lebar dari ruang yang tersisa.
 */
private class PanelPositionProvider(
    private val belowPx: Int,
    private val rightPx: Int,
    private val leftPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (windowSize.width - rightPx - popupContentSize.width).coerceAtLeast(leftPx)
        return IntOffset(x, anchorBounds.bottom + belowPx)
    }
}

@Composable
private fun ActivityPanel(
    width: Dp,
    maxHeight: Dp,
    activities: List<ActivityItem>,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = Modifier
            .width(width)
            .heightIn(max = maxHeight),
        // Satu lapis lebih terang dari header.
        color = colors.surfaceContainerHigh,
        shape = shape,
        border = BorderStroke(1.dp, colors.outline),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                // Clip di dalam Surface, bukan di modifier Surface: kalau di
                // luar, bayang panelnya ikut terpotong.
                .clip(shape)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            Text(
                text = stringResource(R.string.notifikasi_ringkas).uppercase(),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.08.em,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            if (activities.isEmpty()) {
                Text(
                    text = stringResource(R.string.notifikasi_kosong),
                    modifier = Modifier.padding(vertical = 8.dp),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = colors.onSurfaceVariant,
                )
            } else {
                activities.forEachIndexed { index, item ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.outline),
                        )
                    }
                    ActivityRow(item = item)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.notifikasi_lihat),
                    modifier = Modifier.weight(1f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityItem) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .background(if (item.read) colors.outline else colors.primary, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = item.message,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colors.onSurface,
        )
    }
}

@Preview
@Composable
private fun HeaderPreview() {
    Theme {
        Header(
            title = stringResource(R.string.nav_beranda),
            activities = listOf(
                ActivityItem(id = 1, message = "Contoh baris belum terbaca", read = false),
                ActivityItem(id = 2, message = "Contoh baris sudah terbaca", read = true),
            ),
        )
    }
}
