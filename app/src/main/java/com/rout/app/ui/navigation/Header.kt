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
import androidx.compose.ui.text.style.TextAlign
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
import com.rout.app.aktivitas.JenisAktivitas
import com.rout.app.ui.aktivitas.IconJenis
import com.rout.app.ui.aktivitas.waktuRelatif
import com.rout.app.ui.theme.Theme

/** Satu peristiwa yang tampil di panel lonceng. */
data class ActivityItem(
    val id: Long,
    val message: String,
    val read: Boolean,
    val jenis: JenisAktivitas,
    val pada: Long,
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
private val BellNumberGap = 4.dp           // jarak angka ke ikon lonceng
private val BellDotSize = 8.dp             // titik penanda belum dibaca
private val BellDotInset = 4.dp            // jarak titik ke tepi kanan kotak
private val PanelWidth = 320.dp            // lebar panel
private val PanelMaxHeight = 384.dp        // tinggi maksimum panel
private val PanelGap = 8.dp                // jarak panel ke bawah garis header
private val PanelEdgeMin = 16.dp           // jarak minimum panel ke tepi layar
private val PanelViewportReserve = 128.dp  // ruang yang disisakan di bawah panel

/** Berapa entri yang tampil di panel. Sisanya lewat halaman riwayat. */
private const val PanelMaxItems = 5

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
    onMarkAllRead: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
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
                        unread = unread,
                        onMarkAllRead = onMarkAllRead,
                        onOpenHistory = {
                            panelOpen = false
                            onOpenHistory()
                        },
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
 *
 * Jumlah yang belum dibaca tampil sebagai angka rapat di kiri ikon, dan titik
 * cyan di pojok kanan atas ikon menandai ada yang belum dibaca. Ikon, ukuran
 * kotak, dan letaknya tidak berubah.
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

    // Jumlah yang belum dibaca diucapkan lewat label ikon, jadi angka di
    // sebelahnya cukup jadi penanda visual dan tidak perlu dibacakan lagi.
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
        // Angka dan ikon jadi satu baris rata kanan, supaya angkanya menempel
        // pada ikonnya alih-alih mengambang di ujung kiri kotak. Angkanya
        // disembunyikan dari TalkBack sebab jumlahnya sudah diucapkan lewat
        // label ikon.
        Row(
            modifier = Modifier.padding(end = BellEndPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (unread > 0) {
                Text(
                    text = jumlahLonceng(unread),
                    modifier = Modifier
                        .padding(end = BellNumberGap)
                        .clearAndSetSemantics {},
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = label,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        // Titik cyan di pojok kanan atas ikon menandai ada yang belum dibaca,
        // sama seperti versi web. Bentuknya bulat murni, jadi lebarnya tidak
        // ikut berubah saat angka di sebelahnya bertambah digit.
        if (unread > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -BellDotInset, y = 2.dp)
                    .size(BellDotSize)
                    .background(colors.primary, CircleShape)
                    .clearAndSetSemantics {},
            )
        }
    }
}

/** Angka di kiri lonceng; lebih dari 99 diringkas jadi 99+ karena ruangnya
 *  sempit. */
private fun jumlahLonceng(unread: Int): String =
    if (unread > 99) "99+" else unread.toString()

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
    unread: Int,
    onMarkAllRead: () -> Unit,
    onOpenHistory: () -> Unit,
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
                .verticalScroll(rememberScrollState()),
        ) {
            // Kepala: judul, jumlah belum dibaca, dan aksi menandai terbaca.
            // Aksi itu duduk di sini supaya angka lonceng bisa dimatikan tanpa
            // perlu membuka halaman riwayat.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.notifikasi_judul),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    if (unread > 0) {
                        Text(
                            text = stringResource(R.string.notifikasi_belum, unread),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                if (unread > 0) {
                    AksiTeks(
                        label = stringResource(R.string.notifikasi_tandai),
                        onClick = onMarkAllRead,
                    )
                }
            }

            GarisPanel()

            if (activities.isEmpty()) {
                KolomKosong()
            } else {
                activities.take(PanelMaxItems).forEachIndexed { index, item ->
                    if (index > 0) GarisPanel()
                    ActivityRow(item = item)
                }
            }

            GarisPanel()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onOpenHistory)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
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

/** Garis pemisah di dalam panel, ditarik sampai tepi supaya kepalanya tidak
 *  terlihat mengambang. */
@Composable
private fun GarisPanel() {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.outline),
    )
}

/** Keadaan kosong panel: ikon redup lalu kalimat yang menyebut sebabnya. */
@Composable
private fun KolomKosong() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.notifikasi_kosong),
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Aksi teks di kepala panel. Kotak visualnya kecil, tetapi area sentuhnya
 *  48 dp, sama seperti kontrol lain. */
@Composable
private fun AksiTeks(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.primary,
        )
    }
}

@Composable
private fun ActivityRow(item: ActivityItem) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Batang aksen kiri menandai yang belum dibaca; bentuknya yang membedakan,
        // bukan warnanya saja.
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (item.read) Color.Transparent else colors.primary),
        )
        Spacer(Modifier.width(10.dp))
        IconJenis(
            jenis = item.jenis,
            tint = if (item.read) colors.onSurfaceVariant else colors.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.message,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (item.read) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = waktuRelatif(item.pada),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun HeaderPreview() {
    Theme {
        Header(
            title = stringResource(R.string.nav_beranda),
            activities = listOf(
                ActivityItem(
                    id = 1L,
                    message = "Contoh baris belum terbaca",
                    read = false,
                    jenis = JenisAktivitas.TAYANG,
                    pada = System.currentTimeMillis(),
                ),
                ActivityItem(
                    id = 2L,
                    message = "Contoh baris sudah terbaca",
                    read = true,
                    jenis = JenisAktivitas.VIU,
                    pada = System.currentTimeMillis(),
                ),
            ),
        )
    }
}
