package com.rout.app.runningman.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.rout.app.runningman.R

// Kerangka isi halaman Running Man. Angkanya sengaja ditulis ulang di modul
// ini, bukan dipinjam dari layar lain: semua halaman di modul harus tampak
// identik, tetapi satu halaman tidak boleh ikut bergeser saat halaman lain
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
 * Kerangka satu halaman: kolom isi maksimum 1152 dp yang dipusatkan, jarak
 * tepi 16/24 dp, dan jarak atas-bawah 24/48 dp di layar sempit serta 32/64 dp
 * di layar lebar.
 *
 * [backToTop] memasang tombol kembali ke atas yang muncul setelah halaman
 * digulir lebih dari satu layar. Dipakai daftar panjang saja.
 *
 * [scrollState] bisa datang dari luar supaya posisi gulirnya bertahan lintas
 * rute; kalau tidak diberikan, halaman memakai keadaannya sendiri.
 *
 * [tetap] menampung isi yang tidak ikut bergulir, ditahan di atas [content].
 * Dipakai halaman menonton untuk pemutarnya: halaman pemutar sudah memasang
 * `touch-action: none` pada bar kemajuannya, tapi aturan itu hanya berlaku di
 * dalam halaman web dan tidak dihormati gulir Compose. Selama pemutarnya duduk
 * di dalam area bergulir, geseran bar yang agak miring ke atas atau bawah
 * direbut gulir halaman dan titiknya lepas dari jari. Halaman aslinya sendiri
 * tidak pernah menggulir (`html { overflow: hidden }`), jadi memang tidak ada
 * yang merebut geseran di sana. Tinggi bagian tetap dibatasi supaya isi yang
 * bergulir tetap mendapat ruang, bahkan di layar yang pendek.
 *
 * [bar] menahan isi tetap di bawah area gulir, tidak ikut bergulir. Dipakai
 * kotak cari Arsip Episode, meniru `RunningManLazyPage`. Tombol kembali ke atas
 * ikut naik supaya tidak menutupi bar. Seperti di `RunningManLazyPage`, [bar]
 * menerima jarak samping halaman supaya isinya segaris dengan isi yang digulir.
 */
@Composable
internal fun RunningManPage(
    modifier: Modifier = Modifier,
    backToTop: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    tetap: (@Composable ColumnScope.() -> Unit)? = null,
    bar: (@Composable (Dp) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val top = if (maxWidth <= SideBreakpoint) TopNarrow else TopWide
        val bottom = if (maxWidth <= SideBreakpoint) BottomNarrow else BottomWide

        val scope = rememberCoroutineScope()

        // Sisa tinggi selalu disisakan untuk isi yang bergulir; pemutar boleh
        // besar, tapi tidak sampai menutup daftar di bawahnya.
        val tinggiTetapMaks = maxHeight * 0.62f

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (tetap != null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth()
                        .padding(start = side, end = side, top = top)
                        .heightIn(max = tinggiTetapMaks),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = tetap,
                )
            }

            // Area gulir dan tombol kembali-ke-atas dibungkus satu Box supaya
            // tombolnya berdiri di atas [bar], bukan menumpukinya.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = ContentMaxWidth)
                            .fillMaxWidth()
                            .padding(
                                start = side,
                                end = side,
                                top = if (tetap == null) top else 0.dp,
                                bottom = bottom,
                            ),
                        content = content,
                    )
                }

                // Ambangnya satu layar: di halaman pendek tombolnya tidak akan
                // muncul, dan di halaman panjang angkanya ikut ukuran layar
                // pemakainya.
                if (backToTop && scrollState.viewportSize > 0 && scrollState.value > scrollState.viewportSize) {
                    BackToTopButton(
                        onClick = { scope.launch { scrollState.animateScrollTo(0) } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                    )
                }
            }

            if (bar != null) {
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
}

/**
 * Kerangka halaman yang isinya daftar panjang.
 *
 * Sama seperti [RunningManPage], tetapi isinya [LazyColumn] supaya baris yang
 * jauh di bawah tidak ikut disusun seluruhnya. Dipisah dari [RunningManPage]
 * karena `verticalScroll` dan `LazyColumn` tidak boleh bersarang: dua penggulung
 * vertikal di satu kolom membuat tinggi isinya tak terbatas, dan Compose
 * menolaknya saat halamannya dibuka.
 *
 * Angka tepinya sengaja sama dengan [RunningManPage] supaya kedua bentuk halaman
 * tetap segaris.
 */
@Composable
internal fun RunningManListPage(
    state: LazyListState,
    modifier: Modifier = Modifier,
    backToTop: Boolean = false,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val top = if (maxWidth <= SideBreakpoint) TopNarrow else TopWide
        val bottom = if (maxWidth <= SideBreakpoint) BottomNarrow else BottomWide

        val scope = rememberCoroutineScope()

        LazyColumn(
            state = state,
            contentPadding = PaddingValues(top = top, bottom = bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = verticalArrangement,
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxSize()
                .padding(horizontal = side),
            content = content,
        )

        // Ambangnya baris pertama: begitu daftarnya sudah bergerak, tombolnya
        // berguna; di halaman yang muat satu layar penuh tombolnya tidak muncul.
        if (backToTop && state.firstVisibleItemIndex > 0) {
            BackToTopButton(
                onClick = { scope.launch { state.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}

/**
 * Baris tautan ke halaman induk, berdiri di atas judul.
 *
 * Tingginya dipaku 48 dp walau teksnya hanya 13 sp: tautan teks tetap sasaran
 * jari, dan tinggi yang dikecilkan akan membuatnya sulit ditekan.
 */
@Composable
internal fun BackRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_left),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Judul halaman: 30 sp bold, tinggi baris 37,5 sp, letter-spacing −0,02 em. */
@Composable
internal fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 30.sp,
        lineHeight = 37.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.02).em,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * Baris kalimat di bawah judul. [iconRes] mengisi ikon kecil di depannya,
 * seperti ikon jaringan penyiar di beranda.
 */
@Composable
internal fun PageSub(text: String, modifier: Modifier = Modifier, iconRes: Int? = null) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Judul bagian: 13 sp kapital, letter-spacing 0,08 em, jarak atas 48 dp. */
@Composable
internal fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(top = 48.dp, bottom = 16.dp),
        fontSize = 13.sp,
        lineHeight = 20.8.sp,
        letterSpacing = 0.08.em,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Tombol bundar kembali ke atas, mengambang di pojok kanan bawah halaman.
 *  Dipakai kedua bentuk kerangka: `RunningManPage`, `RunningManListPage`, dan
 *  `RunningManLazyPage`. */
@Composable
internal fun BackToTopButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.primary)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_up),
            contentDescription = stringResource(R.string.rm_ke_atas),
            tint = colors.onPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}
