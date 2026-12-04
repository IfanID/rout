package com.rout.app.runningman.viu

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.data.runningman.viu.ViuRepositori
import com.rout.app.runningman.R
import com.rout.app.runningman.episode.InfoNote
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.KotakCari
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManCard
import com.rout.app.runningman.ui.RunningManLazyPage
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.durasiPanjang
import com.rout.app.runningman.ui.tanggalPendek

/**
 * Halaman daftar episode Viu: rekap, daftar yang dikelompokkan per tahun, dan
 * kotak cari di kaki halaman.
 *
 * Halaman ini sengaja terpisah dari daftar episode Running Man biasa. Sumbernya
 * berbeda, dan yang bisa diputar lewat Rout cuma episode yang ada di Viu.
 */
@Composable
internal fun ViuEpisodePage(
    repositori: ViuRepositori,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenEpisode: (EpisodeViu, List<EpisodeViu>) -> Unit,
    terakhir: Int? = null,
    modifier: Modifier = Modifier,
) {
    ViuGate(
        repositori = repositori,
        modifier = modifier,
        tampilMemuat = { m ->
            IsiMemuat(
                pesan = stringResource(R.string.rm_viu_memuat),
                modifier = m,
                kerangka = { KerangkaViu() },
            )
        },
        tampilGagal = { cobaLagi, m ->
            IsiGagal(stringResource(R.string.rm_viu_gagal), cobaLagi, m)
        },
    ) { daftar ->
        IsiViu(
            daftar = daftar,
            listState = listState,
            onBack = onBack,
            onOpenEpisode = onOpenEpisode,
            terakhir = terakhir,
        )
    }
}

/** Penyimpan tahun yang ditutup, supaya pilihan itu tidak hilang saat diputar. */
private val SaverTahunTertutup = listSaver<Set<Int>, Int>(
    save = { it.toList() },
    restore = { it.toSet() },
)

