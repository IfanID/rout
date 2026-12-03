package com.rout.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.R
import com.rout.app.ui.theme.Theme

/** Label lima slot navbar, dipakai juga sebagai judul layar di header. */
val navLabels: List<Int> = listOf(
    R.string.nav_beranda,
    R.string.nav_cari,
    R.string.nav_running_man,
    R.string.nav_pengaturan,
    R.string.nav_profil,
)

/** Slot Beranda. */
const val HomeSlot = 0

/** Slot Cari. Dipakai Shell untuk membedakan menekan slotnya dari berpindah. */
const val SearchSlot = 1

/** Slot Running Man. Isinya satu modul sendiri. */
const val RunningManSlot = 2

/** Slot Pengaturan. */
const val SettingsSlot = 3

// Ukuran navbar.
private val NavBarHeight = 72.dp        // tinggi total, termasuk garis atas
private val NavTopLine = 1.dp           // tebal garis atas
private val ItemWidth = 24.dp           // lebar kotak ikon
private val TouchWidth = 48.dp          // kotak sentuh, standar Android
private val DropletWidth = 94.dp        // lebar tetesan
private val DropletHeight = 56.dp       // tinggi tetesan
private val NavCorner = 12.dp           // radius sudut varian mengambang

// Di lebar 768 dp ke atas navbar mengambang: lebar tetap, 24 dp dari dasar.
private val WideBreakpoint = 768.dp
private val WideNavWidth = 440.dp
private val WideNavBottom = 24.dp

/** Pemuduran tetesan: cubic-bezier(0.34, 1.4, 0.64, 1), sedikit melewati
 *  titik akhir sebelum mengendap. */
private val DropletEasing = CubicBezierEasing(0.34f, 1.4f, 0.64f, 1f)

/** Label aktif duduk 1 dp di atas ikon; label diam 12 dp lebih tinggi. */
private val ActiveLabelShift = (-5).dp
private val IdleLabelShift = (-17).dp

/**
 * Navbar bawah: lima slot, dengan penanda tetesan yang bergeser ke slot aktif.
 * Slot ketiga memakai mark huruf "R", bukan ikon.
 *
 * Tingginya 72 dp TERMASUK garis atas 1 dp. Kalau garisnya ditaruh di luar,
 * totalnya jadi 73 dp dan seluruh isi navbar turun 1 dp.
 *
 * Sudut atas varian menempel sengaja dibiarkan rata, bukan melengkung 12 dp.
 * Lengkungan itu hanya terlihat di sudut kiri karena tetesan cyan ada di
 * situ, sedangkan sudut kanan nyaris tak terlihat (beda latar navbar dan
 * halaman cuma 1,26:1), jadi navbar tampak miring sebelah.
 *
 * Di lebar 768 dp ke atas navbar berhenti menempel tepi layar dan menjadi
 * kotak mengambang selebar 440 dp, 24 dp di atas dasar, dengan sudut 12 dp
 * di keempat sisi.
 */
@Composable
fun BottomNav(
    active: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth >= WideBreakpoint) {
            // Mengambang. Latar di sekelilingnya dibiarkan transparan supaya
            // isi layar terlihat, karena kotaknya hanya selebar 440 dp.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WideNavBottom + NavBarHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Surface(
                        modifier = Modifier
                            .width(WideNavWidth)
                            .height(NavBarHeight),
                        color = colors.surfaceContainerHigh,
                        shape = RoundedCornerShape(NavCorner),
                        border = BorderStroke(NavTopLine, colors.outline),
                    ) {
                        NavList(active = active, onSelect = onSelect, height = NavBarHeight)
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceContainerHigh,
            ) {
                Column(Modifier.navigationBarsPadding()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(NavTopLine)
                            .background(colors.outline),
                    )
                    NavList(
                        active = active,
                        onSelect = onSelect,
                        height = NavBarHeight - NavTopLine,
                    )
                }
            }
        }
    }
}

/**
 * Deretan lima slot plus tetesannya. [height] adalah tinggi area di bawah
 * garis atas, jadi rumus pusat ikonnya tetap memakai tinggi yang sama
 * setelah garisnya dikurangi.
 */
