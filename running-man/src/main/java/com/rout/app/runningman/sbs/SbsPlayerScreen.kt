package com.rout.app.runningman.sbs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.data.runningman.sbs.vod.HalamanSbs
import com.rout.app.data.runningman.sbs.vod.HasilAliranSbs
import com.rout.app.data.runningman.sbs.vod.SbsVodRepositori
import com.rout.app.player.LayarPemutar
import com.rout.app.player.MesinMedia
import com.rout.app.player.MutuMedia
import com.rout.app.player.PilihBerkasSubtitle
import com.rout.app.player.R as RPemutar
import com.rout.app.player.SumberMedia
import com.rout.app.player.SubtitleMedia
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.bukaTautan
import com.rout.app.runningman.ui.tanggalPendek
import kotlinx.coroutines.delay

private val BentukPemutarSbs = RoundedCornerShape(12.dp)

// Jumlah episode lain yang ditampilkan di bawah pemutar. Satu layar lebih dari
// cukup; daftar yang lebih panjang hanya mengulang arsip yang sudah ada di
// halaman daftarnya.
private const val JumlahEpisodeLain = 8

/**
 * Layar menonton satu episode arsip SBS.
 *
 * Sama seperti halaman menonton abyss: kerangka Rout tetap dipakai, pemutarnya
 * duduk di kotak 16:9 yang tidak ikut bergulir, dan daftar episode lain ada di
 * bawahnya. Berkasnya dibaca Rout sendiri lewat pemutar Media3, dengan perujuk
 * yang dibawa hasil pembacaan aliran SBS.
 *
 * [mdaId] dibawa dari halaman daftar lewat keadaan rute, jadi layar ini tidak
 * perlu tahu nomor episode mana yang dipilih: satu episode bisa punya beberapa
 * entri di arsip, dan id itulah yang memisahkannya.
 */
@Composable
internal fun SbsPlayerScreen(
    repositori: SbsVodRepositori,
    daftar: List<EpisodeSbs>,
    mdaId: String,
    onClose: () -> Unit,
    onPindah: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var idDipilih by remember { mutableStateOf(mdaId) }
    val diputar = daftar.firstOrNull { it.mdaId == idDipilih }

    if (diputar == null) {
        // Id yang tidak ada di daftar berarti keadaan rute dipulihkan tanpa
        // daftarnya ikut kembali; kembali ke halaman daftar lebih baik daripada
        // menahan pemakai di layar yang tidak punya apa-apa.
        LaunchedEffect(idDipilih) { onClose() }
        return
    }

    IsiTontonSbs(
        repositori = repositori,
        daftar = daftar,
        diputar = diputar,
        onClose = onClose,
        // Pindah episode di dalam pemutar ikut diberitahukan ke pemanggil,
        // supaya kembali ke daftar mendarat di episode yang terakhir ditonton,
        // bukan di episode yang pertama dibuka dari daftar.
        onPilih = { id ->
            idDipilih = id
            onPindah(id)
        },
        modifier = modifier,
    )
}

