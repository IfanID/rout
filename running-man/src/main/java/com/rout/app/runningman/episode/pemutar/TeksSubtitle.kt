package com.rout.app.runningman.episode.pemutar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.GayaHurufSubtitle
import com.rout.app.data.runningman.GayaSubtitle
import com.rout.app.data.runningman.HurufSubtitle
import com.rout.app.data.runningman.TepiSubtitle

/**
 * Menggambar satu teks subtitle sesuai gaya pemakai.
 *
 * Dipakai bersama oleh pratinjau di panel setelan dan oleh subtitle yang
 * tampil di atas video, supaya warna, latar, tepi, dan huruf yang terlihat di
 * panel sama dengan yang tampil saat menonton. Ukurannya berbeda: pratinjau
 * memakai ukuran tetap sebesar panel, sedangkan di video ukurannya mengikuti
 * tinggi permukaan gambar. Latar digambar sebagai kotak yang mengikuti panjang
 * teks. Tepi garis digambar dengan menindih huruf bergaris di bawah huruf
 * isian, sehingga ketebalannya bisa diatur, hal yang tidak bisa dilakukan
 * penggambar bawaan Media3.
 */
@Composable
internal fun TeksSubtitleBergaya(
    gaya: GayaSubtitle,
    teks: String,
    ukuranTeks: TextUnit,
    modifier: Modifier = Modifier,
) {
    val keluarga = when (gaya.huruf) {
        HurufSubtitle.BAWAAN -> FontFamily.Default
        HurufSubtitle.SANS -> FontFamily.SansSerif
        HurufSubtitle.SERIF -> FontFamily.Serif
        HurufSubtitle.MONO -> FontFamily.Monospace
    }
    val tebal = gaya.gayaHuruf == GayaHurufSubtitle.TEBAL ||
        gaya.gayaHuruf == GayaHurufSubtitle.TEBAL_MIRING
    val miring = gaya.gayaHuruf == GayaHurufSubtitle.MIRING ||
        gaya.gayaHuruf == GayaHurufSubtitle.TEBAL_MIRING
    val warnaTepi = Color(gaya.warnaTepi.warnaArgb)
    val dasar = TextStyle(
        fontFamily = keluarga,
        fontSize = ukuranTeks,
        fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (miring) FontStyle.Italic else FontStyle.Normal,
        color = Color(gaya.warna.warnaArgb),
        textAlign = TextAlign.Center,
    )
    val lebarTepi = with(LocalDensity.current) { ukuranTeks.toPx() * gaya.tebalTepi }
    Box(
        modifier = modifier
            .background(Color(gaya.latar.warnaArgb))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        when (gaya.tepi) {
            TepiSubtitle.GARIS -> Box(contentAlignment = Alignment.Center) {
                Text(
                    text = teks,
                    style = dasar.copy(color = warnaTepi, drawStyle = Stroke(width = lebarTepi)),
                )
                Text(text = teks, style = dasar)
            }

            TepiSubtitle.BAYANGAN -> Text(
                text = teks,
                style = dasar.copy(
                    shadow = Shadow(warnaTepi, Offset(lebarTepi, lebarTepi), lebarTepi * 2f),
                ),
            )

            TepiSubtitle.TIDAK_ADA -> Text(text = teks, style = dasar)
        }
    }
}
