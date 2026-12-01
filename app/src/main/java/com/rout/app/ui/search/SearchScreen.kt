package com.rout.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.R
import kotlinx.coroutines.delay
import java.text.NumberFormat

/** Jeda setelah ketikan terakhir. Cukup untuk menampung orang yang mengetik
 *  cepat, cukup pendek untuk tidak terasa lambat. */
private const val SearchTypingDelay = 300L

private val ContentMaxWidth = 1152.dp
private val PanelMaxWidth = 544.dp

/** Jarak panel (dan informasi di atasnya) ke navbar bawah supaya tidak
 *  menempel. Jarak yang sama juga berlaku saat keyboard terbuka. */
private val PanelNavbarGap = 12.dp

/** Jarak sisi kiri/kanan panel pencarian, dibuat sama dengan jarak bawahnya. */
private val PanelSideGap = 12.dp
private val SideNarrow = 16.dp
private val SideWide = 24.dp
private val SideBreakpoint = 480.dp
private val TopNarrow = 24.dp
private val TopWide = 32.dp
private val BottomNarrow = 48.dp
private val BottomWide = 64.dp

// Petunjuk melayang: muncul, tahan, lalu hilang. Seluruhnya satu kali, jadi
// tidak ada timer yang perlu dibersihkan kalau layarnya ditinggalkan.
private const val HintDuration = 5_000
private const val HintFadeIn = 0.12f
private const val HintFadeOutStart = 0.76f
private val HintGap = 12.dp
private val HintEdge = 12.dp

/**
 * Layar Cari: judul, ringkasan jumlah, lalu hasilnya per kelompok.
 *
 * Kolom ketik tidak duduk di halaman ini, melainkan di panel yang dibuka dari
 * ikon Cari di navbar. Halaman tetap punya pekerjaannya sendiri: menampilkan
 * hasil setelah panel ditutup, karena panel selalu menutupi apa yang ada di
 * belakangnya.
 */
@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    panelOpen: Boolean,
    onPanelClose: () -> Unit,
    onResultClick: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Kueri yang sudah melewati jeda ketik. Selama jeda berjalan, hasil kueri
    // sebelumnya tetap tampil supaya layarnya tidak berkedip kosong.
    var settledQuery by rememberSaveable { mutableStateOf(query.trim()) }
    LaunchedEffect(query) {
        if (query.trim() == settledQuery) return@LaunchedEffect
        delay(SearchTypingDelay)
        settledQuery = query.trim()
    }

    val clean = query.trim()
    val tooShort = isTooShort(clean)
    val loading = clean != settledQuery
    val results = remember(settledQuery) { SampleCatalog.results(settledQuery) }
    val groups = remember(settledQuery) { SampleCatalog.groups(settledQuery) }

    val numbers = remember { NumberFormat.getIntegerInstance() }

    var openGroup by remember { mutableStateOf<ResultType?>(null) }

    val message: SearchPanelMessage = when {
        clean.isEmpty() -> SearchPanelMessage.None
        tooShort -> SearchPanelMessage.Short
        loading -> SearchPanelMessage.Searching
        results.isEmpty() -> SearchPanelMessage.Empty(settledQuery)
        else -> SearchPanelMessage.None
    }

    // Panel bukan lagi dialog, jadi tombol kembali tidak menutupnya sendiri.
    BackHandler(enabled = panelOpen) { onPanelClose() }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= WideLayoutBreakpoint
        val side = if (maxWidth <= SideBreakpoint) SideNarrow else SideWide
        val top = if (maxWidth <= SideBreakpoint) TopNarrow else TopWide
        val bottom = if (maxWidth <= SideBreakpoint) BottomNarrow else BottomWide

        // Keyboard menutupi navbar, sedangkan panel hanya boleh naik sampai
        // tepi atas keyboard. Yang dibutuhkan cuma tinggi keyboard dikurangi
        // tinggi area bawah (navbar), dan area bawah itu diukur, bukan
        // ditebak, supaya varian navbar sempit maupun mengambang sama benar.
        val density = LocalDensity.current
        val windowHeightPx = LocalWindowInfo.current.containerSize.height
        val imeBottomPx = with(density) { WindowInsets.ime.getBottom(this) }
        var areaBottomPx by remember { mutableStateOf(0f) }
        val navAreaPx = (windowHeightPx - areaBottomPx).coerceAtLeast(0f)
        val lift = with(density) { (imeBottomPx - navAreaPx).coerceAtLeast(0f).toDp() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { areaBottomPx = it.boundsInWindow().bottom },
        ) {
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
                        text = stringResource(R.string.nav_cari),
                        fontSize = 30.sp,
                        lineHeight = 37.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (results.isNotEmpty()) {
                        Spacer(Modifier.height(32.dp))
                        Text(
                            text = stringResource(
                                R.string.cari_jumlah,
                                numbers.format(results.size),
                                settledQuery,
                            ),
                            fontSize = 13.sp,
                            lineHeight = 20.8.sp,
                            letterSpacing = 0.08.em,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (loading) {
                            Text(
                                text = stringResource(R.string.cari_memperbarui),
                                modifier = Modifier.padding(top = 16.dp),
                                fontSize = 14.sp,
                                lineHeight = 22.4.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        groups.forEach { group ->
                            GroupHeading(group = group, numbers = numbers)
                            Column(Modifier.fillMaxWidth()) {
                                group.results.forEachIndexed { index, result ->
                                    if (index > 0) Spacer(Modifier.height(8.dp))
                                    SearchResultRow(
                                        result = result,
                                        query = settledQuery,
                                        wide = wide,
                                        onClick = { onResultClick(result) },
                                    )
                                }
                            }
                            if (group.total > group.results.size) {
                                MoreRow(
                                    group = group,
                                    numbers = numbers,
                                    onOpen = { openGroup = group.type },
                                )
                            }
                        }
                    }
                }
            }

            SearchHint(
                modifier = Modifier
                    .align(if (wide) Alignment.BottomCenter else Alignment.BottomStart)
                    .padding(bottom = HintGap)
                    .padding(
                        start = if (wide) 0.dp else HintEdge,
                        end = if (wide) 0.dp else HintEdge,
                    ),
            )
        }

        if (panelOpen) {
            SearchPanel(
                query = query,
                onQueryChange = onQueryChange,
                message = message,
                onDismiss = onPanelClose,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = PanelSideGap)
                    .padding(bottom = lift + PanelNavbarGap)
                    .widthIn(max = PanelMaxWidth),
            )
        }

        val groupType = openGroup
        if (groupType != null) {
            SearchGroupDialog(
                title = groupLabel(groupType),
                type = groupType,
                results = remember(groupType, settledQuery) {
                    SampleCatalog.results(settledQuery).filter { it.type == groupType }
                },
                query = settledQuery,
                onResultClick = {
                    openGroup = null
                    onResultClick(it)
                },
                onDismiss = { openGroup = null },
            )
        }
    }
}

