package com.rout.app.runningman.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Angka jarak sengaja disalin dari RunningManFrame supaya semua halaman modul
// tampak identik, tetapi satu halaman tidak ikut bergeser saat halaman lain
// diubah.
private val ContentMaxWidth = 1152.dp
private val SideNarrow = 16.dp
private val SideWide = 24.dp
private val SideBreakpoint = 480.dp
private val TopNarrow = 24.dp
private val TopWide = 32.dp
private val BottomNarrow = 48.dp
private val BottomWide = 64.dp

/**
 * Kerangka halaman dengan daftar malas dan satu bar tetap di kaki halaman.
 *
 * Dipakai halaman yang butuh judul kelompok menempel di atas saat digulir dan
 * kotak kendali yang selalu terlihat di bawah. Jarak tepinya sama dengan
 * [RunningManPage], jadi halaman mana pun tetap sejajar.
 *
 * [bar] dinaikkan melewati keyboard dengan cara yang sama seperti panel
 * pencarian di app: yang dipakai bukan tinggi keyboard mentah, melainkan
 * tinggi keyboard dikurangi tinggi area bawah halaman, supaya bar itu tidak
 * terangkat terlalu tinggi di layar yang punya navbar.
 *
 * [bar] menerima jarak samping halaman ([side]) supaya isinya, biasanya kotak
 * cari, segaris dengan baris daftar di atasnya di lebar layar mana pun.
 *
 * [backToTop] memasang tombol kembali ke atas yang muncul begitu daftarnya
 * bergerak, sama ambangnya dengan `RunningManListPage`. Dipakai daftar yang
 * panjangnya jauh melebihi satu layar, seperti Arsip SBS.
 */
@Composable
internal fun RunningManLazyPage(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    backToTop: Boolean = false,
    bar: @Composable (Dp) -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val tinggiJendelaPx = LocalWindowInfo.current.containerSize.height
    val imeBawahPx = with(density) { WindowInsets.ime.getBottom(this) }
    var bawahHalamanPx by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()

    val angkat = with(density) {
        val areaBawahPx = (tinggiJendelaPx - bawahHalamanPx).coerceAtLeast(0f)
        (imeBawahPx - areaBawahPx).coerceAtLeast(0f).toDp()
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { bawahHalamanPx = it.boundsInWindow().bottom },
    ) {
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val top = if (maxWidth <= SideBreakpoint) TopNarrow else TopWide
        val bottom = if (maxWidth <= SideBreakpoint) BottomNarrow else BottomWide

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = angkat),
        ) {
            // Daftar dan tombol kembali-ke-atas dibungkus satu Box supaya
            // tombolnya berdiri di atas daftar, tidak menutupi [bar] di bawahnya.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
            ) {
                LazyColumn(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = side,
                        end = side,
                        top = top,
                        bottom = bottom,
                    ),
                    content = content,
                )

                // Ambangnya baris pertama, sama seperti `RunningManListPage`:
                // begitu daftarnya bergerak, tombolnya berguna; di halaman yang
                // muat satu layar penuh tombolnya tidak muncul.
                if (backToTop && state.firstVisibleItemIndex > 0) {
                    BackToTopButton(
                        onClick = { scope.launch { state.animateScrollToItem(0) } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
            ) {
                bar(side)
            }
        }
    }
}
