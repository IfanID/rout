package com.rout.app.player

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.rout.app.data.runningman.GayaHurufSubtitle
import com.rout.app.data.runningman.GayaSubtitle
import com.rout.app.data.runningman.HurufSubtitle
import com.rout.app.data.runningman.LatarSubtitle
import com.rout.app.data.runningman.PosisiSubtitle
import com.rout.app.data.runningman.TEBAL_TEPI_MAX
import com.rout.app.data.runningman.TEBAL_TEPI_MIN
import com.rout.app.data.runningman.TepiSubtitle
import com.rout.app.data.runningman.UkuranSubtitle
import com.rout.app.data.runningman.WarnaSubtitle
import com.rout.app.data.runningman.WarnaTepiSubtitle
import kotlin.math.abs
import kotlin.math.roundToInt

/** Warna isi tombol dan teks di dalam HUD. Netral putih, bukan warna tema. */
private val IsiHud = Color.White

/**
 * Warna penanda penyangga memori di bar kemajuan: bagian yang sudah terunduh
 * tetapi belum diputar. Coral dari palet DESIGN.md, sama seperti warna error
 * pada UI lain, dan satu-satunya warna hangat di palet.
 */
private val PenyanggaCari = Color(0xFFFF7A6E)

/**
 * Warna penanda simpanan disk: bagian yang datanya sudah ada di perangkat, jadi
 * melompat ke sana tidak menyentuh jaringan. Kuning dari palet DESIGN.md,
 * berbeda dari coral yang menandai penyangga memori, dan selalu digambar di
 * luarnya karena isi memori berasal dari bagian yang sudah tersimpan.
 */
private val SimpananCari = Color(0xFFFFD166)

/**
 * Dasar jalur bar kemajuan. Pekat, bukan hitam transparan seperti sebelumnya,
 * supaya isian jalur, penanda penyangga, dan penanda posisi diukur terhadap
 * latar yang tetap, bukan terhadap video yang bisa terang. Warnanya laut dalam
 * dari palet, sewarna dengan latar aplikasi.
 */
private val DasarCari = Color(0xFF0A1220)

/** Jarak panel kecil ke tepi bawah. */
private val JarakPanelBawah = 24.dp

private val BentukPanel = RoundedCornerShape(18.dp)

private val AsalKiriBawah = TransformOrigin(0f, 1f)
private val AsalKananBawah = TransformOrigin(1f, 1f)

/**
 * Latar pratinjau subtitle, gradasi abu terang yang meniru permukaan video.
 * Sengaja lebih terang daripada pilihan latar subtitle yang semuanya gelap,
 * supaya kotak latarnya terlihat jelas dan tidak menyatu dengan latar pratinjau.
 */
private val LatarContohVideo = Brush.verticalGradient(
    listOf(Color(0xFF98A4B3), Color(0xFF4E565F)),
)

/**
 * Lapisan kendali pemutar, disusun seperti HUD VLC: tombol putar di bar bawah,
 * diapit mundur dan maju 10 detik, bar kemajuan di atasnya, track di kiri, dan
 * mode layar di kanan.
 *
 * Gelap hanya di area kendali supaya teks tetap terbaca di atas video terang,
 * sementara bagian tengah video dibiarkan bersih. Satu aksen tema dipakai untuk
 * posisi putar dan tombol utama.
 */
@Composable
fun KendaliPemutar(
    keadaan: KeadaanPemutar,
    terlihat: Boolean,
    orientasi: OrientasiPemutar,
    ringkas: Boolean,
    penuh: Boolean,
    onKembali: () -> Unit,
    onPutarJeda: () -> Unit,
    onCariSejauh: (Long) -> Unit,
    onCariKe: (Long) -> Unit,
    onBukaSubtitle: () -> Unit,
    onSiklusOrientasi: () -> Unit,
    onBukaLain: () -> Unit,
    onLayarPenuh: () -> Unit,
    onKunci: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Gelap tetap dipakai walau aplikasi bertema terang, karena kendali ini
    // berada di atas video yang terus berubah warna.
    val skrim = Color.Black
    val geserPx = with(LocalDensity.current) { 8.dp.roundToPx() }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = terlihat && !ringkas,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to skrim.copy(alpha = 0.72f),
                            1f to Color.Transparent,
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = terlihat,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (ringkas) 150.dp else 220.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.35f to skrim.copy(alpha = 0.55f),
                            1f to skrim.copy(alpha = 0.90f),
                        )
                    )
            )
        }

        AnimatedVisibility(
            visible = terlihat && !ringkas,
            enter = fadeIn(tween(150)) + slideInVertically(
                animationSpec = tween(150),
                initialOffsetY = { -geserPx },
            ),
            exit = fadeOut(tween(220)) + slideOutVertically(
                animationSpec = tween(220),
                targetOffsetY = { -geserPx },
            ),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            BarisAtas(judul = keadaan.judul, penuh = penuh, onKembali = onKembali)
        }

        AnimatedVisibility(
            visible = terlihat,
            enter = fadeIn(tween(150)) + slideInVertically(
                animationSpec = tween(150),
                initialOffsetY = { geserPx },
            ),
            exit = fadeOut(tween(220)) + slideOutVertically(
                animationSpec = tween(220),
                targetOffsetY = { geserPx },
            ),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BarisBawah(
                keadaan = keadaan,
                orientasi = orientasi,
                ringkas = ringkas,
                penuh = penuh,
                onPutarJeda = onPutarJeda,
                onCariSejauh = onCariSejauh,
                onCariKe = onCariKe,
                onBukaSubtitle = onBukaSubtitle,
                onSiklusOrientasi = onSiklusOrientasi,
                onBukaLain = onBukaLain,
                onLayarPenuh = onLayarPenuh,
                onKunci = onKunci,
            )
        }
    }
}

