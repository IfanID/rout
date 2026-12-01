package com.rout.app.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mark satu opsi slot: ikon atau satu huruf, di dalam kotak yang ukurannya
 * sama apa pun isinya.
 *
 * Kotak tetap inilah yang membuat ikon dan huruf duduk di posisi yang sama,
 * baik di pemicu Pengaturan maupun di kartu pilihan. Nama opsi diucapkan oleh
 * teks di sebelah mark, jadi mark sendiri tidak diumumkan.
 */
@Composable
internal fun SlotMark(
    option: SlotOption,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (option.icon != null) {
            Icon(
                painter = painterResource(option.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size),
            )
        } else {
            // Tinggi huruf mengikuti tinggi kotaknya, sama seperti mark di
            // navbar, supaya huruf dan ikon tidak berbeda besar.
            val letterSize = with(LocalDensity.current) { size.toSp() }
            Text(
                text = option.letter.orEmpty(),
                modifier = Modifier.clearAndSetSemantics {},
                color = tint,
                fontSize = letterSize,
                lineHeight = letterSize,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
