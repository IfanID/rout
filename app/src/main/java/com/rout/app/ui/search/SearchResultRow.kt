package com.rout.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.R

private val RowShape = RoundedCornerShape(12.dp)
private val MediaShape = RoundedCornerShape(8.dp)

/**
 * Satu baris hasil pencarian. Dipakai daftar campuran maupun popup satu
 * kelompok, supaya keduanya selalu terlihat sama.
 *
 * [wide] menaikkan ukuran gambar klip di layar lebar saja, karena pada
 * ukuran itu gambar kecil terbaca sebagai titik.
 */
@Composable
internal fun SearchResultRow(
    result: SearchResult,
    query: String,
    wide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, RowShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResultMedia(result = result, wide = wide)
        Spacer(Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            HighlightedText(
                text = result.title,
                query = query,
                color = colors.onSurface,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
            )
            if (result.description.isNotEmpty()) {
                HighlightedText(
                    text = result.description,
                    query = query,
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    maxLines = 2,
                )
            }
        }

        Spacer(Modifier.width(14.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Kotak di kiri baris. Klip memakai gambar 16:9; jenis lain memakai kotak
 * 44 dp berisi lambang, nomor episode, atau huruf pertama nama anggota.
 */
@Composable
private fun ResultMedia(result: SearchResult, wide: Boolean) {
    val colors = MaterialTheme.colorScheme

    val shape = if (result.type == ResultType.MEMBER) CircleShape else MediaShape
    val size = when (result.type) {
        ResultType.CLIP -> Modifier
            .width(if (wide) 112.dp else 88.dp)
            .aspectRatio(16f / 9f)

        else -> Modifier.size(44.dp)
    }

    Box(
        modifier = size
            .clip(shape)
            .background(colors.primary.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center,
    ) {
        when (result.type) {
            ResultType.PAGE -> Icon(
                painter = painterResource(R.drawable.ic_file_text),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )

            ResultType.CLIP -> Icon(
                painter = painterResource(R.drawable.ic_film),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )

            ResultType.MEMBER -> Badge(result.title.take(1).uppercase())
            ResultType.EPISODE -> Badge(result.badge.orEmpty())
        }
    }
}

@Composable
private fun Badge(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

/** Teks dengan bagian yang cocok dengan kueri ditandai latar aksen tipis. */
@Composable
private fun HighlightedText(
    text: String,
    query: String,
    color: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
) {
    val mark = SpanStyle(
        background = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
        color = MaterialTheme.colorScheme.primary,
    )

    val annotated = remember(text, query, mark) {
        buildAnnotatedString {
            splitHighlights(text, query).forEach { part ->
                if (part.match) {
                    withStyle(mark) { append(part.text) }
                } else {
                    append(part.text)
                }
            }
        }
    }

    Text(
        text = annotated,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}