@Composable
private fun BarisAtas(
    judul: String,
    penuh: Boolean,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .then(
                if (penuh) {
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                } else {
                    Modifier
                }
            )
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TombolBulat(
            onClick = onKembali,
            ikonRes = R.drawable.ic_arrow_back,
            keterangan = stringResource(R.string.rm_pemutar_kembali),
        )

        Text(
            modifier = Modifier.weight(1f),
            text = judul,
            style = MaterialTheme.typography.titleSmall.copy(
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.35f),
                    offset = Offset(0f, 1f),
                    blurRadius = 2f,
                )
            ),
            fontWeight = FontWeight.SemiBold,
            color = IsiHud,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BarisBawah(
    keadaan: KeadaanPemutar,
    orientasi: OrientasiPemutar,
    ringkas: Boolean,
    penuh: Boolean,
    onPutarJeda: () -> Unit,
    onCariSejauh: (Long) -> Unit,
    onCariKe: (Long) -> Unit,
    onBukaSubtitle: () -> Unit,
    onSiklusOrientasi: () -> Unit,
    onBukaLain: () -> Unit,
    onLayarPenuh: () -> Unit,
    onKunci: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val durasi = keadaan.durasi
    // Di kotak halaman menonton ruangnya sempit, jadi tombolnya dirapatkan ke
    // ukuran tap target minimum. Di layar penuh ruangnya lapang, ukurannya
    // dibiarkan longgar seperti pemutar acuan.
    val ukuranBulat = if (ringkas) 44.dp else 48.dp
    val ukuranLompat = if (ringkas) 44.dp else 56.dp
    var menggeser by remember { mutableStateOf(false) }
    var nilaiGeser by remember { mutableFloatStateOf(0f) }

    val posisi = if (menggeser) nilaiGeser else keadaan.posisi.toFloat()
    val kemajuan = if (durasi > 0) (posisi / durasi).coerceIn(0f, 1f) else 0f

    // Bagian yang sudah terunduh ke penyangga memori. Nol selama durasinya belum
    // diketahui, dan saat itu penandanya tidak digambar.
    val penyanggaCari = bagianPenyangga(keadaan.penyangga, durasi)

    // Bagian yang datanya sudah ada di simpanan disk; bisa berlubang, karena
    // tontonan yang dilompati meninggalkan celah.
    val simpananCari = bagianRentang(keadaan.penyanggaDisk, durasi)

    val halus by animateFloatAsState(
        targetValue = kemajuan,
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "kemajuanCari",
    )
    val tampilKemajuan = if (menggeser) kemajuan else halus

    Column(
        modifier = modifier
            .then(
                if (penuh) {
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                        )
                    )
                } else {
                    Modifier
                }
            )
            .fillMaxWidth()
            .padding(horizontal = if (ringkas) 10.dp else 20.dp)
            .padding(bottom = if (ringkas) 4.dp else 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LabelWaktu(
                teks = keWaktu(posisi.toLong()),
                tegang = menggeser,
                modifier = Modifier.alpha(if (menggeser) 0f else 1f),
            )
            LabelWaktu(
                teks = keWaktu(durasi),
                tegang = false,
                rataKanan = true,
                modifier = Modifier.alpha(if (menggeser) 0f else 1f),
            )
        }

        Spacer(Modifier.height(if (ringkas) 2.dp else 6.dp))

        BilahCari(
            kemajuan = tampilKemajuan,
            penyangga = penyanggaCari,
            simpanan = simpananCari,
            teksWaktu = keWaktu(posisi.toLong()),
            menggeser = menggeser,
            aktif = durasi > 0,
            onGeser = {
                menggeser = true
                nilaiGeser = it * durasi
            },
            onGeserSelesai = {
                onCariKe(nilaiGeser.toLong())
                menggeser = false
            },
        )

        Spacer(Modifier.height(if (ringkas) 2.dp else 10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (ringkas) 56.dp else 64.dp),
        ) {
            // Kiri: panel subtitle, lalu kunci kendali yang hanya berguna saat
            // kendali bisa disembunyikan di layar penuh.
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TombolBulat(
                    onClick = onBukaSubtitle,
                    ikonRes = R.drawable.ic_player_subtitles,
                    keterangan = stringResource(R.string.rm_pemutar_subtitle),
                    ukuran = ukuranBulat,
                )
                if (penuh) {
                    TombolBulat(
                        onClick = onKunci,
                        ikonRes = R.drawable.ic_player_lock_portrait,
                        keterangan = stringResource(R.string.rm_pemutar_kunci),
                        ukuran = ukuranBulat,
                    )
                }
            }

            // Tengah: mundur, putar, dan maju 10 detik, selalu ada di kedua mode.
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onCariSejauh(-10_000) },
                    modifier = Modifier.size(ukuranLompat),
                ) {
                    Icon(
                        modifier = Modifier.size(28.dp),
                        painter = painterResource(R.drawable.ic_player_rewind_10),
                        contentDescription = stringResource(R.string.rm_pemutar_mundur_10),
                        tint = IsiHud,
                    )
                }

                TombolPutar(
                    diputar = keadaan.diputar,
                    onClick = onPutarJeda,
                    ukuran = if (ringkas) 48.dp else 64.dp,
                )

                IconButton(
                    onClick = { onCariSejauh(10_000) },
                    modifier = Modifier.size(ukuranLompat),
                ) {
                    Icon(
                        modifier = Modifier.size(28.dp),
                        painter = painterResource(R.drawable.ic_player_forward_10),
                        contentDescription = stringResource(R.string.rm_pemutar_maju_10),
                        tint = IsiHud,
                    )
                }
            }

            // Kanan: orientasi muncul saat layar penuh menyediakan ruang lebih.
            // Layar penuh punya tombol sendiri karena itu pintu yang paling
            // sering dicari; titik-tiga di ujung membuka menu opsi lain, yaitu
            // mutu gambar, skala gambar, dan kecepatan.
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!ringkas) {
                    TombolBulat(
                        onClick = onSiklusOrientasi,
                        ikonRes = orientasi.ikon(),
                        keterangan = stringResource(orientasi.label()),
                        ukuran = ukuranBulat,
                    )
                }
                TombolBulat(
                    onClick = onLayarPenuh,
                    ikonRes = if (penuh) {
                        R.drawable.ic_player_fullscreen_exit
                    } else {
                        R.drawable.ic_player_fullscreen
                    },
                    keterangan = stringResource(
                        if (penuh) R.string.rm_pemutar_keluar_penuh
                        else R.string.rm_pemutar_layar_penuh
                    ),
                    ukuran = ukuranBulat,
                )
                TombolBulat(
                    onClick = onBukaLain,
                    ikonRes = R.drawable.ic_player_more,
                    keterangan = stringResource(R.string.rm_pemutar_lain),
                    ukuran = ukuranBulat,
                )
            }
        }
    }
}

@Composable
private fun TombolBulat(
    onClick: () -> Unit,
    ikonRes: Int,
    keterangan: String,
    modifier: Modifier = Modifier,
    ukuran: Dp = 48.dp,
    ukuranIkon: Dp = 24.dp,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(ukuran),
    ) {
        Icon(
            painter = painterResource(ikonRes),
            contentDescription = keterangan,
            modifier = Modifier.size(ukuranIkon),
            tint = IsiHud,
        )
    }
}

/**
 * Tombol putar adalah fokus utama HUD. Ukuran dan aksennya berbeda dari tombol
 * lain supaya jelas ini kendali yang paling sering dipakai.
 */
@Composable
private fun TombolPutar(
    diputar: Boolean,
    onClick: () -> Unit,
    ukuran: Dp = 64.dp,
) {
    val aksen = MaterialTheme.colorScheme.primary
    val diAtasAksen = MaterialTheme.colorScheme.onPrimary
    val interaksi = remember { MutableInteractionSource() }
    val ditekan by interaksi.collectIsPressedAsState()
    val skala by animateFloatAsState(
        targetValue = if (ditekan) 0.94f else 1f,
        animationSpec = tween(90),
        label = "skalaTombolPutar",
    )

    Box(
        modifier = Modifier
            .size(ukuran)
            .graphicsLayer {
                scaleX = skala
                scaleY = skala
            }
            .clip(CircleShape)
            .background(aksen)
            .clickable(
                interactionSource = interaksi,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = diputar,
            transitionSpec = {
                (fadeIn(tween(120)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = tween(120),
                )) togetherWith fadeOut(tween(90))
            },
            label = "ikonPutarJeda",
        ) { jalan ->
            Icon(
                modifier = Modifier.size(ukuran / 2),
                painter = painterResource(
                    if (jalan) R.drawable.ic_pause_player else R.drawable.ic_play_player
                ),
                contentDescription = stringResource(
                    if (jalan) R.string.rm_pemutar_jeda else R.string.rm_pemutar_putar
                ),
                tint = diAtasAksen,
            )
        }
    }
}

@Composable
private fun LabelWaktu(
    teks: String,
    tegang: Boolean,
    modifier: Modifier = Modifier,
    rataKanan: Boolean = false,
) {
    Text(
        modifier = modifier.widthIn(min = 48.dp),
        text = teks,
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        fontWeight = if (tegang) FontWeight.Bold else FontWeight.Medium,
        textAlign = if (rataKanan) TextAlign.End else TextAlign.Start,
        color = IsiHud.copy(alpha = if (tegang) 1f else 0.72f),
    )
}

/**
 * Bar kemajuan yang bisa digeser di mana saja pada barisnya, bukan hanya pada
 * thumb. Area sentuh tetap 44dp, dan thumb diberi garis tepi gelap supaya tidak
 * hilang di atas video terang.
 */