@Composable
private fun IsiViu(
    daftar: List<EpisodeViu>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenEpisode: (EpisodeViu, List<EpisodeViu>) -> Unit,
    terakhir: Int?,
) {
    val konteks = LocalContext.current
    var kueri by rememberSaveable { mutableStateOf("") }
    var tahunTertutup by rememberSaveable(stateSaver = SaverTahunTertutup) {
        mutableStateOf(emptySet<Int>())
    }
    var sesi by remember { mutableStateOf(SesiViu.sudahMasuk(konteks)) }
    // Episode premium yang menunggu pemakainya masuk dulu. Dibuka sendiri begitu
    // masuknya berhasil, jadi pemakainya tidak perlu mengetuk dua kali.
    var tertunda by remember { mutableStateOf<EpisodeViu?>(null) }
    var tanyaMasuk by remember { mutableStateOf(false) }

    val peluncurMasuk = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val masuk = SesiViu.sudahMasuk(konteks)
        sesi = masuk
        val tunggu = tertunda
        tertunda = null
        if (masuk && tunggu != null) onOpenEpisode(tunggu, daftar)
    }

    fun masukViu() {
        peluncurMasuk.launch(Intent(konteks, ViuLoginActivity::class.java))
    }

    fun bukaEpisode(episode: EpisodeViu) {
        if (episode.premium && !sesi) {
            tertunda = episode
            tanyaMasuk = true
        } else {
            onOpenEpisode(episode, daftar)
        }
    }

    val jarum = kueri.trim()
    val mencari = jarum.isNotEmpty()
    val cocok = remember(daftar, jarum) { saringViu(daftar, jarum) }
    val perTahun = remember(daftar) {
        daftar.groupBy { it.tahun }.toSortedMap(compareByDescending { it })
    }
    val tampil = daftar.count { it.tahun !in tahunTertutup }

    RunningManLazyPage(
        state = listState,
        bar = {
            KotakCari(
                status = statusViu(
                    mencari = mencari,
                    jumlahHasil = cocok.size,
                    jumlahTampil = tampil,
                    jumlahSemua = daftar.size,
                    adaTertutup = tahunTertutup.isNotEmpty(),
                ),
                kueri = kueri,
                onKueriChange = { kueri = it },
                label = stringResource(R.string.rm_viu_cari_label),
                placeholder = stringResource(R.string.rm_viu_cari_placeholder),
            )
        },
    ) {
        item(key = "kepala") {
            KepalaViu(
                daftar = daftar,
                sesi = sesi,
                onBack = onBack,
                onMasuk = ::masukViu,
                onKeluar = {
                    SesiViu.lupakan(konteks)
                    sesi = false
                },
            )
        }

        when {
            daftar.isEmpty() -> item(key = "kosong") {
                Spacer(Modifier.height(16.dp))
                EmptyNote(stringResource(R.string.rm_viu_kosong))
            }

            mencari && cocok.isEmpty() -> item(key = "nihil") {
                Spacer(Modifier.height(16.dp))
                EmptyNote(stringResource(R.string.rm_cari_tak_ada_hasil, jarum))
            }

            // Saat mencari, daftarnya datar: hasil sudah punya urutannya sendiri
            // dan tidak boleh tersembunyi di balik tahun yang sedang ditutup.
            mencari -> items(cocok, key = { "cari-${it.nomor}" }) { episode ->
                ViuRow(
                    episode = episode,
                    kueri = jarum,
                    onOpen = { bukaEpisode(episode) },
                    modifier = Modifier.padding(bottom = 8.dp),
                    terakhir = terakhir == episode.nomor,
                )
            }

            else -> {
                perTahun.forEach { (tahun, isiTahun) ->
                    val tertutup = tahun in tahunTertutup
                    stickyHeader(key = "tahun-$tahun") {
                        TahunHeader(
                            tahun = tahun,
                            jumlah = isiTahun.size,
                            tertutup = tertutup,
                            onClick = {
                                tahunTertutup = if (tertutup) {
                                    tahunTertutup - tahun
                                } else {
                                    tahunTertutup + tahun
                                }
                            },
                        )
                    }
                    if (!tertutup) {
                        items(isiTahun, key = { "ep-${it.nomor}" }) { episode ->
                            ViuRow(
                                episode = episode,
                                kueri = "",
                                onOpen = { bukaEpisode(episode) },
                                modifier = Modifier.padding(bottom = 8.dp),
                                terakhir = terakhir == episode.nomor,
                            )
                        }
                    }
                }
                item(key = "akhir") {
                    MicroLabel(
                        text = stringResource(R.string.rm_viu_akhir),
                        modifier = Modifier.padding(top = 32.dp),
                    )
                }
            }
        }
    }

    if (tanyaMasuk) {
        AlertDialog(
            onDismissRequest = { tanyaMasuk = false; tertunda = null },
            title = { Text(stringResource(R.string.rm_viu_premium_judul)) },
            text = { Text(stringResource(R.string.rm_viu_premium_pesan)) },
            confirmButton = {
                TextButton(onClick = { tanyaMasuk = false; masukViu() }) {
                    Text(stringResource(R.string.rm_viu_masuk))
                }
            },
            dismissButton = {
                TextButton(onClick = { tanyaMasuk = false; tertunda = null }) {
                    Text(stringResource(R.string.rm_viu_batal))
                }
            },
        )
    }
}

/**
 * Kepala halaman: tautan kembali, judul dengan tombol akun di kanannya,
 * jumlah, jangkauan nomor episode, catatan asal videonya, dan kartu keadaan
 * akun Viu.
 *
 * Jangkauannya ditulis dari episode paling lama ke paling baru, dan ikut
 * berubah karena daftarnya selalu diambil ulang saat halaman ini dibuka.
 *
 * Tombol akun berdiri di kanan judul, dan kartu keadaan sesinya tepat di atas
 * daftarnya, karena yang butuh sesi adalah episode premium di daftar itu juga.
 */
@Composable
private fun KepalaViu(
    daftar: List<EpisodeViu>,
    sesi: Boolean,
    onBack: () -> Unit,
    onMasuk: () -> Unit,
    onKeluar: () -> Unit,
) {
    BackRow(stringResource(R.string.rm_kembali_index), onBack)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Judul yang boleh menyusut, tombol yang memegang lebarnya sendiri:
        // pada layar sempit judulnya membungkus baris, bukan bertumpuk.
        PageTitle(
            text = stringResource(R.string.rm_viu_judul),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(16.dp))
        SecondaryButton(
            text = stringResource(if (sesi) R.string.rm_viu_keluar else R.string.rm_viu_masuk),
            onClick = if (sesi) onKeluar else onMasuk,
            iconRes = if (sesi) R.drawable.ic_log_out else R.drawable.ic_users,
        )
    }
    PageSub(stringResource(R.string.rm_viu_sub), iconRes = R.drawable.ic_tv)

    if (daftar.isEmpty()) return

    val terlama = daftar.minByOrNull { it.nomor } ?: return
    val terbaru = daftar.maxByOrNull { it.nomor } ?: return

    Spacer(Modifier.height(16.dp))
    CountPill(
        iconRes = R.drawable.ic_list_video,
        count = daftar.size.toString(),
        suffix = stringResource(R.string.rm_viu_tersedia),
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = if (terlama.nomor == terbaru.nomor) {
            stringResource(R.string.rm_viu_jangkauan_satu, terlama.nomor)
        } else {
            stringResource(R.string.rm_viu_jangkauan, terlama.nomor, terbaru.nomor)
        },
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))
    InfoNote(
        iconRes = R.drawable.ic_external_link,
        text = stringResource(R.string.rm_viu_info),
    )
    Spacer(Modifier.height(12.dp))
    AkunViu(sesi = sesi)
    Spacer(Modifier.height(12.dp))
}

