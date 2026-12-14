package com.rout.app.runningman.episode

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.abyss.AbyssRepositori
import com.rout.app.data.runningman.abyss.RefererAbyss
import com.rout.app.data.runningman.abyss.sampulAbyss
import com.rout.app.data.runningman.label.LabelRepositori
import com.rout.app.data.runningman.model.Episode
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.Badge
import com.rout.app.runningman.ui.CloseBoxButton
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.EpisodeNumberBadge
import com.rout.app.runningman.ui.EpisodeRBadge
import com.rout.app.runningman.ui.EpisodeTerakhirBadge
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.KotakCari
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.QualityRow
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SampulBentuk
import com.rout.app.runningman.ui.SampulJaringan
import com.rout.app.runningman.ui.SampulLebar
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.nomorTiga
import com.rout.app.runningman.ui.pesanGagal
import com.rout.app.runningman.ui.rincianGagal
import com.rout.app.runningman.ui.tanggalPendek
import kotlinx.coroutines.launch

private val SheetMaxWidth = 544.dp
private val SheetShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

/** Halaman daftar episode: rekap, catatan subtitle, dan barisnya. */
@Composable
internal fun EpisodePage(
    repositori: AbyssRepositori,
    repositoriLabel: LabelRepositori,
    scrollState: ScrollState,
    onBack: () -> Unit,
    onOpenEpisode: (Int) -> Unit,
    terakhir: Int? = null,
    modifier: Modifier = Modifier,
) {
    // Daftar episodenya datang dari abyss.to dan baru dibaca saat halaman ini
    // dibuka. Beranda Running Man tidak ikut menunggu unduhan itu.
    AbyssGate(
        repositori = repositori,
        modifier = modifier,
        tampilMemuat = { m ->
            IsiMemuat(
                pesan = stringResource(R.string.rm_episode_memuat),
                modifier = m,
                kerangka = { KerangkaEpisode() },
            )
        },
        tampilGagal = { sebab, cobaLagi, m ->
            IsiGagal(
                pesan = pesanGagal(sebab, stringResource(R.string.rm_episode_gagal)),
                onCobaLagi = cobaLagi,
                modifier = m,
                detail = rincianGagal(sebab),
            )
        },
    ) { daftar ->
        IsiEpisode(
            daftar = daftar,
            repositoriLabel = repositoriLabel,
            terakhir = terakhir,
            scrollState = scrollState,
            onBack = onBack,
            onOpenEpisode = onOpenEpisode,
        )
    }
}