@Composable
private fun BilahCari(
    kemajuan: Float,
    penyangga: Float,
    simpanan: List<ClosedFloatingPointRange<Float>>,
    teksWaktu: String,
    menggeser: Boolean,
    aktif: Boolean,
    onGeser: (Float) -> Unit,
    onGeserSelesai: () -> Unit,
) {
    val aksen = MaterialTheme.colorScheme.primary
    val tinggiTrack by animateDpAsState(
        targetValue = if (menggeser) 4.5.dp else 3.dp,
        animationSpec = tween(120),
        label = "tinggiTrackCari",
    )
    val jariThumb by animateDpAsState(
        targetValue = if (menggeser) 8.dp else 5.dp,
        animationSpec = tween(120),
        label = "jariThumbCari",
    )
    val alfaHalo by animateFloatAsState(
        targetValue = if (menggeser) 0.20f else 0f,
        animationSpec = tween(120),
        label = "haloThumbCari",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(aktif) {
                if (!aktif) return@pointerInput
                // Ketuk dan geser ditangani satu detektor bersamaan. Dua
                // detektor terpisah saling merebut kejadian sentuh, sehingga
                // bar sempat melompat ke titik awal tetapi tidak mengikuti
                // geseran jari. Di sini bar mengikuti jari sejak sentuhan
                // pertama sampai jari dilepas.
                awaitEachGesture {
                    val bawah = awaitFirstDown(requireUnconsumed = false)
                    onGeser((bawah.position.x / size.width).coerceIn(0f, 1f))
                    bawah.consume()

                    var selesai = false
                    while (!selesai) {
                        val perubahan = awaitPointerEvent()
                            .changes
                            .firstOrNull { it.id == bawah.id }
                        if (perubahan == null || !perubahan.pressed) {
                            selesai = true
                        } else {
                            onGeser((perubahan.position.x / size.width).coerceIn(0f, 1f))
                            perubahan.consume()
                        }
                    }
                    onGeserSelesai()
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tinggiPx = tinggiTrack.toPx()
            val garis = 1.dp.toPx()
            val tengahY = size.height / 2f
            val radius = CornerRadius((tinggiPx + garis * 2f) / 2f)

            // Dasar bar dibuat pekat, bukan tembus pandang seperti sebelumnya:
            // penanda penyangga dan penanda posisi perlu latar yang tetap,
            // sedangkan video di belakangnya bisa terang atau gelap. Pada video
            // terang dasar tembus pandang nyaris menyatu dengan gambarnya.
            drawRoundRect(
                color = DasarCari,
                topLeft = Offset(0f, tengahY - tinggiPx / 2f - garis),
                size = Size(size.width, tinggiPx + garis * 2f),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(0f, tengahY - tinggiPx / 2f),
                size = Size(size.width, tinggiPx),
                cornerRadius = CornerRadius(tinggiPx / 2f),
            )
            // Simpanan disk digambar paling belakang. Yang terlihat dari kuning
            // hanya bagian yang tidak tertutup coral: data yang sudah ada di
            // perangkat, tetapi belum masuk penyangga memori.
            simpanan.forEach { rentang ->
                drawRoundRect(
                    color = SimpananCari,
                    topLeft = Offset(size.width * rentang.start, tengahY - tinggiPx / 2f),
                    size = Size(size.width * (rentang.endInclusive - rentang.start), tinggiPx),
                    cornerRadius = CornerRadius(tinggiPx / 2f),
                )
            }
            // Penyangga digambar lebih dulu, lalu posisi putar menimpanya.
            // Yang terlihat dari coral hanya bagian di depan gambar berjalan,
            // yaitu sisa unduhan yang belum ditonton.
            if (penyangga > 0f) {
                drawRoundRect(
                    color = PenyanggaCari,
                    topLeft = Offset(0f, tengahY - tinggiPx / 2f),
                    size = Size(size.width * penyangga, tinggiPx),
                    cornerRadius = CornerRadius(tinggiPx / 2f),
                )
            }
            // Kuning dan coral berdampingan langsung hanya terpaut 1,76:1, jadi
            // batasnya diberi celah sewarna dasar bar: pembedanya bentuk, bukan
            // warna semata.
            if (penyangga > 0f && simpanan.any { it.endInclusive > penyangga }) {
                drawRect(
                    color = DasarCari,
                    topLeft = Offset(
                        (size.width * penyangga - garis / 2f).coerceAtLeast(0f),
                        tengahY - tinggiPx / 2f - garis,
                    ),
                    size = Size(garis, tinggiPx + garis * 2f),
                )
            }
            drawRoundRect(
                color = aksen,
                topLeft = Offset(0f, tengahY - tinggiPx / 2f),
                size = Size(size.width * kemajuan, tinggiPx),
                cornerRadius = CornerRadius(tinggiPx / 2f),
            )

            val radiusPx = jariThumb.toPx()
            val thumbX = (size.width * kemajuan).coerceIn(radiusPx, size.width - radiusPx)

            if (alfaHalo > 0f) {
                drawCircle(
                    color = Color.White.copy(alpha = alfaHalo),
                    radius = 24.dp.toPx(),
                    center = Offset(thumbX, tengahY),
                )
            }
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = radiusPx + garis,
                center = Offset(thumbX, tengahY),
            )
            drawCircle(
                color = Color.White,
                radius = radiusPx,
                center = Offset(thumbX, tengahY),
            )
        }

        val lebarBadge = 64.dp
        val badgeX = (maxWidth - lebarBadge) * kemajuan

        AnimatedVisibility(
            visible = menggeser,
            enter = fadeIn(tween(120)) + scaleIn(
                initialScale = 0.9f,
                animationSpec = tween(120),
            ),
            exit = fadeOut(tween(90)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = badgeX, top = 0.dp),
        ) {
            Text(
                modifier = Modifier
                    .widthIn(min = lebarBadge)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                text = teksWaktu,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = IsiHud,
            )
        }
    }
}

/**
 * Panel subtitle di tombol kiri bar kendali.
 *
 * Isinya dipisah menjadi dua bagian supaya tidak bercampur: "Bahasa subtitle"
 * untuk memilih berkas subtitle yang diputar, dan "Tampilan subtitle" untuk
 * mengatur gayanya. Pilihan audio tidak di sini, melainkan di menu opsi lain
 * yang dibuka tombol titik-tiga.
 */
@Composable
fun PanelSubtitle(
    keadaan: KeadaanPemutar,
    onPilihSubtitle: (Int) -> Unit,
    onPilihGaya: (GayaSubtitle) -> Unit,
    onTutup: () -> Unit,
    modifier: Modifier = Modifier,
    terjemahan: TerjemahanPemutar? = null,
    /** Membuka pemilih berkas subtitle; null saat pemutar tidak menyediakannya. */
    onPilihBerkas: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize()) {
        TiraiPanel(onTutup = onTutup)

        PanelKecil(
            asal = AsalKiriBawah,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 12.dp, bottom = JarakPanelBawah)
                .widthIn(min = 260.dp, max = 360.dp),
        ) {
            IsiPanelSubtitle(
                keadaan = keadaan,
                onPilihSubtitle = onPilihSubtitle,
                onPilihGaya = onPilihGaya,
                terjemahan = terjemahan,
                onPilihBerkas = onPilihBerkas,
            )
        }
    }
}

/**
 * Panel subtitle versi popup untuk kotak halaman menonton, turun dari tepi
 * kiri bawah kotak video supaya tetap dekat dengan tombol subtitle.
 */
@Composable
internal fun PopupPanelSubtitle(
    keadaan: KeadaanPemutar,
    onPilihSubtitle: (Int) -> Unit,
    onPilihGaya: (GayaSubtitle) -> Unit,
    onTutup: () -> Unit,
    terjemahan: TerjemahanPemutar? = null,
    onPilihBerkas: (() -> Unit)? = null,
) {
    val jarakPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    Popup(
        popupPositionProvider = remember(jarakPx) {
            PosisiPopupBawah(rataKanan = false, jarakPx = jarakPx)
        },
        onDismissRequest = onTutup,
        properties = PopupProperties(focusable = true),
    ) {
        PanelKecil(
            asal = AsalKiriBawah,
            modifier = Modifier.widthIn(min = 260.dp, max = 360.dp),
        ) {
            IsiPanelSubtitle(
                keadaan = keadaan,
                onPilihSubtitle = onPilihSubtitle,
                onPilihGaya = onPilihGaya,
                terjemahan = terjemahan,
                onPilihBerkas = onPilihBerkas,
            )
        }
    }
}

/** Bagian yang sedang tampil di dalam panel subtitle. */
private enum class BagianSubtitle { UTAMA, BAHASA, TERJEMAHAN, TAMPILAN }

/**
 * Isi panel subtitle, dipakai versi jendela penuh maupun versi popup.
 *
 * Dipisah menjadi dua bagian supaya pemilihan bahasa subtitle tidak bercampur
 * dengan pengaturan tampilannya: daftar utama punya dua baris, "Bahasa
 * subtitle" membuka daftar berkas subtitle dan "Tampilan subtitle" membuka
 * setelan gaya. Pada bagian tampilan, pratinjaunya dipaku di atas supaya contoh
 * selalu terlihat sambil gaya diubah.
 *
 * Bar "[rm_pemutar_terjemahan]" ditambahkan di bawah keduanya selama sumbernya
 * belum punya subtitle bahasa tujuan. Track terjemahan dipisah dari daftar
 * resmi, jadi pemilihan bahasa resmi dan pilihan terjemahan tidak bercampur.
 */
