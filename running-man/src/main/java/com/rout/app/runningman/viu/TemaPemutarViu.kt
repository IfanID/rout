package com.rout.app.runningman.viu

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Layar menonton selalu gelap, tidak ikut mode terang HP: videonya berjalan di
// atas latar hitam, dan teks tema terang akan hilang di sana. Nilai-nilainya
// ditulis tetap di sini, bukan dibaca dari skema tema aplikasi.
internal val LayarHitam = Color.Black
internal val TeksLayar = Color.White
internal val TeksLayarRedup = Color(0xFFB7C1CC)
// Cyan murni, bukan `colorScheme.primary` tema terang: di sana aksen digelapkan
// supaya terbaca di atas putih, dan di sini justru tenggelam di atas hitam.
internal val AksenLayar = Color(0xFF00FFFF)
// Garis tepi tombol harus terbaca sebagai batas kontrol: 3,85:1 di atas hitam,
// di atas ambang 3:1 untuk elemen non-teks. Warnanya sengaja tetap redup.
internal val GarisLayar = Color(0xFF5C6B7D)

/**
 * Skema gelap pemutar.
 *
 * Nilai paletnya sama dengan tema aplikasi di `DESIGN.md`. Disalin ke sini
 * karena layar menonton dibuka sebagai activity sendiri dan tidak mewarisi tema
 * aplikasi, sedangkan modul ini tidak bisa memakai tema privat modul `:app`.
 * Skema ini yang membuat komponen bersama (kartu, tombol, label, sampul) tampil
 * benar di atas latar hitam.
 */
private val SkemaPemutarViu = darkColorScheme(
    primary = AksenLayar,
    onPrimary = Color(0xFF062B33),
    secondaryContainer = Color(0xFF14233A),
    onSecondaryContainer = Color(0xFFF4F7FB),
    background = LayarHitam,
    onBackground = TeksLayar,
    surface = LayarHitam,
    onSurface = TeksLayar,
    surfaceVariant = Color(0xFF0D1524),
    onSurfaceVariant = Color(0xFF8FA0B5),
    surfaceContainer = Color(0xFF14233A),
    surfaceContainerHigh = Color(0xFF22344F),
    // Garis tepi kontrol (tombol dan kotak nomor) memakai warna bilah pemutar
    // yang terbaca 3,85:1 di atas hitam, bukan `ridge terang` bawaan tema yang
    // hanya 2,16:1. Pemetaan palet lain tetap sama dengan tema aplikasi.
    outline = GarisLayar,
    outlineVariant = Color(0xFF22344F),
    error = Color(0xFFFF7A6E),
    onError = Color(0xFF0A1220),
)

/** Membungkus layar menonton dengan skema gelap pemutar. */
@Composable
internal fun TemaPemutarViu(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SkemaPemutarViu, content = content)
}
