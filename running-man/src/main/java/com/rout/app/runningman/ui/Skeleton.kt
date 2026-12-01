package com.rout.app.runningman.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

// Kerangka memuat: bentuk konten yang muncul selagi datanya dibaca, jadi
// tinggi dan susunan layar tidak berubah saat isinya masuk. Warnanya memakai
// permukaan yang sama dengan kotak pengganti sampul, sehingga blok ini terbaca
// sebagai tempat yang belum terisi, bukan sebagai konten.
//
// Bloknya berdenyut untuk menandakan prosesnya masih berjalan. Denyut ini
// pengecualian sadar terhadap MOTION 1 di DESIGN.md, dan ia berhenti sendiri
// begitu pengguna mematikan animasi di setelan sistem.

private const val AlphaRedup = 0.55f
private const val DenyutMs = 1300

private val BentukGaris = RoundedCornerShape(6.dp)
private val BentukKartu = RoundedCornerShape(12.dp)

private val LocalAlphaSkeleton = staticCompositionLocalOf { 1f }

/**
 * Pembungkus denyut untuk seluruh kerangka dalam cakupannya.
 *
 * Satu denyut dipakai bersama semua blok di dalamnya, bukan satu animasi per
 * blok, supaya seluruh kerangka berdenyut serempak.
 */
@Composable
internal fun KerangkaSkeleton(content: @Composable () -> Unit) {
    // Saat animasi dimatikan sistem, bloknya tampil diam pada alpha penuh.
    val hidup = remember { ValueAnimator.areAnimatorsEnabled() }

    val alpha = if (hidup) {
        val denyut = rememberInfiniteTransition(label = "skeleton")
        denyut.animateFloat(
            initialValue = AlphaRedup,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(DenyutMs, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "denyut",
        ).value
    } else {
        1f
    }

    CompositionLocalProvider(LocalAlphaSkeleton provides alpha) { content() }
}

/**
 * Satu blok kerangka. Bentuknya diserahkan pemanggil supaya bisa mengikuti
 * bentuk elemen yang digantikannya.
 *
 * Bloknya dikeluarkan dari pembacaan pembaca layar: yang perlu didengar cuma
 * satu kalimat memuat di kontainernya, bukan belasan kotak kosong.
 */
@Composable
internal fun SkeletonBlok(
    modifier: Modifier = Modifier,
    bentuk: Shape = BentukGaris,
    warna: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    Box(
        modifier = modifier
            .alpha(LocalAlphaSkeleton.current)
            .clip(bentuk)
            .background(warna)
            .clearAndSetSemantics {},
    )
}

/**
 * Kerangka satu baris daftar: kartu, sampul 16:9, dan dua garis teks.
 *
 * Ukurannya mengikuti satu baris klip di daftar klip dan satu baris episode
 * Viu, jadi barisnya tidak berubah tinggi saat teks aslinya masuk.
 */
@Composable
internal fun SkeletonBaris(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BentukKartu)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, BentukKartu)
            .padding(10.dp)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBlok(
            modifier = Modifier
                .width(96.dp)
                .aspectRatio(16f / 9f),
            bentuk = SampulBentuk,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            SkeletonBlok(Modifier.fillMaxWidth(0.72f).height(12.dp))
            Spacer(Modifier.height(8.dp))
            SkeletonBlok(Modifier.fillMaxWidth(0.45f).height(10.dp))
        }
    }
}