@Composable
private fun IsiPanelSubtitle(
    keadaan: KeadaanPemutar,
    onPilihSubtitle: (Int) -> Unit,
    onPilihGaya: (GayaSubtitle) -> Unit,
    terjemahan: TerjemahanPemutar?,
    onPilihBerkas: (() -> Unit)?,
) {
    var bagian by remember { mutableStateOf(BagianSubtitle.UTAMA) }
    val bahasaAktif = if (keadaan.subtitleTerpilih < 0) {
        stringResource(R.string.rm_pemutar_track_mati)
    } else {
        keadaan.trackSubtitle.firstOrNull { it.id == keadaan.subtitleTerpilih }?.nama
            ?: keadaan.trackTerjemahan.firstOrNull { it.id == keadaan.subtitleTerpilih }?.nama
    }
    val tampilTerjemahan = terjemahan != null && terjemahan.status != StatusTerjemahan.RESMI

    Column(
        modifier = Modifier
            .heightIn(max = if (bagian == BagianSubtitle.TAMPILAN) 470.dp else 360.dp)
            .padding(vertical = 4.dp),
    ) {
        when (bagian) {
            BagianSubtitle.UTAMA -> {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                ) {
                    BarisOpsi(
                        ikonRes = R.drawable.ic_languages,
                        label = stringResource(R.string.rm_pemutar_subtitle_bahasa),
                        nilai = bahasaAktif,
                        onClick = { bagian = BagianSubtitle.BAHASA },
                    )
                    PemisahPanel()
                    BarisOpsi(
                        ikonRes = R.drawable.ic_player_subtitles,
                        label = stringResource(R.string.rm_pemutar_subtitle),
                        nilai = stringResource(keadaan.gayaSubtitle.ukuran.label()),
                        onClick = { bagian = BagianSubtitle.TAMPILAN },
                    )
                    if (tampilTerjemahan) {
                        PemisahPanel()
                        BarisOpsi(
                            ikonRes = R.drawable.ic_languages,
                            label = stringResource(R.string.rm_pemutar_terjemahan),
                            nilai = nilaiTerjemahan(
                                status = terjemahan.status,
                                terpilih = keadaan.trackTerjemahan.any {
                                    it.id == keadaan.subtitleTerpilih
                                },
                                progres = terjemahan.progres,
                            ),
                            onClick = { bagian = BagianSubtitle.TERJEMAHAN },
                        )
                    }
                }
            }

            BagianSubtitle.BAHASA -> {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                ) {
                    KepalaBagian(
                        judul = stringResource(R.string.rm_pemutar_subtitle_bahasa),
                        onKembali = { bagian = BagianSubtitle.UTAMA },
                    )
                    Pilihan(
                        label = stringResource(R.string.rm_pemutar_track_mati),
                        terpilih = keadaan.subtitleTerpilih < 0,
                        onClick = {
                            onPilihSubtitle(-1)
                            bagian = BagianSubtitle.UTAMA
                        },
                    )
                    keadaan.trackSubtitle.forEach { track ->
                        Pilihan(
                            label = track.nama,
                            terpilih = track.id == keadaan.subtitleTerpilih,
                            onClick = {
                                onPilihSubtitle(track.id)
                                bagian = BagianSubtitle.UTAMA
                            },
                        )
                    }
                    // Memilih berkas sendiri adalah tindakan, bukan pilihan track,
                    // jadi ia duduk terpisah di bawah daftar dan tanpa tanda centang.
                    if (onPilihBerkas != null) {
                        PemisahPanel()
                        BarisOpsi(
                            ikonRes = R.drawable.ic_player_subtitles,
                            label = stringResource(R.string.rm_pemutar_subtitle_berkas),
                            nilai = null,
                            onClick = onPilihBerkas,
                        )
                    }
                }
            }

            BagianSubtitle.TERJEMAHAN -> {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                ) {
                    KepalaBagian(
                        judul = stringResource(R.string.rm_pemutar_terjemahan),
                        onKembali = { bagian = BagianSubtitle.UTAMA },
                    )
                    if (terjemahan != null) {
                        IsiTerjemahan(
                            keadaan = keadaan,
                            terjemahan = terjemahan,
                            onPilihSubtitle = onPilihSubtitle,
                            onSelesai = { bagian = BagianSubtitle.UTAMA },
                        )
                    }
                }
            }

            BagianSubtitle.TAMPILAN -> {
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_subtitle),
                    onKembali = { bagian = BagianSubtitle.UTAMA },
                )
                PratinjauSubtitle(gaya = keadaan.gayaSubtitle)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                ) {
                    IsiSetelanSubtitle(
                        gaya = keadaan.gayaSubtitle,
                        onPilihGaya = onPilihGaya,
                    )
                }
            }
        }
    }
}

/** Nilai bar terjemahan di daftar utama, mengikuti keadaannya. */
@Composable
private fun nilaiTerjemahan(
    status: StatusTerjemahan,
    terpilih: Boolean,
    progres: ProgresTerjemahan?,
): String? =
    when (status) {
        StatusTerjemahan.SIAP -> stringResource(
            if (terpilih) {
                R.string.rm_pemutar_terjemahan_aktif
            } else {
                R.string.rm_pemutar_terjemahan_tersedia
            },
        )

        StatusTerjemahan.MENYIAPKAN -> progres
            ?.takeIf { it.total > 0 }
            ?.let { stringResource(R.string.rm_pemutar_terjemahan_menerjemah_ringkas, it.persen) }
            ?: stringResource(R.string.rm_pemutar_terjemahan_menyiapkan)

        StatusTerjemahan.BELUM -> stringResource(R.string.rm_pemutar_terjemahan_belum)
        StatusTerjemahan.GAGAL -> stringResource(R.string.rm_pemutar_terjemahan_gagal)
        StatusTerjemahan.PERLU_MASUK -> stringResource(R.string.rm_pemutar_terjemahan_masuk)
        StatusTerjemahan.RESMI -> null
    }

/** Isi subbagian terjemahan: satu pilihan track, atau keterangan keadaannya. */
@Composable
private fun IsiTerjemahan(
    keadaan: KeadaanPemutar,
    terjemahan: TerjemahanPemutar,
    onPilihSubtitle: (Int) -> Unit,
    onSelesai: () -> Unit,
) {
    when (terjemahan.status) {
        StatusTerjemahan.SIAP -> {
            val track = keadaan.trackTerjemahan.firstOrNull()
            if (track != null) {
                Pilihan(
                    label = track.nama,
                    terpilih = track.id == keadaan.subtitleTerpilih,
                    onClick = {
                        onPilihSubtitle(track.id)
                        onSelesai()
                    },
                )
                KeteranganTerjemahan(stringResource(R.string.rm_pemutar_terjemahan_ket))
            } else {
                BarisStatusTerjemahan(stringResource(R.string.rm_pemutar_terjemahan_menyiapkan))
            }
        }

        StatusTerjemahan.MENYIAPKAN ->
            BarisProgresTerjemahan(terjemahan.progres)

        StatusTerjemahan.BELUM -> {
            BarisStatusTerjemahan(stringResource(R.string.rm_pemutar_terjemahan_belum))
            Pilihan(
                label = stringResource(R.string.rm_pemutar_terjemahan_siapkan),
                terpilih = false,
                onClick = terjemahan.onSiapkan,
            )
        }

        StatusTerjemahan.GAGAL -> {
            BarisStatusTerjemahan(stringResource(R.string.rm_pemutar_terjemahan_gagal))
            Pilihan(
                label = stringResource(R.string.rm_pemutar_terjemahan_cobaLagi),
                terpilih = false,
                onClick = terjemahan.onSiapkan,
            )
        }

        StatusTerjemahan.PERLU_MASUK ->
            BarisStatusTerjemahan(stringResource(R.string.rm_pemutar_terjemahan_masuk))

        StatusTerjemahan.RESMI -> Unit
    }
}

/**
 * Baris progres terjemahan: keterangan di kiri, persentase di kanan, dan bar
 * bergerak di bawahnya.
 *
 * Selama jumlah cue-nya belum diketahui (model bahasanya masih diunduh, atau
 * daftar subtitle-nya masih diambil), bar bergerak sebagai sapuan dan angkanya
 * belum ditampilkan. Begitu jumlahnya diketahui, angkanya muncul dan barnya
 * mengisi sesuai persentase sesungguhnya.
 */