/** Isi halaman setelah daftarnya siap. */
@Composable
private fun IsiEpisode(
    daftar: List<Episode>,
    repositoriLabel: LabelRepositori,
    terakhir: Int?,
    scrollState: ScrollState,
    onBack: () -> Unit,
    onOpenEpisode: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var labelTersedia by remember { mutableStateOf<List<String>>(emptyList()) }
    var labelTerpakai by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var nomorR by remember { mutableStateOf<Int?>(null) }
    var pilihUntuk by rememberSaveable { mutableStateOf<Int?>(null) }

    // Kata kunci sementara: hilang saat halaman ditinggalkan, sama seperti
    // pencarian di halaman Episode by.viu.
    var kueri by rememberSaveable { mutableStateOf("") }
    val jarum = kueri.trim()
    val mencari = jarum.isNotEmpty()
    val cocok = remember(daftar, jarum) { saringEpisode(daftar, jarum) }

    // Tiga nama bawaan ditulis ke basis data sekali, saat halaman pertama
    // dibuka. Nama yang sudah ada dibiarkan, jadi label buatan pemakai tidak
    // pernah tertimpa.
    val bawaan = listOf(
        stringResource(R.string.rm_label_bawaan_favorit),
        stringResource(R.string.rm_label_bawaan_belum),
        stringResource(R.string.rm_label_bawaan_sudah),
    )

    LaunchedEffect(repositoriLabel) {
        repositoriLabel.pastikanBawaan(bawaan)
        labelTersedia = repositoriLabel.labelTersedia()
        labelTerpakai = repositoriLabel.labelEpisode()
        nomorR = repositoriLabel.labelR()
    }

    RunningManPage(
        backToTop = true,
        scrollState = scrollState,
        bar = { side ->
            KotakCari(
                status = if (mencari) {
                    stringResource(R.string.rm_cari_hasil, cocok.size)
                } else {
                    stringResource(R.string.rm_jumlah_episode, daftar.size)
                },
                kueri = kueri,
                onKueriChange = { kueri = it },
                label = stringResource(R.string.rm_episode_cari_label),
                placeholder = stringResource(R.string.rm_episode_cari_placeholder),
                side = side,
            )
        },
    ) {
        BackRow(stringResource(R.string.rm_kembali_index), onBack)
        PageTitle(stringResource(R.string.rm_episode_judul))
        PageSub(stringResource(R.string.rm_episode_sub))

        Spacer(Modifier.height(16.dp))
        if (daftar.isEmpty()) {
            EmptyNote(stringResource(R.string.rm_episode_kosong))
        } else {
            CountPill(
                iconRes = R.drawable.ic_list_video,
                count = daftar.size.toString(),
                suffix = stringResource(R.string.rm_episode_tersedia),
            )
            Spacer(Modifier.height(12.dp))
            InfoNote(
                iconRes = R.drawable.ic_languages,
                text = stringResource(R.string.rm_episode_info),
            )
            Spacer(Modifier.height(12.dp))
            if (cocok.isEmpty()) {
                EmptyNote(stringResource(R.string.rm_cari_tak_ada_hasil, jarum))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cocok.forEach { satu ->
                        EpisodeRow(
                            episode = satu,
                            label = labelTerpakai[satu.nomor],
                            adaR = nomorR == satu.nomor,
                            terakhir = terakhir == satu.nomor,
                            onOpen = { onOpenEpisode(satu.nomor) },
                            onLabel = { pilihUntuk = satu.nomor },
                        )
                    }
                }
            }
        }
    }

    // Perubahan state dijalankan lebih dulu supaya panelnya langsung bergerak,
    // lalu penyimpanannya menyusul di latar belakang.
    val nomorTerpilih = pilihUntuk
    if (nomorTerpilih != null) {
        LabelSheet(
            nomor = nomorTerpilih,
            labelTersedia = labelTersedia,
            labelSekarang = labelTerpakai[nomorTerpilih],
            nomorR = nomorR,
            adaR = nomorR == nomorTerpilih,
            onPilih = { label ->
                labelTerpakai = labelTerpakai + (nomorTerpilih to label)
                scope.launch { repositoriLabel.simpan(nomorTerpilih, label) }
            },
            onTambah = { baru ->
                if (baru !in labelTersedia) labelTersedia = labelTersedia + baru
                labelTerpakai = labelTerpakai + (nomorTerpilih to baru)
                scope.launch {
                    repositoriLabel.tambah(baru)
                    repositoriLabel.simpan(nomorTerpilih, baru)
                }
            },
            onHapus = {
                labelTerpakai = labelTerpakai - nomorTerpilih
                scope.launch { repositoriLabel.lepas(nomorTerpilih) }
            },
            onPasangR = {
                nomorR = nomorTerpilih
                scope.launch { repositoriLabel.pasangR(nomorTerpilih) }
            },
            onLepasR = {
                nomorR = null
                scope.launch { repositoriLabel.lepasR() }
            },
            onDismiss = { pilihUntuk = null },
        )
    }
}

/**
 * Episode yang cocok dengan kata kunci: nomor, tanggal yang tampil, atau
 * tahunnya. Judulnya sama untuk semua baris, jadi tidak ikut dicocokkan.
 */
private fun saringEpisode(daftar: List<Episode>, jarum: String): List<Episode> {
    if (jarum.isEmpty()) return daftar
    return daftar.filter { episode ->
        episode.nomor.toString().contains(jarum) ||
            nomorTiga(episode.nomor).contains(jarum) ||
            tanggalPendek(episode.tanggal).contains(jarum, ignoreCase = true) ||
            episode.tanggal.year.toString().contains(jarum)
    }
}

