package com.rout.app.runningman.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * Menandai bagian [teks] yang cocok dengan [kueri].
 *
 * Pencocokan mengabaikan besar-kecil huruf, tetapi teks yang ditampilkan tetap
 * berbentuk aslinya. Hanya kemunculan pertama yang ditandai, karena yang
 * disorot cuma judul pendek satu baris.
 */
internal fun sorot(teks: String, kueri: String, warna: Color): AnnotatedString {
    val jarum = kueri.trim()
    if (jarum.isEmpty()) return AnnotatedString(teks)

    val mulai = teks.indexOf(jarum, ignoreCase = true)
    if (mulai < 0) return AnnotatedString(teks)

    return buildAnnotatedString {
        append(teks.substring(0, mulai))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = warna)) {
            append(teks.substring(mulai, mulai + jarum.length))
        }
        append(teks.substring(mulai + jarum.length))
    }
}