@Composable
private fun BarisProgresTerjemahan(progres: ProgresTerjemahan?) {
    val colors = MaterialTheme.colorScheme
    val persen = progres?.takeIf { it.total > 0 }?.persen

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (persen != null) {
                        R.string.rm_pemutar_terjemahan_menerjemah
                    } else {
                        R.string.rm_pemutar_terjemahan_menyiapkan
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (persen != null) {
                Text(
                    text = stringResource(R.string.rm_pemutar_terjemahan_persen, persen),
                    // Angka tabular: lebar digitnya tetap, jadi angkanya tidak
                    // menggeser baris saat nilainya berubah tiap persen.
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.primary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BarProgresTerjemahan(persen = persen)
    }
}

/**
 * Bar progres bergaya isian bergradien dengan ujung membulat.
 *
 * Isian yang diketahui dianimasikan supaya perpindahannya mengalir, bukan
 * melompat; saat nilainya belum diketahui, yang bergerak adalah sapuan denyut
 * dari kiri ke kanan supaya pekerjaan yang hidup tetap terbaca.
 */
@Composable
private fun BarProgresTerjemahan(persen: Int?) {
    val colors = MaterialTheme.colorScheme
    val sasaran = (persen ?: 0) / 100f
    // Saat animasi dimatikan sistem, isiannya langsung ke nilainya dan sapuan
    // denyutnya diam, mengikuti perlakuan kerangka memuat.
    val hidup = remember { ValueAnimator.areAnimatorsEnabled() }

    val denyut = if (hidup) {
        val transisi = rememberInfiniteTransition(label = "denyutProgresTerjemahan")
        transisi.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sapuanProgresTerjemahan",
        ).value
    } else {
        0.32f
    }

    val animasiIsi = animateFloatAsState(
        targetValue = sasaran,
        animationSpec = tween(durationMillis = 450, easing = LinearEasing),
        label = "isiProgresTerjemahan",
    )
    val isi = if (hidup) animasiIsi.value else sasaran

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics {
                if (persen != null) {
                    progressBarRangeInfo = ProgressBarRangeInfo(sasaran, 0f..1f)
                }
            },
    ) {
        val radius = size.height / 2
        drawRoundRect(
            color = colors.onSurface.copy(alpha = 0.14f),
            cornerRadius = CornerRadius(radius, radius),
        )

        if (persen != null) {
            val lebar = size.width * isi.coerceIn(0f, 1f)
            if (lebar > 0f) {
                drawRoundRect(
                    brush = warnaIsian(colors, lebar),
                    size = Size(lebar, size.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
        } else {
            // Sapuan cahaya selebar sepertiga bar yang berjalan dari kiri ke kanan.
            val lebarSapuan = size.width * 0.34f
            val mulai = (size.width + lebarSapuan) * denyut - lebarSapuan
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = 0f),
                        colors.primary.copy(alpha = 0.9f),
                        colors.primary.copy(alpha = 0f),
                    ),
                    startX = mulai,
                    endX = mulai + lebarSapuan,
                ),
                topLeft = Offset(mulai, 0f),
                size = Size(lebarSapuan, size.height),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }
}

/** Isian gradien: ujung kanannya paling pekat, sebagai penanda tepi bergerak. */
private fun warnaIsian(colors: ColorScheme, lebar: Float): Brush = Brush.horizontalGradient(
    colors = listOf(
        colors.primary.copy(alpha = 0.55f),
        colors.primary,
    ),
    startX = 0f,
    endX = lebar,
)

/** Keterangan penjelas di bawah satu pilihan, lebih kecil dari baris statusnya. */
@Composable
private fun KeteranganTerjemahan(teks: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        text = teks,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Satu baris keterangan keadaan di subbagian terjemahan; tidak bisa ditekan. */
@Composable
private fun BarisStatusTerjemahan(teks: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        text = teks,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Bagian yang sedang tampil di dalam menu titik-tiga. */
private enum class BagianLain { UTAMA, MUTU, SKALA, KECEPATAN, AUDIO, SETELAN }

/**
 * Panel opsi lain, dibuka tombol titik-tiga di ujung kanan bar kendali.
 *
 * Susunannya mengikuti menu pemutar acuan: baris ringkas berisi ikon, nama
 * pilihan, dan nilainya. Pilihan audio, mutu gambar, skala gambar, kecepatan
 * putar, dan setelan perilaku pemutar dibuka sebagai subbagian di dalam menu
 * yang sama, jadi menunya tetap pendek walau pilihan mutunya banyak. Layar
 * penuh tidak di sini karena sudah punya tombol sendiri di samping titik-tiga,
 * dan tampilan subtitle tidak di sini karena sudah pindah ke panel tombol
 * subtitle di kiri.
 */
@Composable
fun PanelLain(
    keadaan: KeadaanPemutar,
    onPilihAudio: (Int) -> Unit,
    onPilihMutu: (Int) -> Unit,
    onPilihSkala: (SkalaPemutar) -> Unit,
    onPilihKecepatan: (Float) -> Unit,
    onUbahSetelan: (SetelanPemutar) -> Unit,
    onTutup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        TiraiPanel(onTutup = onTutup)

        PanelKecil(
            asal = AsalKananBawah,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 12.dp, bottom = JarakPanelBawah)
                .widthIn(min = 220.dp, max = 300.dp),
        ) {
            IsiPanelLain(
                keadaan = keadaan,
                onPilihAudio = onPilihAudio,
                onPilihMutu = onPilihMutu,
                onPilihSkala = onPilihSkala,
                onPilihKecepatan = onPilihKecepatan,
                onUbahSetelan = onUbahSetelan,
            )
        }
    }
}

/**
 * Menu opsi lain versi popup untuk kotak halaman menonton.
 *
 * Panelnya tidak menempel di tepi layar, melainkan turun dari tepi kanan bawah
 * kotak video supaya tetap dekat dengan tombol titik-tiga yang membukanya.
 * Ketukan di luar panel menutupnya.
 */
@Composable
internal fun PopupPanelLain(
    keadaan: KeadaanPemutar,
    onPilihAudio: (Int) -> Unit,
    onPilihMutu: (Int) -> Unit,
    onPilihSkala: (SkalaPemutar) -> Unit,
    onPilihKecepatan: (Float) -> Unit,
    onUbahSetelan: (SetelanPemutar) -> Unit,
    onTutup: () -> Unit,
) {
    val jarakPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    Popup(
        popupPositionProvider = remember(jarakPx) {
            PosisiPopupBawah(rataKanan = true, jarakPx = jarakPx)
        },
        onDismissRequest = onTutup,
        properties = PopupProperties(focusable = true),
    ) {
        PanelKecil(
            asal = AsalKananBawah,
            modifier = Modifier.widthIn(min = 220.dp, max = 300.dp),
        ) {
            IsiPanelLain(
                keadaan = keadaan,
                onPilihAudio = onPilihAudio,
                onPilihMutu = onPilihMutu,
                onPilihSkala = onPilihSkala,
                onPilihKecepatan = onPilihKecepatan,
                onUbahSetelan = onUbahSetelan,
            )
        }
    }
}

@Composable
private fun IsiPanelLain(
    keadaan: KeadaanPemutar,
    onPilihAudio: (Int) -> Unit,
    onPilihMutu: (Int) -> Unit,
    onPilihSkala: (SkalaPemutar) -> Unit,
    onPilihKecepatan: (Float) -> Unit,
    onUbahSetelan: (SetelanPemutar) -> Unit,
) {
    val daftarKecepatan = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    val audioAktif = if (keadaan.audioTerpilih < 0) {
        stringResource(R.string.rm_pemutar_track_mati)
    } else {
        keadaan.trackAudio.firstOrNull { it.id == keadaan.audioTerpilih }?.nama
    }
    var bagian by remember { mutableStateOf(BagianLain.UTAMA) }

    Column(
        modifier = Modifier
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
    ) {
        when (bagian) {
            BagianLain.UTAMA -> {
                BarisOpsi(
                    ikonRes = R.drawable.ic_player_audiotrack,
                    label = stringResource(R.string.rm_pemutar_track_audio),
                    nilai = audioAktif,
                    onClick = { bagian = BagianLain.AUDIO },
                )
                PemisahPanel()
                // Mutu hanya berarti kalau abyss menyediakan lebih dari
                // satu pilihan; satu mutu tunggal tidak perlu dipilih.
                if (keadaan.daftarMutu.size > 1) {
                    BarisOpsi(
                        ikonRes = R.drawable.ic_display_settings,
                        label = stringResource(R.string.rm_pemutar_mutu),
                        nilai = keadaan.daftarMutu.getOrNull(keadaan.mutuTerpilih),
                        onClick = { bagian = BagianLain.MUTU },
                    )
                    PemisahPanel()
                }
                BarisOpsi(
                    ikonRes = R.drawable.ic_player_ratio,
                    label = stringResource(R.string.rm_pemutar_skala),
                    nilai = stringResource(keadaan.skala.label()),
                    onClick = { bagian = BagianLain.SKALA },
                )
                PemisahPanel()
                BarisOpsi(
                    ikonRes = R.drawable.ic_auto_speed,
                    label = stringResource(R.string.rm_pemutar_kecepatan),
                    nilai = stringResource(
                        R.string.rm_pemutar_kecepatan_nilai,
                        formatKecepatan(keadaan.kecepatan),
                    ),
                    onClick = { bagian = BagianLain.KECEPATAN },
                )
                PemisahPanel()
                BarisOpsi(
                    ikonRes = R.drawable.ic_player_settings,
                    label = stringResource(R.string.rm_pemutar_setelan),
                    nilai = null,
                    onClick = { bagian = BagianLain.SETELAN },
                )
            }

            BagianLain.MUTU -> {
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_mutu),
                    onKembali = { bagian = BagianLain.UTAMA },
                )
                keadaan.daftarMutu.forEachIndexed { indeks, label ->
                    Pilihan(
                        label = label,
                        terpilih = indeks == keadaan.mutuTerpilih,
                        onClick = {
                            onPilihMutu(indeks)
                            bagian = BagianLain.UTAMA
                        },
                    )
                }
            }

            BagianLain.SKALA -> {
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_skala),
                    onKembali = { bagian = BagianLain.UTAMA },
                )
                SkalaPemutar.entries.forEach { skala ->
                    Pilihan(
                        label = stringResource(skala.label()),
                        terpilih = skala == keadaan.skala,
                        onClick = {
                            onPilihSkala(skala)
                            bagian = BagianLain.UTAMA
                        },
                    )
                }
            }

            BagianLain.KECEPATAN -> {
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_kecepatan),
                    onKembali = { bagian = BagianLain.UTAMA },
                )
                daftarKecepatan.forEach { satu ->
                    Pilihan(
                        label = stringResource(R.string.rm_pemutar_kecepatan_nilai, formatKecepatan(satu)),
                        terpilih = abs(keadaan.kecepatan - satu) < 0.01f,
                        onClick = {
                            onPilihKecepatan(satu)
                            bagian = BagianLain.UTAMA
                        },
                    )
                }
            }

            BagianLain.AUDIO -> {
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_track_audio),
                    onKembali = { bagian = BagianLain.UTAMA },
                )
                Pilihan(
                    label = stringResource(R.string.rm_pemutar_track_mati),
                    terpilih = keadaan.audioTerpilih < 0,
                    onClick = {
                        onPilihAudio(-1)
                        bagian = BagianLain.UTAMA
                    },
                )
                keadaan.trackAudio.forEach { track ->
                    Pilihan(
                        label = track.nama,
                        terpilih = track.id == keadaan.audioTerpilih,
                        onClick = {
                            onPilihAudio(track.id)
                            bagian = BagianLain.UTAMA
                        },
                    )
                }
            }

            BagianLain.SETELAN -> {
                val setelan = keadaan.setelan
                KepalaBagian(
                    judul = stringResource(R.string.rm_pemutar_setelan),
                    onKembali = { bagian = BagianLain.UTAMA },
                )
                JudulBagian(stringResource(R.string.rm_pemutar_setelan_grup_gestur))
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_volume),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_volume_ket),
                    aktif = setelan.gesturVolume,
                    onUbah = { onUbahSetelan(setelan.copy(gesturVolume = it)) },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_kecerahan),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_kecerahan_ket),
                    aktif = setelan.gesturKecerahan,
                    onUbah = { onUbahSetelan(setelan.copy(gesturKecerahan = it)) },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_simpan_kecerahan),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_simpan_kecerahan_ket),
                    aktif = setelan.simpanKecerahan,
                    onUbah = { onUbahSetelan(setelan.copy(simpanKecerahan = it)) },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_geser_cari),
                    aktif = setelan.geserCari,
                    onUbah = { onUbahSetelan(setelan.copy(geserCari = it)) },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_ketuk_cari),
                    aktif = setelan.ketukGandaCari,
                    onUbah = { onUbahSetelan(setelan.copy(ketukGandaCari = it)) },
                )
                BarisGeser(
                    label = stringResource(R.string.rm_pemutar_setelan_jeda_ketuk),
                    teksNilai = stringResource(
                        R.string.rm_pemutar_setelan_jeda_ketuk_nilai,
                        setelan.jedaKetukGandaDetik,
                    ),
                    nilai = setelan.jedaKetukGandaDetik.toFloat(),
                    rentang = JEDA_KETUK_GANDA_MIN.toFloat()..JEDA_KETUK_GANDA_MAX.toFloat(),
                    langkah = JEDA_KETUK_GANDA_MAX - JEDA_KETUK_GANDA_MIN - 1,
                    cacat = !setelan.ketukGandaCari,
                    onNilai = {
                        onUbahSetelan(setelan.copy(jedaKetukGandaDetik = it.roundToInt()))
                    },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_ketuk_putar),
                    aktif = setelan.ketukGandaPutar,
                    onUbah = { onUbahSetelan(setelan.copy(ketukGandaPutar = it)) },
                )
                JudulBagian(stringResource(R.string.rm_pemutar_setelan_grup_tahan))
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_tahan_cepat),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_tahan_cepat_ket),
                    aktif = setelan.tahanCepat,
                    onUbah = { onUbahSetelan(setelan.copy(tahanCepat = it)) },
                )
                BarisGeser(
                    label = stringResource(R.string.rm_pemutar_setelan_kecepatan_tahan),
                    teksNilai = stringResource(
                        R.string.rm_pemutar_kecepatan_nilai,
                        formatKecepatan(setelan.kecepatanTahan),
                    ),
                    nilai = setelan.kecepatanTahan,
                    rentang = KECEPATAN_TAHAN_MIN..KECEPATAN_TAHAN_MAX,
                    langkah = ((KECEPATAN_TAHAN_MAX - KECEPATAN_TAHAN_MIN) / 0.25f).roundToInt() - 1,
                    cacat = !setelan.tahanCepat,
                    onNilai = { onUbahSetelan(setelan.copy(kecepatanTahan = it)) },
                )
                JudulBagian(stringResource(R.string.rm_pemutar_setelan_grup_pemutaran))
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_lanjutkan),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_lanjutkan_ket),
                    aktif = setelan.lanjutkanTontonan,
                    onUbah = { onUbahSetelan(setelan.copy(lanjutkanTontonan = it)) },
                )
                BarisSaklar(
                    label = stringResource(R.string.rm_pemutar_setelan_turun_mutu),
                    keterangan = stringResource(R.string.rm_pemutar_setelan_turun_mutu_ket),
                    aktif = setelan.turunkanMutuOtomatis,
                    onUbah = { onUbahSetelan(setelan.copy(turunkanMutuOtomatis = it)) },
                )
                JudulBagian(stringResource(R.string.rm_pemutar_setelan_grup_orientasi))
                OrientasiPemutar.entries.forEach { pilihan ->
                    Pilihan(
                        label = stringResource(pilihan.label()),
                        terpilih = pilihan == setelan.orientasi,
                        onClick = { onUbahSetelan(setelan.copy(orientasi = pilihan)) },
                    )
                }
            }
        }
    }
}