/** Satu baris episode: sampul, judul, ukuran, mutu, dan label. */
@Composable
private fun EpisodeRow(
    episode: Episode,
    label: String?,
    adaR: Boolean,
    terakhir: Boolean,
    onOpen: () -> Unit,
    onLabel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SampulJaringan(
            episode.nomor,
            sampulAbyss(episode.pemutar),
            RefererAbyss,
            tampilNomor = false,
            tandaR = true,
            cadanganPemutar = episode.pemutar,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            // Nomor berdiri sendiri sebagai identitas baris; R dan label
            // berkelompok setelahnya dengan jarak lebih lebar, supaya label
            // jelas bukan bagian dari nomor episode.
            //
            // Lencana label lebih tinggi daripada pil nomor, jadi slot labelnya
            // selalu dirender walau kosong supaya tingginya tidak berubah dan
            // judulnya tidak bergeser turun saat label baru dipasang.
            val adaLabel = label != null
            Row(verticalAlignment = Alignment.CenterVertically) {
                EpisodeNumberBadge(episode.nomor)
                if (adaR || adaLabel) {
                    Spacer(Modifier.width(20.dp))
                }
                if (adaR) {
                    EpisodeRBadge(deskripsi = stringResource(R.string.rm_label_r_baca))
                }
                if (adaR && adaLabel) {
                    Spacer(Modifier.width(4.dp))
                }
                Badge(
                    text = label ?: " ",
                    modifier = Modifier.alpha(if (adaLabel) 1f else 0f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.rm_judul),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.rm_episode_terbit, tanggalPendek(episode.tanggal)),
                fontSize = 13.sp,
                lineHeight = 18.2.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (terakhir) {
                EpisodeTerakhirBadge()
                Spacer(Modifier.height(6.dp))
            }
            Text(
                text = stringResource(R.string.rm_episode_ukuran, episode.ukuranMb),
                fontSize = 12.sp,
                lineHeight = 16.8.sp,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            QualityRow(episode.resolusi, episode.adaSubtitle)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onLabel)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tag),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.rm_episode_aksi_label),
                    fontSize = 11.sp,
                    lineHeight = 15.4.sp,
                    color = colors.primary,
                )
            }
        }
    }
}

/**
 * Thumbnail episode: kotak bergaris berisi nomor tiga digit dan ikon putar.
 * Jadi pengganti sampul Running Man dan Viu selama gambarnya belum turun atau
 * gagal dimuat.
 *
 * [tampilNomor] dimatikan di daftar abyss karena nomornya sudah dibawa pil di
 * atas judul, supaya tidak tertulis dua kali. [tandaR] mengganti ikon putarnya
 * dengan mark play berhuruf R, dipakai baris abyss yang berkasnya memang tidak
 * punya poster di sumbernya.
 */