/**
 * Keadaan akun Viu: penandanya dan penjelasan singkat.
 *
 * Tombol masuk dan keluarnya berdiri di kanan judul halaman, karena yang butuh
 * sesi adalah episode premium di halaman ini juga. Keadaannya dibaca dari
 * bentuk, ikon centang saat sudah masuk dan ikon orang saat belum, jadi tidak
 * bergantung warna saja.
 */
@Composable
private fun AkunViu(sesi: Boolean) {
    val colors = MaterialTheme.colorScheme

    RunningManCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                painter = painterResource(if (sesi) R.drawable.ic_check else R.drawable.ic_users),
                contentDescription = null,
                tint = if (sesi) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (sesi) R.string.rm_viu_akun_sudah else R.string.rm_viu_akun_belum,
                    ),
                    fontSize = 15.sp,
                    lineHeight = 22.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (sesi) R.string.rm_viu_akun_sudah_info else R.string.rm_viu_akun_belum_info,
                    ),
                    fontSize = 13.sp,
                    lineHeight = 19.5.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Judul satu tahun di daftar. Bisa diketuk untuk menutup atau membuka isinya.
 *
 * Jumlah episode selalu terlihat, jadi saat tertutup pemakai tetap tahu ada
 * berapa episode yang sedang disembunyikan. Chevron menunjuk ke bawah saat
 * terbuka dan ke kanan saat tertutup, jadi keadaannya terbaca tanpa warna.
 */
@Composable
private fun TahunHeader(
    tahun: Int,
    jumlah: Int,
    tertutup: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(
                    if (tertutup) R.string.rm_viu_buka_tahun else R.string.rm_viu_tutup_tahun,
                    tahun,
                ),
                onClick = onClick,
            )
            .drawBehind {
                val garis = 1.dp.toPx()
                val y = size.height - garis / 2f
                drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), garis)
            }
            .padding(top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tahun.toString(),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (tertutup) colors.onSurfaceVariant else colors.onSurface,
        )
        Text(
            text = stringResource(R.string.rm_jumlah_episode, jumlah),
            modifier = Modifier.padding(start = 8.dp),
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (tertutup) -90f else 0f),
        )
    }
}

/**
 * Tanggal dan durasi digabung jadi satu baris; yang tidak ada tidak ikut
 * ditulis. Dipakai daftar episode dan keterangan di layar menonton.
 */
internal fun keteranganViu(episode: EpisodeViu): String {
    val bagian = buildList {
        episode.tanggal?.let { add(tanggalPendek(it)) }
        if (episode.durasiDetik > 0) add(durasiPanjang(episode.durasiDetik))
    }
    return bagian.joinToString(" · ")
}

/** Episode yang cocok dengan kueri: nomor, judul, atau tahun. */
private fun saringViu(daftar: List<EpisodeViu>, jarum: String): List<EpisodeViu> {
    if (jarum.isEmpty()) return daftar
    return daftar.filter { episode ->
        episode.nomor.toString().contains(jarum) ||
            episode.judul.contains(jarum, ignoreCase = true) ||
            episode.tahun.toString().contains(jarum)
    }
}

/** Kalimat status di atas kotak cari, mengikuti keadaan daftarnya sekarang. */
@Composable
private fun statusViu(
    mencari: Boolean,
    jumlahHasil: Int,
    jumlahTampil: Int,
    jumlahSemua: Int,
    adaTertutup: Boolean,
): String = when {
    mencari -> stringResource(R.string.rm_cari_hasil, jumlahHasil)
    adaTertutup -> stringResource(R.string.rm_viu_tampil, jumlahTampil, jumlahSemua)
    else -> stringResource(R.string.rm_jumlah_episode, jumlahSemua)
}