/**
 * Menaruh popup panel tepat di bawah kotak pemutar, rata kanan kalau dibuka
 * dari tombol kanan dan rata kiri kalau dibuka dari tombol kiri. Titiknya
 * dijaga tetap di dalam layar supaya panel tidak terpotong.
 */
private class PosisiPopupBawah(
    private val rataKanan: Boolean,
    private val jarakPx: Int,
) : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val xKiri = if (rataKanan) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val xMaks = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val yMaks = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return IntOffset(
            x = xKiri.coerceIn(0, xMaks),
            y = (anchorBounds.bottom + jarakPx).coerceIn(0, yMaks),
        )
    }
}

@Composable
private fun PanelKecil(
    asal: TransformOrigin,
    modifier: Modifier,
    isi: @Composable () -> Unit,
) {
    val transisi = remember {
        MutableTransitionState(false).apply { targetState = true }
    }

    AnimatedVisibility(
        visibleState = transisi,
        enter = fadeIn(tween(120)) + scaleIn(
            initialScale = 0.94f,
            transformOrigin = asal,
            animationSpec = tween(120),
        ),
        exit = fadeOut(tween(90)),
        modifier = modifier,
    ) {
        Surface(
            shape = BentukPanel,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            ),
        ) {
            isi()
        }
    }
}

/** Lapisan transparan penangkap ketukan di luar panel. */
@Composable
private fun TiraiPanel(onTutup: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onTutup,
            )
    )
}