@Composable
internal fun EpisodeThumb(
    nomor: Int,
    modifier: Modifier = Modifier,
    tampilNomor: Boolean = true,
    tandaR: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .width(SampulLebar)
            .aspectRatio(16f / 9f)
            .clip(SampulBentuk)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outlineVariant, SampulBentuk),
        contentAlignment = Alignment.Center,
    ) {
        if (tandaR) {
            MarkPutarR()
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_play),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        if (tampilNomor) {
            Text(
                text = nomorTiga(nomor),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

// Segitiga mark play sedikit lebih tinggi daripada lebarnya, sama seperti ikon
// putar biasa, supaya bentuknya tidak berubah.
private val MarkPutarLebar = 30.dp
private val MarkPutarTinggi = 34.dp

/**
 * Mark play berhuruf R untuk episode abyss yang posternya tidak ada di abyss.
 *
 * Segitiganya bergaris dan huruf R di dalamnya sama-sama aksen cyan, jadi
 * marknya satu warna. Segitiga tidak diisi penuh: cyan di atas bidang abu cuma
 * 2,1:1 di tema gelap dan 1,1:1 di tema terang, sehingga R-nya nyaris tak
 * terbaca. Di dalam garis segitiga, R duduk di atas latar kotak, dan di situ
 * cyan lolos 4,5:1 di kedua mode. R diletakkan di titik berat segitiga
 * (sepertiga dari sisi kiri), bukan di tengah kotak, supaya terlihat seimbang
 * di bentuk yang runcing ke kanan.
 */
@Composable
private fun MarkPutarR(modifier: Modifier = Modifier) {
    val aksen = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(MarkPutarLebar, MarkPutarTinggi),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val tebal = 2.5.dp.toPx()
            val segitiga = Path().apply {
                moveTo(tebal / 2, tebal / 2)
                lineTo(size.width - tebal / 2, size.height / 2)
                lineTo(tebal / 2, size.height - tebal / 2)
                close()
            }
            drawPath(
                path = segitiga,
                color = aksen,
                style = Stroke(width = tebal, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        Text(
            text = stringResource(R.string.rm_label_r_tanda),
            modifier = Modifier.offset(x = -(MarkPutarLebar / 6)),
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = aksen,
        )
    }
}

/** Catatan berlatar aksen tipis, dipakai keterangan yang berlaku satu bagian. */
@Composable
internal fun InfoNote(iconRes: Int, text: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.primary.copy(alpha = 0.06f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.primary,
            // Ikon dinaikkan 2 dp supaya duduk sebaris dengan tinggi baris
            // pertama teks, dan tetap di situ kalau kalimatnya membungkus.
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
            color = colors.onSurface,
        )
    }
}

/** Panel label satu episode: tanda R, daftar label, tambah baru, dan lepas label. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabelSheet(
    nomor: Int,
    labelTersedia: List<String>,
    labelSekarang: String?,
    nomorR: Int?,
    adaR: Boolean,
    onPilih: (String) -> Unit,
    onTambah: (String) -> Unit,
    onHapus: () -> Unit,
    onPasangR: () -> Unit,
    onLepasR: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var namaBaru by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = SheetMaxWidth,
        shape = SheetShape,
        containerColor = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        // Kepala panel sudah punya tombol tutup, jadi handle geser tidak perlu.
        dragHandle = null,
        // Jarak sistem diatur sendiri supaya kepala panel tidak menggantung.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.rm_label_judul, nomor),
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            CloseBoxButton(onClick = onDismiss)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )

        Column(Modifier.padding(12.dp)) {
            // Tanda R berdiri sebagai salah satu pilihan label, bukan blok
            // sendiri, supaya tingginya sama dengan label lain.
            BarisR(
                nomorR = nomorR,
                adaR = adaR,
                onPasangR = onPasangR,
                onLepasR = onLepasR,
            )

            if (labelTersedia.isEmpty()) {
                Text(
                    text = stringResource(R.string.rm_label_kosong),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = colors.onSurfaceVariant,
                )
            } else {
                labelTersedia.forEach { satu ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onPilih(satu) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = satu,
                            modifier = Modifier.weight(1f),
                            fontSize = 15.sp,
                            color = if (satu == labelSekarang) colors.primary else colors.onSurface,
                        )
                        if (satu == labelSekarang) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    if (namaBaru.isEmpty()) {
                        Text(
                            text = stringResource(R.string.rm_label_nama),
                            fontSize = 15.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = namaBaru,
                        onValueChange = { if (it.length <= 40) namaBaru = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 15.sp, color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                    )
                }
                Spacer(Modifier.width(8.dp))
                SecondaryButton(
                    text = stringResource(R.string.rm_label_tambah),
                    onClick = {
                        val baru = namaBaru.trim()
                        if (baru.isNotEmpty()) {
                            onTambah(baru)
                            namaBaru = ""
                        }
                    },
                )
            }

            if (labelSekarang != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onHapus)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_eraser),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.rm_label_lepas, labelSekarang),
                        fontSize = 15.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        // Ruang untuk gesture bar supaya baris terakhir tidak tertutup.
        Spacer(Modifier.navigationBarsPadding())
    }
}

/**
 * Pilihan tanda R di panel label: satu episode Running Man yang pertama ditonton.
 *
 * Bentuknya sama dengan baris label lain, satu baris saja, supaya panelnya tidak
 * ditinggikan oleh blok tersendiri. Kalau tanda itu sudah dipasang di episode
 * lain, barisnya diredupkan dan tidak bisa ditekan, dan nomor episode pemakainya
 * tampil sebagai pil di kanan seperti pil nomor di baris episode. Keterangan
 * lengkapnya hanya dibunyikan TalkBack, jadi tampilannya tidak berupa kalimat.
 */
@Composable
private fun BarisR(
    nomorR: Int?,
    adaR: Boolean,
    onPasangR: () -> Unit,
    onLepasR: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nomorPemakai = nomorR
    val dipakaiLain = nomorPemakai != null && !adaR
    // Hanya penanda dan namanya yang diredupkan; pil nomor di kanan tetap
    // penuh terang supaya nomor episode pemakainya tetap terbaca.
    val redup = if (dipakaiLain) 0.55f else 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                enabled = !dipakaiLain,
                role = Role.Button,
                onClick = { if (adaR) onLepasR() else onPasangR() },
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EpisodeRBadge(modifier = Modifier.alpha(redup))
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.rm_label_r),
            modifier = Modifier
                .weight(1f)
                .alpha(redup),
            fontSize = 15.sp,
            color = if (adaR) colors.primary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (dipakaiLain && nomorPemakai != null) {
            Spacer(Modifier.width(8.dp))
            val alasan = stringResource(R.string.rm_label_r_terpakai, nomorPemakai)
            EpisodeNumberBadge(
                nomor = nomorPemakai,
                modifier = Modifier.semantics { contentDescription = alasan },
            )
        } else if (adaR) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