@Composable
private fun NavList(
    active: Int,
    onSelect: (Int) -> Unit,
    height: Dp,
) {
    val colors = MaterialTheme.colorScheme

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        // Tiga angka ini yang menyelaraskan tetesan dengan ikon. Ketiganya
        // dihitung sekali per ukuran dari lebar navbar.
        val width = maxWidth
        val space = (width - ItemWidth * 5) / 6
        val step = space + ItemWidth
        val firstCenter = space + ItemWidth / 2
        val start = firstCenter - DropletWidth / 2

        val left by animateDpAsState(
            targetValue = start + step * active,
            animationSpec = tween(durationMillis = 300, easing = DropletEasing),
            label = "left",
        )

        // Tetesan digambar lebih dulu supaya ikon menumpuk di atasnya.
        Canvas(
            modifier = Modifier
                .offset(x = left)
                .size(DropletWidth, DropletHeight),
        ) {
            scale(1.1f, 1.1f, pivot = Offset(size.width / 2f, 0f)) {
                drawDroplet(colors.primary)
            }
        }

        val icons = listOf(
            Icons.Outlined.Home,
            Icons.Outlined.Search,
            null,
            Icons.Outlined.Settings,
            Icons.Outlined.Person,
        )
        icons.forEachIndexed { i, icon ->
            NavItem(
                icon = icon,
                label = stringResource(navLabels[i]),
                active = i == active,
                onClick = { onSelect(i) },
                // Kotak sentuh 48 dp, tetapi pusatnya tetap di posisi 24 dp
                // yang dihitung rumus di atas.
                modifier = Modifier.offset(
                    x = firstCenter + step * i - TouchWidth / 2,
                    y = (height - TouchWidth) / 2,
                ),
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector?,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    // Ikon nonaktif memakai teks sekunder. Saat difokus keyboard ia
    // diterangkan ke teks utama sebagai penanda fokus, tanpa mengubah
    // bentuk tetesan saat fokus berpindah.
    val restingColor = if (focused) colors.onSurface else colors.onSurfaceVariant
    val contentColor by animateColorAsState(
        // Ikon duduk di atas tetesan cyan, jadi warnanya harus gelap saat aktif.
        targetValue = if (active) colors.onPrimary else restingColor,
        animationSpec = tween(durationMillis = 150),
        label = "contentColor",
    )
    val labelShift by animateDpAsState(
        targetValue = if (active) ActiveLabelShift else IdleLabelShift,
        animationSpec = tween(durationMillis = 400, easing = DropletEasing),
        label = "labelShift",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "labelAlpha",
    )

    Box(
        modifier = modifier
            .size(TouchWidth)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Label dibiarkan melebihi kotak 48 dp lalu dipusatkan,
                // supaya tidak pernah terpotong. Tanpa ini "Running Man"
                // (label terpanjang) terpotong jadi "Running" saja.
                .wrapContentSize(unbounded = true, align = Alignment.TopCenter)
                .offset(y = labelShift)
                .alpha(labelAlpha)
                // Label hanya pengulangan visual dari ikonnya, yang sudah
                // membawa nama slot lewat contentDescription.
                .clearAndSetSemantics {},
            color = colors.onPrimary,
            fontSize = 10.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(ItemWidth),
            )
        } else {
            Text(
                text = "R",
                color = contentColor,
                fontSize = 24.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clearAndSetSemantics { contentDescription = label },
            )
        }
    }
}

/**
 * Bentuk tetesan: digambar pada ruang 94×56, badan bulat di bawah dan dua
 * sayap yang melebar tepat di tepi atas navbar.
 */
private fun DrawScope.drawDroplet(color: Color) {
    val k = size.width / 94f

    val leftWing = Path().apply {
        moveTo(24f * k, 36f * k)
        cubicTo(24f * k, 36f * k, 28f * k, 0f, 48f * k, 0f)
        lineTo(0f, 0f)
        cubicTo(18f * k, 0f, 24f * k, 36f * k, 24f * k, 36f * k)
        close()
    }
    val rightWing = Path().apply {
        moveTo(70f * k, 36f * k)
        cubicTo(70f * k, 36f * k, 66f * k, 0f, 46f * k, 0f)
        lineTo(94f * k, 0f)
        cubicTo(76f * k, 0f, 70f * k, 36f * k, 70f * k, 36f * k)
        close()
    }

    drawPath(leftWing, color)
    drawPath(rightWing, color)
    drawOval(
        color = color,
        topLeft = Offset(23f * k, 0f),
        size = Size(48f * k, 56f * k),
    )
}

@Preview
@Composable
private fun BottomNavPreview() {
    Theme { BottomNav(active = 2, onSelect = {}) }
}