@Composable
private fun JudulBagian(judul: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp),
        text = judul,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Baris pembuka subbagian: ikon di kiri, nama pilihan, lalu nilai aktif di
 * kanan. Nilainya ditampilkan supaya pemakai tidak perlu membuka subbagian
 * hanya untuk tahu setelan yang sedang dipakai.
 */
@Composable
private fun BarisOpsi(
    ikonRes: Int,
    label: String,
    nilai: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(ikonRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (nilai != null) {
            Text(
                modifier = Modifier.padding(start = 8.dp),
                text = nilai,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Kepala subbagian: panah kembali dan judulnya. Seluruh baris bisa ditekan
 * supaya balik ke daftar utama terasa mudah, tanpa menutup menunya.
 */
@Composable
private fun KepalaBagian(
    judul: String,
    onKembali: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onKembali)
            .padding(start = 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.rm_pemutar_kembali_menu),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Text(
            modifier = Modifier.padding(start = 16.dp),
            text = judul,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PemisahPanel() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

/**
 * Baris saklar di panel setelan: nama pilihan, keterangan singkat, lalu
 * saklarnya di kanan. Seluruh baris bisa ditekan supaya area sentuh luas.
 */
@Composable
private fun BarisSaklar(
    label: String,
    aktif: Boolean,
    onUbah: (Boolean) -> Unit,
    keterangan: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onUbah(!aktif) }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (keterangan != null) {
                Text(
                    text = keterangan,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = aktif,
            onCheckedChange = onUbah,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * Baris penggeser di panel setelan: nama pilihan dan nilainya di atas, lalu
 * penggesernya. Kalau [cacat] aktif, barisnya diredupkan dan tidak bisa digeser
 * karena pilihan induknya sedang dimatikan.
 */
@Composable
private fun BarisGeser(
    label: String,
    teksNilai: String,
    nilai: Float,
    rentang: ClosedFloatingPointRange<Float>,
    langkah: Int,
    onNilai: (Float) -> Unit,
    cacat: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (cacat) 0.38f else 1f)
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = teksNilai,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = nilai,
            onValueChange = onNilai,
            valueRange = rentang,
            steps = langkah.coerceAtLeast(0),
            enabled = !cacat,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )
    }
}

/** Satu baris pilihan. Pilihan aktif ditandai centang dan warna aksen. */
@Composable
private fun Pilihan(
    label: String,
    terpilih: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (terpilih) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        if (terpilih) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(18.dp),
            )
        }
    }
}

/**
 * Seluruh deretan setelan tampilan subtitle. Dipisah dari cabang panel supaya
 * bisa digeser sendiri di bawah pratinjau yang dipaku di atas.
 */
@Composable
private fun IsiSetelanSubtitle(
    gaya: GayaSubtitle,
    onPilihGaya: (GayaSubtitle) -> Unit,
) {
    JudulBagian(stringResource(R.string.rm_pemutar_subtitle_grup_teks))
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_ukuran),
        pilihan = UkuranSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.ukuran,
        onPilih = { onPilihGaya(gaya.copy(ukuran = it)) },
    )
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_huruf),
        pilihan = HurufSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.huruf,
        onPilih = { onPilihGaya(gaya.copy(huruf = it)) },
    )
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_gaya_huruf),
        pilihan = GayaHurufSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.gayaHuruf,
        onPilih = { onPilihGaya(gaya.copy(gayaHuruf = it)) },
    )
    JudulBagian(stringResource(R.string.rm_pemutar_subtitle_grup_warna))
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_warna),
        pilihan = WarnaSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.warna,
        warna = { Color(it.warnaArgb) },
        onPilih = { onPilihGaya(gaya.copy(warna = it)) },
    )
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_latar),
        pilihan = LatarSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.latar,
        onPilih = { onPilihGaya(gaya.copy(latar = it)) },
    )
    JudulBagian(stringResource(R.string.rm_pemutar_subtitle_grup_tepi))
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_tepi),
        pilihan = TepiSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.tepi,
        onPilih = { onPilihGaya(gaya.copy(tepi = it)) },
    )
    if (gaya.tepi != TepiSubtitle.TIDAK_ADA) {
        BarisGeserTepi(
            nilai = gaya.tebalTepi,
            onNilai = { onPilihGaya(gaya.copy(tebalTepi = it)) },
        )
    }
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_warna_tepi),
        pilihan = WarnaTepiSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.warnaTepi,
        warna = { Color(it.warnaArgb) },
        onPilih = { onPilihGaya(gaya.copy(warnaTepi = it)) },
    )
    BarisPil(
        label = stringResource(R.string.rm_pemutar_subtitle_posisi),
        pilihan = PosisiSubtitle.entries.map { it to stringResource(it.label()) },
        terpilih = gaya.posisi,
        onPilih = { onPilihGaya(gaya.copy(posisi = it)) },
    )
    PemisahPanel()
    BarisAturUlang(onKlik = { onPilihGaya(GayaSubtitle()) })
}

/**
 * Pratinjau gaya subtitle di atas kotak gelap yang meniru permukaan video.
 *
 * Teksnya contoh, bukan subtitle asli, tetapi warna, ukuran, latar, tepi, dan
 * posisinya mengikuti pilihan pemakai, jadi perubahan langsung terlihat tanpa
 * menutup panel.
 */
@Composable
private fun PratinjauSubtitle(gaya: GayaSubtitle) {
    val contoh = stringResource(R.string.rm_pemutar_subtitle_contoh)
    val ukuranTeks = when (gaya.ukuran) {
        UkuranSubtitle.KECIL -> 11.sp
        UkuranSubtitle.SEDANG -> 14.sp
        UkuranSubtitle.BESAR -> 18.sp
        UkuranSubtitle.SANGAT_BESAR -> 22.sp
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .height(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(LatarContohVideo),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(modifier = Modifier.padding(bottom = jarakBawahPratinjau(gaya.posisi))) {
            TeksSubtitleBergaya(gaya = gaya, teks = contoh, ukuranTeks = ukuranTeks)
        }
    }
}

/** Jarak pratinjau dari tepi bawah, mengikuti pilihan posisi. */
private fun jarakBawahPratinjau(posisi: PosisiSubtitle): Dp = when (posisi) {
    PosisiSubtitle.RENDAH -> 8.dp
    PosisiSubtitle.SEDANG -> 24.dp
    PosisiSubtitle.TINGGI -> 40.dp
}

/**
 * Satu setelan subtitle: namanya di atas, deretan pil pilihan di bawahnya.
 * Deretnya bisa digeser mendatar, jadi pilihan yang panjang tetap muat di panel
 * sempit tanpa teksnya terpotong.
 */
@Composable
private fun <T> BarisPil(
    label: String,
    pilihan: List<Pair<T, String>>,
    terpilih: T,
    onPilih: (T) -> Unit,
    warna: ((T) -> Color)? = null,
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .selectableGroup()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            pilihan.forEach { (nilai, teks) ->
                PilGaya(
                    label = teks,
                    terpilih = nilai == terpilih,
                    warnaTitik = warna?.invoke(nilai),
                    onClick = { onPilih(nilai) },
                )
            }
        }
    }
}

/**
 * Pengatur ketebalan tepi huruf subtitle, dari tipis ke tebal. Nilainya
 * pecahan dari ukuran teks dan ditampilkan sebagai persen supaya mudah dibaca.
 */
@Composable
private fun BarisGeserTepi(nilai: Float, onNilai: (Float) -> Unit) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.rm_pemutar_subtitle_tebal_tepi),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.rm_pemutar_subtitle_tebal_tepi_nilai,
                    (nilai * 100).roundToInt(),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = nilai,
            onValueChange = onNilai,
            valueRange = TEBAL_TEPI_MIN..TEBAL_TEPI_MAX,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )
    }
}

/**
 * Satu pil pilihan. Bentuk pilnya ringkas, tetapi area sentuhnya tetap 48 dp
 * supaya nyaman dipakai jari.
 */
