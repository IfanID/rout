package com.rout.app.runningman.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.model.Anggota
import com.rout.app.data.runningman.model.IsiRunningMan
import java.time.LocalDate
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.Badge
import com.rout.app.runningman.ui.FotoAnggota
import com.rout.app.runningman.ui.MetaItem
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.RunningManCard
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.tanggalPanjang

// Di bawah empat baris karier, daftarnya dibuka lebih dulu: menutupnya cuma
// menambah satu ketukan tanpa menghemat ruang yang berarti.
private const val BatasKarier = 4

/** Halaman info acara: identitas, ringkasan, anggota, dan statistik. */
@Composable
internal fun DetailPage(
    isi: IsiRunningMan,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RunningManPage(modifier) {
        BackRow(stringResource(R.string.rm_kembali_index), onBack)

        Spacer(Modifier.height(16.dp))
        AcaraCard()

        SectionHeading(stringResource(R.string.rm_info_bagian_tentang))
        RunningManCard(padding = 24.dp) {
            isi.tentang.forEachIndexed { indeks, paragraf ->
                if (indeks > 0) Spacer(Modifier.height(8.dp))
                Text(
                    text = paragraf,
                    fontSize = 15.sp,
                    lineHeight = 25.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionHeading(stringResource(R.string.rm_info_bagian_anggota))
        AnggotaAktif(isi.anggota)
        AnggotaKeluar(isi.anggota)
        Text(
            text = stringResource(R.string.rm_info_anggota_bawah),
            modifier = Modifier.padding(top = 12.dp),
            fontSize = 12.sp,
            lineHeight = 19.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionHeading(stringResource(R.string.rm_info_bagian_statistik))
        StatistikGrid(isi.acara.episodeTercetak, isi.anggota)
    }
}

/** Kartu identitas acara: mark huruf, nama, asal, jenis, dan keterangannya. */
@Composable
private fun AcaraCard() {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val markShape = RoundedCornerShape(12.dp)

    RunningManCard(padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(markShape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, markShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "R",
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rm_judul),
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.rm_info_nama_asli),
                    fontSize = 15.sp,
                    lineHeight = 22.5.sp,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.rm_info_jenis),
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Badge(stringResource(R.string.rm_info_status))
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MetaItem(R.drawable.ic_tv, stringResource(R.string.rm_info_meta_jaringan))
            MetaItem(R.drawable.ic_calendar_days, stringResource(R.string.rm_info_meta_mulai))
        }
        Spacer(Modifier.height(8.dp))
        MetaItem(R.drawable.ic_clock, stringResource(R.string.rm_info_meta_durasi))
    }
}

@Composable
private fun AnggotaAktif(anggota: List<Anggota>) {
    val aktif = anggota.filter { it.aktif }
    if (aktif.isEmpty()) return
    AnggotaKelompok(
        judul = stringResource(R.string.rm_info_kelompok_aktif),
        daftar = aktif,
    )
}

@Composable
private fun AnggotaKeluar(anggota: List<Anggota>) {
    val keluar = anggota.filter { !it.aktif }
    if (keluar.isEmpty()) return
    AnggotaKelompok(
        judul = stringResource(R.string.rm_info_kelompok_keluar),
        daftar = keluar,
    )
}

@Composable
private fun AnggotaKelompok(judul: String, daftar: List<Anggota>) {
    if (daftar.isEmpty()) return
    Text(
        text = judul,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
        fontSize = 16.sp,
        lineHeight = 20.8.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
    daftar.forEach { AnggotaRow(it) }
}

@Composable
private fun AnggotaRow(anggota: Anggota) {
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        Row(
            modifier = Modifier.padding(vertical = 18.dp),
            verticalAlignment = Alignment.Top,
        ) {
            FotoAnggota(anggota)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = anggota.latin,
                    fontSize = 16.sp,
                    lineHeight = 20.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = anggota.hangul,
                    fontSize = 13.sp,
                    lineHeight = 18.2.sp,
                    color = colors.onSurfaceVariant,
                )
                val keluar = anggota.keluar
                if (!anggota.aktif && keluar != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_log_out),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.rm_info_keluar,
                                teksKeluar(keluar),
                            ),
                            fontSize = 13.sp,
                            lineHeight = 18.2.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                val sapaan = anggota.sapaan
                if (!sapaan.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            painter = painterResource(R.drawable.ic_quote),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = sapaan,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                    }
                }

                if (anggota.deskripsi.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    anggota.deskripsi.forEach { baris ->
                        Text(
                            text = baris,
                            modifier = Modifier.padding(bottom = 4.dp),
                            fontSize = 14.sp,
                            lineHeight = 23.8.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                Karier(anggota.karier)

                val kredit = anggota.kredit
                if (!kredit.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.rm_info_foto, kredit),
                        fontSize = 12.sp,
                        lineHeight = 19.2.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Tanggal keluar yang cuma tahunnya ("2011") ditampilkan apa adanya; tanggal
 * penuh ("2021-04-27") dibaca jadi "27 April 2021".
 */
private fun teksKeluar(keluar: String): String {
    val tanggal = runCatching { LocalDate.parse(keluar) }.getOrNull() ?: return keluar
    return tanggalPanjang(tanggal)
}

/** Daftar karier yang bisa dibuka-tutup, dipisah garis dari isi di atasnya. */
@Composable
private fun Karier(baris: List<String>) {
    if (baris.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    var terbuka by rememberSaveable { mutableStateOf(baris.size <= BatasKarier) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { terbuka = !terbuka }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MicroLabel(stringResource(R.string.rm_info_karier))
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(14.dp)
                    .rotate(if (terbuka) 180f else 0f),
            )
        }
        if (terbuka) {
            Column(Modifier.padding(bottom = 4.dp)) {
                baris.forEach { satu ->
                    Text(
                        text = satu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 4.dp),
                        fontSize = 13.sp,
                        lineHeight = 20.8.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Kotak statistik: dua kolom, tingginya disamakan per baris. */
@Composable
private fun StatistikGrid(episodeTercetak: Int, anggota: List<Anggota>) {
    AngkaStatistik(episodeTercetak, anggota).chunked(2).forEach { pasangan ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pasangan.forEach { satu ->
                KotakStatistik(
                    ikon = satu.ikon,
                    nilai = satu.nilai,
                    label = satu.label,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            if (pasangan.size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AngkaStatistik(episodeTercetak: Int, anggota: List<Anggota>): List<Statistik> {
    val tetap = anggota.count { it.aktif }
    val keluar = anggota.count { !it.aktif }
    return listOf(
        Statistik(
            ikon = R.drawable.ic_tv,
            nilai = episodeTercetak.toString(),
            label = stringResource(R.string.rm_info_stat_episode),
        ),
        Statistik(
            ikon = R.drawable.ic_users,
            nilai = tetap.toString(),
            label = stringResource(R.string.rm_info_stat_anggota),
        ),
        Statistik(
            ikon = R.drawable.ic_user_minus,
            nilai = keluar.toString(),
            label = stringResource(R.string.rm_info_stat_keluar),
        ),
        Statistik(
            ikon = R.drawable.ic_calendar_days,
            nilai = stringResource(R.string.rm_info_stat_hari_nilai),
            label = stringResource(R.string.rm_info_stat_hari),
        ),
    )
}

private data class Statistik(val ikon: Int, val nilai: String, val label: String)

@Composable
private fun KotakStatistik(ikon: Int, nilai: String, label: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Icon(
            painter = painterResource(ikon),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = nilai,
            fontSize = 24.sp,
            lineHeight = 28.8.sp,
            color = colors.primary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            lineHeight = 18.2.sp,
            color = colors.onSurfaceVariant,
        )
    }
}
