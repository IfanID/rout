package com.rout.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palet dari DESIGN.md, diwarisi keluarga Rout. Dynamic color tidak dipakai
// karena cyan adalah identitas, bukan mengikuti wallpaper.
private val LautDalam = Color(0xFF0A1220)
private val Foam = Color(0xFFF4F7FB)
private val Muted = Color(0xFF8FA0B5)
private val Cyan = Color(0xFF00FFFF)
private val CyanGelap = Color(0xFF006B7B)
private val TeksAksen = Color(0xFF062B33)
private val Hull = Color(0xFF14233A)
private val Ridge = Color(0xFF22344F)

// Satu lapis di atas ridge: dipakai border panel dan garis yang berdiri di
// atas permukaan ridge, karena ridge di atas ridge tidak terlihat.
private val RidgeTerang = Color(0xFF304564)
private val Pit = Color(0xFF0D1524)
private val Coral = Color(0xFFFF7A6E)

private val darkScheme = darkColorScheme(
    primary = Cyan,
    onPrimary = TeksAksen,
    secondaryContainer = Hull,
    onSecondaryContainer = Foam,
    background = LautDalam,
    onBackground = Foam,
    surface = LautDalam,
    onSurface = Foam,
    surfaceVariant = Pit,
    onSurfaceVariant = Muted,
    surfaceContainer = Hull,
    surfaceContainerHigh = Ridge,
    outline = RidgeTerang,
    outlineVariant = Ridge,
    error = Coral,
    onError = LautDalam,
)

// Cyan digelapkan agar teks aksen tetap lolos kontras di atas latar terang.
private val lightScheme = lightColorScheme(
    primary = CyanGelap,
    onPrimary = Foam,
    secondaryContainer = Color(0xFFE4EAF2),
    onSecondaryContainer = LautDalam,
    background = Foam,
    onBackground = LautDalam,
    surface = Foam,
    onSurface = LautDalam,
    surfaceVariant = Color(0xFFE4EAF2),
    onSurfaceVariant = Color(0xFF4A5A6B),
    surfaceContainer = Color(0xFFEDF1F7),
    surfaceContainerHigh = Color(0xFFE4EAF2),
    outline = Color(0xFFC3CDDA),
    outlineVariant = Color(0xFFD8E0EA),
    error = Color(0xFFB3261E),
    onError = Foam,
)

/** Tema aplikasi: mengikuti mode sistem, tanpa dynamic color. */
@Composable
fun Theme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        content = content,
    )
}