/** Isi halaman menonton SBS setelah episode yang dipilih diketahui. */
@Composable
private fun IsiTontonSbs(
    repositori: SbsVodRepositori,
    daftar: List<EpisodeSbs>,
    diputar: EpisodeSbs,
    onClose: () -> Unit,
    onPilih: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Tetangganya diambil dari urutan arsip yang sudah tersusun di halaman daftar
    // (nomor terbaru dulu), bukan dari nomornya. Episode khusus memakai ulang
    // nomor kecil, jadi "nomor lebih kecil" tidak selalu berarti episode yang
    // lebih lama: episode khusus 2022 bernomor 1, sedangkan episode 2010 yang
    // bernomor 1 juga ada.
    val posisi = daftar.indexOfFirst { it.mdaId == diputar.mdaId }
    val sesudah = if (posisi > 0) daftar[posisi - 1] else null
    val sebelum = if (posisi in 0 until daftar.lastIndex) daftar[posisi + 1] else null
    val lain = daftar.filter { it.mdaId != diputar.mdaId }.take(JumlahEpisodeLain)

    val konteks = LocalContext.current

    // Aliran dibaca di sini, bukan di dalam kotak pemutar, supaya keterangan
    // pratinjau bisa dipasang di bawah kotak yang tinggi itu terisi penuh.
    var memuat by remember(diputar.mdaId) { mutableStateOf(true) }
    var hasil by remember(diputar.mdaId) { mutableStateOf<HasilAliranSbs?>(null) }
    // Menaikkan angka ini meminta ulang aliran dari tombol coba lagi, supaya
    // alamat yang mungkin sudah kedaluwarsa tidak dipakai lagi.
    var percobaan by remember(diputar.mdaId) { mutableIntStateOf(0) }

    LaunchedEffect(diputar.mdaId, percobaan) {
        memuat = true
        hasil = repositori.aliran(diputar.mdaId)
        memuat = false
    }

    // Jawaban detail yang menentukan, bukan penanda `free` yang dibawa daftar.
    val pratinjau = (hasil as? HasilAliranSbs.Siap)?.pratinjau == true

    RunningManPage(
        modifier = modifier,
        tetap = {
            BackRow(stringResource(R.string.rm_sbs_kembali), onClose)
            PageTitle(labelSbs(diputar))
            PageSub(stringResource(R.string.rm_sbs_tonton_sub))

            Spacer(Modifier.height(24.dp))
            // Kotak 16:9 yang tetap, di luar area bergulir, sama seperti halaman
            // menonton abyss dan Viu. Tingginya mengikuti ruang yang tersisa
            // supaya di layar pendek pemutar ikut menyusut.
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val rasio = 16f / 9f
                val tinggi = minOf(maxWidth / rasio, maxHeight)
                Box(
                    modifier = Modifier
                        .width(tinggi * rasio)
                        .height(tinggi)
                        .clip(BentukPemutarSbs)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    KotakPemutarSbs(
                        episode = diputar,
                        memuat = memuat,
                        sekarang = hasil,
                        onCobaLagi = { percobaan++ },
                        onKembali = onClose,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        },
    ) {
        Spacer(Modifier.height(16.dp))
        if (pratinjau) {
            KeteranganPratinjau(onBukaSbs = { bukaTautan(konteks, HalamanSbs) })
            Spacer(Modifier.height(12.dp))
        }
        InfoDiputarSbs(diputar)

        if (sebelum != null || sesudah != null) {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (sebelum != null) {
                    SecondaryButton(
                        text = labelSbs(sebelum),
                        onClick = { onPilih(sebelum.mdaId) },
                        iconRes = R.drawable.ic_arrow_left,
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (sesudah != null) {
                    SecondaryButton(
                        text = labelSbs(sesudah),
                        onClick = { onPilih(sesudah.mdaId) },
                        iconRes = R.drawable.ic_arrow_right,
                        iconAtEnd = true,
                    )
                }
            }
        }

        if (lain.isNotEmpty()) {
            SectionHeading(stringResource(R.string.rm_sbs_episode_lain))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lain.forEach { satu ->
                    SbsRow(
                        episode = satu,
                        kueri = "",
                        onOpen = { onPilih(satu.mdaId) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Pemutar satu episode SBS: aliran HLS-nya dibaca Rout sendiri lewat Media3.
 *
 * Aliran dibaca lebih dulu di [IsiTontonSbs] untuk membentuk daftar mutu dan
 * perujuknya, sedangkan kotak ini cuma menampilkan hasilnya; keterangan
 * pratinjau perlu duduk di luar kotak yang terisi penuh itu. Selama pembacaan
 * kotaknya menampilkan penanda muat. SBS kadang mengenal episodenya tetapi
 * menolaknya (`service_yn` bukan `Y`), dan itu ditampilkan apa adanya sebagai
 * keterangan, bukan disamarkan jadi kegagalan jaringan.
 */
@Composable
private fun KotakPemutarSbs(
    episode: EpisodeSbs,
    memuat: Boolean,
    sekarang: HasilAliranSbs?,
    onCobaLagi: () -> Unit,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current
    val judul = labelSbs(episode)

    when {
        memuat -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }

        sekarang is HasilAliranSbs.Siap -> {
            val pemutar = remember(episode.mdaId, sekarang) {
                MesinMedia(
                    konteks = konteks,
                    sumber = SumberMedia(
                        mutu = sekarang.mutu.map { MutuMedia(label = it.label, url = it.url) },
                        referer = sekarang.referer,
                    ),
                    judul = judul,
                    kunciPosisi = "sbs-${episode.mdaId}",
                )
            }
            // Berkas subtitle pilihan pemakai dipasang ke episode yang sedang
            // dibuka, dan hasilnya diberitahukan sebentar.
            var pesanSubtitle by remember(episode.mdaId) { mutableStateOf<String?>(null) }
            val pemilihSubtitle = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { berkas ->
                if (berkas == null) return@rememberLauncherForActivityResult
                val dipilih = PilihBerkasSubtitle.dari(konteks.contentResolver, berkas)
                pesanSubtitle = if (dipilih == null) {
                    konteks.getString(RPemutar.string.rm_pemutar_subtitle_tak_dikenal)
                } else {
                    pemutar.gantiSubtitle(
                        listOf(
                            SubtitleMedia(
                                bahasa = dipilih.nama,
                                url = berkas.toString(),
                                jenis = dipilih.jenis,
                            ),
                        ),
                    )
                    konteks.getString(RPemutar.string.rm_pemutar_subtitle_dipasang, dipilih.nama)
                }
            }
            LaunchedEffect(pesanSubtitle) {
                if (pesanSubtitle != null) {
                    delay(3_000)
                    pesanSubtitle = null
                }
            }
            LayarPemutar(
                pemutar = pemutar,
                onKembali = onKembali,
                // SBS tidak punya cadangan WebView di dalam Rout, jadi tombol
                // cadangannya membuka arsip resmi SBS di peramban.
                onCadangan = { bukaTautan(konteks, HalamanSbs) },
                teksCadangan = stringResource(R.string.rm_sbs_buka),
                modifier = modifier,
                pesan = pesanSubtitle,
                // Penyaringnya luas karena jenis yang dilaporkan pengelola berkas
                // beragam; berkas yang salah pilih tetap ditolak setelah dipilih,
                // dari ekstensi namanya.
                onPilihBerkasSubtitle = {
                    pemilihSubtitle.launch(
                        arrayOf("text/*", "application/x-subrip", "application/octet-stream"),
                    )
                },
            )
        }

        else -> GagalSbs(
            takTersedia = sekarang is HasilAliranSbs.TakTersedia,
            onCobaLagi = onCobaLagi,
            onBukaSbs = { bukaTautan(konteks, HalamanSbs) },
            modifier = modifier,
        )
    }
}

/**
 * Keadaan aliran yang tidak bisa dipakai: SBS menolak episode ini, atau
 * permintaannya tidak terjawab.
 *
 * Kalimatnya dibedakan karena penyebabnya beda: penolakan SBS tidak akan
 * membaik dengan mencoba lagi, sedangkan kegagalan jaringan bisa.
 */
@Composable
private fun GagalSbs(
    takTersedia: Boolean,
    onCobaLagi: () -> Unit,
    onBukaSbs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(
                if (takTersedia) R.string.rm_sbs_tak_tersedia else R.string.rm_sbs_gagal_putar,
            ),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        SecondaryButton(text = stringResource(R.string.rm_cobaLagi), onClick = onCobaLagi)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(
            text = stringResource(R.string.rm_sbs_buka),
            onClick = onBukaSbs,
            iconRes = R.drawable.ic_external_link,
        )
    }
}

/**
 * Keterangan satu episode yang cuma tersedia sebagai cuplikan.
 *
 * SBS memang menandai episode itu berbayar di daftarnya, tapi penandanya bisa
 * keliru; kalimat di sini muncul dari jawaban detail saat episodenya dibuka,
 * jadi keadaannya tidak pernah disamarkan. Tombolnya membuka arsip resmi SBS,
 * sebab episode penuhnya hanya bisa ditonton di sana.
 */
@Composable
private fun KeteranganPratinjau(onBukaSbs: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.rm_sbs_pratinjau_info),
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
            color = colors.onSurface,
        )
        SecondaryButton(
            text = stringResource(R.string.rm_sbs_buka),
            onClick = onBukaSbs,
            iconRes = R.drawable.ic_external_link,
        )
    }
}

/** Kartu keterangan episode yang sedang diputar: nomor, judul, dan tanggalnya. */
@Composable
private fun InfoDiputarSbs(episode: EpisodeSbs) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val numberShape = RoundedCornerShape(8.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .aspectRatio(16f / 9f)
                .clip(numberShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outline, numberShape),
            contentAlignment = Alignment.Center,
        ) {
            // Episode khusus ditulis "Spesial"; tulisannya dikecilkan satu
            // tingkat supaya tetap muat di kotak selebar 52 dp.
            Text(
                text = nomorSbs(episode),
                fontSize = if (episode.spesial) 10.sp else 15.sp,
                lineHeight = if (episode.spesial) 10.sp else 15.sp,
                color = colors.primary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            MicroLabel(stringResource(R.string.rm_tonton_sedang))
            if (episode.judul.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = episode.judul,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val tanggal = episode.tanggal
            if (tanggal != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tanggalPendek(tanggal),
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