/** Judul kelompok dan jumlahnya, di kedua ujung baris yang sama. */
@Composable
private fun GroupHeading(group: ResultGroup, numbers: NumberFormat) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = groupLabel(group.type).uppercase(),
            modifier = Modifier.alignByBaseline(),
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.08.em,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = numbers.format(group.total),
            modifier = Modifier.alignByBaseline(),
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Baris "Menampilkan X dari Y" dan pintasan ke daftar lengkap kelompok. */
@Composable
private fun MoreRow(group: ResultGroup, numbers: NumberFormat, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.cari_lebih,
                numbers.format(group.results.size),
                numbers.format(group.total),
            ),
            modifier = Modifier.weight(1f),
            fontSize = 12.sp,
            lineHeight = 19.2.sp,
            color = colors.onSurfaceVariant,
        )

        // Pil kecil, tetapi area sentuhnya 48 dp. Memperbesar pilnya akan
        // membuatnya terbaca seperti tombol utama, padahal ini pintasan.
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.cari_selengkapnya),
                modifier = Modifier
                    .border(1.dp, colors.outline, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                fontSize = 12.sp,
                lineHeight = 19.2.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun groupLabel(type: ResultType): String = stringResource(
    when (type) {
        ResultType.PAGE -> R.string.cari_jenis_halaman
        ResultType.MEMBER -> R.string.cari_jenis_anggota
        ResultType.EPISODE -> R.string.cari_jenis_episode
        ResultType.CLIP -> R.string.cari_jenis_klip
    },
)

/**
 * Petunjuk cara membuka pencarian, mengapung tepat di atas navbar.
 *
 * Hanya opasitas yang beranimasi, tanpa gerak, supaya tetap aman bagi orang
 * yang mematikan animasi di perangkatnya. Setelah selesai, petunjuknya dibuang
 * supaya tidak menutupi hasil selamanya.
 */
@Composable
private fun SearchHint(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val progress = remember { Animatable(0f) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = HintDuration, easing = LinearEasing),
        )
        alive = false
    }

    if (!alive) return

    val alpha = when {
        progress.value < HintFadeIn -> progress.value / HintFadeIn
        progress.value < HintFadeOutStart -> 1f
        else -> (1f - progress.value) / (1f - HintFadeOutStart)
    }.coerceIn(0f, 1f)

    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .alpha(alpha)
            .shadow(6.dp, shape)
            .background(colors.surfaceContainerHigh, shape)
            .border(1.dp, colors.outline, shape)
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.cari_petunjuk),
            fontSize = 13.sp,
            lineHeight = 20.8.sp,
            color = colors.onSurfaceVariant,
        )
        Canvas(
            modifier = Modifier
                .height(4.dp)
                .width(40.dp),
        ) {
            // Sebaris tipis 40x4 yang dicondongkan 30 derajat: yang miring
            // hanya sisi tegaknya, panjang dan tingginya tetap.
            val skew = size.height * 0.5774f
            val length = size.width - skew
            val path = Path().apply {
                moveTo(skew, 0f)
                lineTo(skew + length, 0f)
                lineTo(length, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, colors.primary)
        }
    }
}