@Composable
private fun PilGaya(
    label: String,
    terpilih: Boolean,
    onClick: () -> Unit,
    warnaTitik: Color? = null,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .selectable(
                selected = terpilih,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (terpilih) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = if (terpilih) {
                null
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (warnaTitik != null) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(warnaTitik)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                shape = CircleShape,
                            ),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    color = if (terpilih) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** Baris untuk mengembalikan seluruh tampilan subtitle ke setelan bawaan. */
@Composable
private fun BarisAturUlang(onKlik: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onKlik)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_restart),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            modifier = Modifier.padding(start = 14.dp),
            text = stringResource(R.string.rm_pemutar_subtitle_atur_ulang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Tombol buka kunci saat kendali dikunci, ditaruh di slot yang sama dengan
 * tombol kunci di bar kendali layar penuh supaya pemakai menekan tempat yang
 * sama seperti saat mengunci.
 *
 * [tampil] diatur pemanggil: muncul sebentar saat kunci baru dipasang atau
 * saat pemakai mengetuk dua kali, lalu hilang lagi.
 */
@Composable
fun OverlayKunci(
    tampil: Boolean,
    onBukaKunci: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = tampil,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                )
                .padding(start = 70.dp, bottom = 20.dp),
        ) {
            IconButton(
                onClick = onBukaKunci,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_player_unlock_portrait),
                    contentDescription = stringResource(R.string.rm_pemutar_buka_kunci),
                    modifier = Modifier.size(24.dp),
                    tint = IsiHud,
                )
            }
        }
    }
}

/**
 * Penanda pemuatan video di tengah kotak.
 *
 * Spinner saja tidak cukup saat sambungan ke server lambat, jadi ada satu baris
 * keterangan di bawahnya. Kalimatnya berganti setelah menunggu cukup lama supaya
 * pemakaian tahu pemutar masih bekerja, bukan berhenti.
 */
@Composable
fun PenandaMemuat(
    lambat: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (lambat) R.string.rm_pemutar_lambat else R.string.rm_pemutar_menyiapkan
            ),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

/** Pil kecepatan tahan layar, mengikuti pil "2x" milik pemutar lain. */
@Composable
fun PenandaCepat(
    kecepatan: Float,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        text = "${formatKecepatan(kecepatan)}x",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
    )
}

/** Teks melayang untuk umpan balik gestur, misalnya hasil lompatan seek. */
@Composable
fun PetunjukGestur(
    teks: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            text = teks,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = IsiHud,
        )
    }
}

/**
 * Penanda galat pemutaran, dengan ajakan mencoba lagi atau kembali.
 *
 * [onBukaCadangan] dan [teksCadangan] dipakai sumber yang punya jalan lain saat
 * pemutarnya gagal, misalnya membuka halaman webnya. Kalau keduanya kosong,
 * tombol itu tidak muncul.
 */
@Composable
fun GalatPemutar(
    pesan: String,
    onCobaLagi: () -> Unit,
    onKembali: () -> Unit,
    onBukaCadangan: (() -> Unit)?,
    teksCadangan: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = pesan,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = Color.White,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onBukaCadangan != null && teksCadangan != null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        onClick = onBukaCadangan,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            text = teksCadangan,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    onClick = onCobaLagi,
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        text = stringResource(R.string.rm_pemutar_coba_lagi),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                onClick = onKembali,
            ) {
                Text(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    text = stringResource(R.string.rm_pemutar_kembali),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }
    }
}

private fun OrientasiPemutar.ikon(): Int = when (this) {
    OrientasiPemutar.OTOMATIS -> R.drawable.ic_player_screen_rotation
    OrientasiPemutar.LANSKAP -> R.drawable.ic_player_stay_landscape
    OrientasiPemutar.POTRET -> R.drawable.ic_player_stay_portrait
}

private fun OrientasiPemutar.label(): Int = when (this) {
    OrientasiPemutar.OTOMATIS -> R.string.rm_pemutar_orientasi_auto
    OrientasiPemutar.LANSKAP -> R.string.rm_pemutar_orientasi_lanskap
    OrientasiPemutar.POTRET -> R.string.rm_pemutar_orientasi_potret
}

private fun SkalaPemutar.label(): Int = when (this) {
    SkalaPemutar.IKUT_BINGKAI -> R.string.rm_pemutar_skala_ikut
    SkalaPemutar.POTONG_PENUH -> R.string.rm_pemutar_skala_potong
    SkalaPemutar.RENGGANG -> R.string.rm_pemutar_skala_renggang
    SkalaPemutar.ASLI -> R.string.rm_pemutar_skala_asli
}

private fun UkuranSubtitle.label(): Int = when (this) {
    UkuranSubtitle.KECIL -> R.string.rm_pemutar_subtitle_kecil
    UkuranSubtitle.SEDANG -> R.string.rm_pemutar_subtitle_sedang
    UkuranSubtitle.BESAR -> R.string.rm_pemutar_subtitle_besar
    UkuranSubtitle.SANGAT_BESAR -> R.string.rm_pemutar_subtitle_sangat_besar
}

private fun HurufSubtitle.label(): Int = when (this) {
    HurufSubtitle.BAWAAN -> R.string.rm_pemutar_subtitle_huruf_bawaan
    HurufSubtitle.SANS -> R.string.rm_pemutar_subtitle_huruf_sans
    HurufSubtitle.SERIF -> R.string.rm_pemutar_subtitle_huruf_serif
    HurufSubtitle.MONO -> R.string.rm_pemutar_subtitle_huruf_mono
}

private fun GayaHurufSubtitle.label(): Int = when (this) {
    GayaHurufSubtitle.NORMAL -> R.string.rm_pemutar_subtitle_gaya_normal
    GayaHurufSubtitle.TEBAL -> R.string.rm_pemutar_subtitle_gaya_tebal
    GayaHurufSubtitle.MIRING -> R.string.rm_pemutar_subtitle_gaya_miring
    GayaHurufSubtitle.TEBAL_MIRING -> R.string.rm_pemutar_subtitle_gaya_tebal_miring
}

private fun LatarSubtitle.label(): Int = when (this) {
    LatarSubtitle.TRANSPARAN -> R.string.rm_pemutar_subtitle_latar_transparan
    LatarSubtitle.RINGAN -> R.string.rm_pemutar_subtitle_latar_ringan
    LatarSubtitle.GELAP -> R.string.rm_pemutar_subtitle_latar_gelap
    LatarSubtitle.PEKAT -> R.string.rm_pemutar_subtitle_latar_pekat
}

private fun WarnaSubtitle.label(): Int = when (this) {
    WarnaSubtitle.PUTIH -> R.string.rm_pemutar_subtitle_warna_putih
    WarnaSubtitle.KUNING -> R.string.rm_pemutar_subtitle_warna_kuning
    WarnaSubtitle.HIJAU -> R.string.rm_pemutar_subtitle_warna_hijau
    WarnaSubtitle.BIRU -> R.string.rm_pemutar_subtitle_warna_biru
    WarnaSubtitle.MERAH -> R.string.rm_pemutar_subtitle_warna_merah
}

private fun WarnaTepiSubtitle.label(): Int = when (this) {
    WarnaTepiSubtitle.HITAM -> R.string.rm_pemutar_subtitle_warna_tepi_hitam
    WarnaTepiSubtitle.PUTIH -> R.string.rm_pemutar_subtitle_warna_tepi_putih
}

private fun TepiSubtitle.label(): Int = when (this) {
    TepiSubtitle.TIDAK_ADA -> R.string.rm_pemutar_subtitle_tepi_tidak
    TepiSubtitle.BAYANGAN -> R.string.rm_pemutar_subtitle_tepi_bayangan
    TepiSubtitle.GARIS -> R.string.rm_pemutar_subtitle_tepi_garis
}

private fun PosisiSubtitle.label(): Int = when (this) {
    PosisiSubtitle.RENDAH -> R.string.rm_pemutar_subtitle_posisi_rendah
    PosisiSubtitle.SEDANG -> R.string.rm_pemutar_subtitle_posisi_sedang
    PosisiSubtitle.TINGGI -> R.string.rm_pemutar_subtitle_posisi_tinggi
}

/** Angka kecepatan tanpa nol yang tidak perlu, misalnya 1, bukan 1.0. */
internal fun formatKecepatan(kecepatan: Float): String {
    val bulat = (kecepatan * 100).toInt() / 100f
    return if (bulat.toInt().toFloat() == bulat) bulat.toInt().toString() else bulat.toString()
}

/** Waktu dalam mm:ss atau h:mm:ss. */
internal fun keWaktu(milidetik: Long): String {
    val total = (milidetik.coerceAtLeast(0L)) / 1000
    val detik = total % 60
    val menit = (total / 60) % 60
    val jam = total / 3600
    return if (jam > 0) {
        "%d:%02d:%02d".format(jam, menit, detik)
    } else {
        "%02d:%02d".format(menit, detik)
    }
}
