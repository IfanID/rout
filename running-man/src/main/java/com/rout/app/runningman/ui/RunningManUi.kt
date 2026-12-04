package com.rout.app.runningman.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.model.UrutanKlip
import com.rout.app.runningman.R

/** Urutan daftar klip, ikut dipakai beranda dan halaman klip. */
internal enum class RunningManSort(val labelRes: Int, val urutan: UrutanKlip) {
    TERBARU(R.string.rm_urutan_terbaru, UrutanKlip.TERBARU),
    TERLAMA(R.string.rm_urutan_terlama, UrutanKlip.TERLAMA),
    TERPOPULER(R.string.rm_urutan_terpopuler, UrutanKlip.TERPOPULER),
}

private val CardShape = RoundedCornerShape(12.dp)
private val PillShape = RoundedCornerShape(999.dp)

/** Lebar kotak media kecil: sampul episode Viu dan kotak bernomor penggantinya. */
internal val SampulLebar = 96.dp

/** Sudut kotak media kecil, sama untuk gambar sampul maupun kotak bernomor. */
internal val SampulBentuk = RoundedCornerShape(8.dp)

/** Permukaan kartu dasar: latar satu lapis di atas halaman, bergaris tipis. */
@Composable
internal fun RunningManCard(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .clip(CardShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, CardShape)
            .padding(padding),
        content = content,
    )
}

/** Label mikro di dalam kartu: 13 sp kapital, tanpa jarak bawah sendiri. */
@Composable
internal fun MicroLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        fontSize = 13.sp,
        lineHeight = 20.8.sp,
        letterSpacing = 0.08.em,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Pill penghitung bagian: ikon, angka tebal, lalu kalimatnya. */
@Composable
internal fun CountPill(
    iconRes: Int,
    count: String,
    suffix: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .clip(PillShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, PillShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = count,
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = suffix,
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Tanda kecil berlatar aksen tipis. Satu warna untuk semua keadaan, karena
 *  cyan adalah satu-satunya aksen yang dimiliki Rout. */
@Composable
internal fun Badge(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = text,
        modifier = modifier
            .clip(PillShape)
            .background(colors.primary.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        fontSize = 12.sp,
        lineHeight = 16.8.sp,
        fontWeight = FontWeight.Medium,
        color = colors.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Tanda mutu video. Warnanya netral, bukan aksen: ini daftar yang bisa
 *  diputar, bukan keadaan yang perlu diperhatikan. */
@Composable
internal fun QualityBadge(text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = text,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        fontSize = 10.sp,
        lineHeight = 14.sp,
        color = colors.onSurfaceVariant,
    )
}

/** Nomor episode sebagai pil monospace. Warnanya aksen cyan, sama seperti
 *  label: nomornya yang menandai baris, jadi dia yang boleh menonjol. */
@Composable
internal fun EpisodeNumberBadge(nomor: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = nomorTiga(nomor),
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        color = colors.primary,
    )
}

/** Tanda episode tontonan pertama: mark huruf R Rout berlatar aksen penuh,
 *  beda dari label biasa yang latarnya aksen tipis. */
@Composable
internal fun EpisodeRBadge(
    deskripsi: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val baca = if (deskripsi != null) {
        Modifier.semantics { contentDescription = deskripsi }
    } else {
        Modifier
    }

    Text(
        text = stringResource(R.string.rm_label_r_tanda),
        modifier = modifier
            .then(baca)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.primary)
            .padding(horizontal = 6.dp, vertical = 1.dp),
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        color = colors.onPrimary,
    )
}

/**
 * Penanda episode terakhir yang dibuka: satu pil berlatar aksen penuh berisi
 * mark huruf R lalu kata "Terakhir".
 *
 * Latar aksen penuh dipakai supaya teksnya tetap lolos kontras di kedua tema,
 * sama seperti lencana R "Awal Cerita". Bedanya, yang ini bertulisan: tanpa teks
 * pemakai bisa menyangkanya penanda Awal Cerita. Tulisannya pendek supaya muat
 * di baris, sedangkan keterangan lengkapnya cuma dibunyikan TalkBack.
 */
@Composable
internal fun EpisodeTerakhirBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val baca = stringResource(R.string.rm_terakhir_tonton)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.primary)
            .clearAndSetSemantics { contentDescription = baca }
            .padding(horizontal = 6.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.rm_label_r_tanda),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onPrimary,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.rm_terakhir),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = colors.onPrimary,
        )
    }
}

/** Tombol bergaris: aksi sekunder seperti "Lihat semua" dan "Buka di YouTube". */
@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    iconAtEnd: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.dp, colors.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconRes != null && !iconAtEnd) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
        )
        if (iconRes != null && iconAtEnd) {
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Tombol tutup di kepala panel: kotak visual 32 dp di dalam area sentuh 48 dp.
 * Dipakai panel label episode, sejalan dengan tombol tutup panel lain di app.
 */
@Composable
internal fun CloseBoxButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_x),
                contentDescription = stringResource(R.string.rm_label_tutup),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Kalimat pengganti saat sebuah daftar tidak memuat apa pun. */
@Composable
internal fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Tombol pill kecil, dipakai tautan seperti "Lihat semua". */
@Composable
internal fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    // Tingginya dipegang kotak, bukan teksnya: kalau teks yang dipaksa setinggi
    // 48 dp, barisnya menempel di atas dan labelnya terbaca miring ke atas.
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, PillShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp),
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/**
 * Kotak media 16:9 dengan satu ikon dan satu kalimat. Dipakai sebagai
 * pengganti jujur di tempat yang seharusnya berisi pemutar video.
 */
@Composable
internal fun MediaPlaceholder(
    label: String,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_play,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .clip(CardShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, CardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 24.dp),
                fontSize = 13.sp,
                lineHeight = 19.5.sp,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Kotak pengganti foto anggota: huruf pertama nama di dalam kotak bergaris. */
@Composable
internal fun PhotoMark(initial: String, size: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial.uppercase(),
            fontSize = (size.value / 2.4f).sp,
            lineHeight = (size.value / 2.4f).sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
        )
    }
}

/** Satu butir daftar keterangan: ikon sebaris, lalu kalimatnya. */
@Composable
internal fun MetaItem(iconRes: Int, text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 20.8.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Segmented control pengurutan klip: satu deret pilihan dalam satu permukaan. */
@Composable
internal fun SortTabs(
    selected: RunningManSort,
    onSelect: (RunningManSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .clip(PillShape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, PillShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RunningManSort.entries.forEach { opsi ->
            val active = opsi == selected
            // Sama seperti PillButton: tinggi 48 dp dipegang kotaknya supaya
            // labelnya duduk di tengah, bukan menempel di tepi atas.
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(PillShape)
                    .background(if (active) colors.primary.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(opsi) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(opsi.labelRes),
                    fontSize = 12.sp,
                    lineHeight = 16.8.sp,
                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                    color = if (active) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Deret tanda mutu, dipakai di baris episode dan halaman menonton.
 *
 * [adaSubtitle] menyisipkan lencana SUB di depan penanda mutu. Warnanya netral
 * seperti tanda mutu lain: ini metadata berkasnya, bukan keadaan yang perlu
 * diperhatikan.
 */
@Composable
internal fun QualityRow(
    resolusi: List<String>,
    adaSubtitle: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (adaSubtitle) QualityBadge(stringResource(R.string.rm_episode_lencana_sub))
        resolusi.forEach { QualityBadge(it) }
    }
}
