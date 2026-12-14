package com.rout.app.runningman.sbs

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.data.runningman.sbs.vod.SbsVodRepositori
import com.rout.app.runningman.R
import com.rout.app.runningman.episode.InfoNote
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.JudulTahun
import com.rout.app.runningman.ui.KotakCari
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManLazyPage
import com.rout.app.runningman.ui.nomorTiga

/**
 * Halaman arsip video asli SBS: rekap, daftar yang dikelompokkan per tahun, dan
 * kotak cari di kaki halaman.
 *
 * Halaman ini terpisah dari daftar episode abyss. Sumbernya arsip VOD resmi SBS,
 * jadi daftarnya jauh lebih panjang dan dipisah per tahun supaya tidak jadi satu
 * gulungan tanpa ujung. Videonya diputar Rout sendiri lewat Media3.
 *
 * [lompatKe] adalah id episode yang harus ditampilkan begitu halaman ini hidup
 * lagi, mis. saat pemakainya baru kembali dari pemutar. Pilihannya dilepas lagi
 * lewat [onLompatSelesai] supaya lompatannya terjadi sekali, bukan tiap halaman
 * ini dibuka.
 */
@Composable
internal fun SbsEpisodePage(
    repositori: SbsVodRepositori,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenEpisode: (EpisodeSbs, List<EpisodeSbs>) -> Unit,
    terakhir: String? = null,
    lompatKe: String? = null,
    onLompatSelesai: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    SbsGate(
        repositori = repositori,
        modifier = modifier,
        tampilMemuat = { m ->
            IsiMemuat(
                pesan = stringResource(R.string.rm_sbs_memuat),
                modifier = m,
                kerangka = { KerangkaSbs() },
            )
        },
        tampilGagal = { cobaLagi, m ->
            IsiGagal(stringResource(R.string.rm_sbs_gagal), cobaLagi, m)
        },
    ) { daftar ->
        IsiSbs(
            daftar = daftar,
            listState = listState,
            onBack = onBack,
            onOpenEpisode = onOpenEpisode,
            terakhir = terakhir,
            lompatKe = lompatKe,
            onLompatSelesai = onLompatSelesai,
        )
    }
}

/** Penyimpan tahun yang ditutup, supaya pilihan itu tidak hilang saat diputar. */
private val SaverTahunTertutup = listSaver<Set<Int>, Int>(
    save = { it.toList() },
    restore = { it.toSet() },
)

@Composable
private fun IsiSbs(
    daftar: List<EpisodeSbs>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenEpisode: (EpisodeSbs, List<EpisodeSbs>) -> Unit,
    terakhir: String?,
    lompatKe: String?,
    onLompatSelesai: () -> Unit,
) {
    var kueri by rememberSaveable { mutableStateOf("") }
    var tahunTertutup by rememberSaveable(stateSaver = SaverTahunTertutup) {
        mutableStateOf(emptySet<Int>())
    }

    val jarum = kueri.trim()
    val mencari = jarum.isNotEmpty()
    val labelSpesial = stringResource(R.string.rm_sbs_spesial)
    val cocok = remember(daftar, jarum, labelSpesial) { saringSbs(daftar, jarum, labelSpesial) }

    // Episode tanpa tanggal tayang tidak bisa ikut dikelompokkan per tahun, tapi
    // juga tidak boleh hilang; ia ditampilkan di bagian penutup tanpa judul
    // tahun, dan tetap bisa dicari seperti episode lain.
    val bertahun = remember(daftar) { daftar.filter { it.tahun != null } }
    val perTahun = remember(bertahun) {
        bertahun.groupBy { it.tahun!! }.toSortedMap(compareByDescending { it })
    }
    val tanpaTahun = remember(daftar) { daftar.filter { it.tahun == null } }
    val tampil = daftar.count { it.tahun == null || it.tahun !in tahunTertutup }

    // Baris episode yang baru dibuka dinaikkan ke layar begitu halamannya hidup
    // lagi, dan diletakkan di tengah layar supaya jelas terlihat. Tahunnya dibuka
    // dulu kalau sedang tertutup, supaya barisnya benar benar bisa dilihat; efek
    // ini jalan lagi setelahnya. Penanda lompatannya dilepas di ujung supaya ini
    // terjadi sekali, bukan tiap halaman dibuka.
    LaunchedEffect(lompatKe, daftar, mencari, tahunTertutup) {
        val target = lompatKe ?: return@LaunchedEffect
        if (mencari) return@LaunchedEffect

        val episode = daftar.firstOrNull { it.mdaId == target }
        if (episode == null) {
            onLompatSelesai()
            return@LaunchedEffect
        }

        val tahun = episode.tahun
        if (tahun != null && tahun in tahunTertutup) {
            tahunTertutup = tahunTertutup - tahun
            return@LaunchedEffect
        }

        val idx = indeksBarisSbs(perTahun, tanpaTahun, tahunTertutup, target)
        if (idx != null) {
            listState.scrollToItem(idx)
            // Barisnya diangkat ke tengah layar sesudah mendarat di tepi atas:
            // judul tahun menempel di sana dan bisa menutupi barisnya. Digeser
            // dengan `scrollBy` yang memang dua arah; `scrollToItem` hanya
            // menerima offset ke atas.
            //
            // Geserannya dihitung dari posisi baris sekarang, dan hanya kalau
            // barisnya masih di atas tengah. Baris yang sudah mentok di dasar
            // daftar (mis. episode paling lama) dibiarkan: menggeser ke arah
            // sebaliknya justru membuangnya keluar layar bawah.
            val tinggiLayar = listState.layoutInfo.viewportSize.height
            val baris = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
            val tinggiBaris = baris?.size ?: 0
            if (baris != null && tinggiBaris > 0 && tinggiLayar > tinggiBaris) {
                val tengah = (tinggiLayar - tinggiBaris) / 2f
                if (baris.offset < tengah) listState.scrollBy(baris.offset - tengah)
            }
        }
        onLompatSelesai()
    }

    RunningManLazyPage(
        state = listState,
        backToTop = true,
        bar = { side ->
            KotakCari(
                status = statusSbs(
                    mencari = mencari,
                    jumlahHasil = cocok.size,
                    jumlahTampil = tampil,
                    jumlahSemua = daftar.size,
                    adaTertutup = tahunTertutup.isNotEmpty(),
                ),
                kueri = kueri,
                onKueriChange = { kueri = it },
                label = stringResource(R.string.rm_sbs_cari_label),
                placeholder = stringResource(R.string.rm_sbs_cari_placeholder),
                side = side,
            )
        },
    ) {
        item(key = "kepala") {
            KepalaSbs(daftar = daftar, onBack = onBack)
        }

        when {
            daftar.isEmpty() -> item(key = "kosong") {
                Spacer(Modifier.height(16.dp))
                EmptyNote(stringResource(R.string.rm_sbs_kosong))
            }

            mencari && cocok.isEmpty() -> item(key = "nihil") {
                Spacer(Modifier.height(16.dp))
                EmptyNote(stringResource(R.string.rm_cari_tak_ada_hasil, jarum))
            }

            // Saat mencari, daftarnya datar: hasil sudah punya urutannya sendiri
            // dan tidak boleh tersembunyi di balik tahun yang sedang ditutup.
            //
            // Yang dibuka tetap seluruh arsip, bukan hasil pencariannya: layar
            // menonton mengambil episode sebelum, sesudah, dan episode lain dari
            // daftar ini. Kalau yang dioper cuma hasil pencarian, satu kecocokan
            // membuat bagian "Episode lain" kosong dan tombol tetangganya hilang.
            mencari -> items(cocok, key = { "cari-${it.mdaId}" }) { episode ->
                SbsRow(
                    episode = episode,
                    kueri = jarum,
                    onOpen = { onOpenEpisode(episode, daftar) },
                    terakhir = episode.mdaId == terakhir,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            else -> {
                perTahun.forEach { (tahun, isiTahun) ->
                    val tertutup = tahun in tahunTertutup
                    stickyHeader(key = "tahun-$tahun") {
                        JudulTahun(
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
                        items(isiTahun, key = { "ep-${it.mdaId}" }) { episode ->
                            SbsRow(
                                episode = episode,
                                kueri = "",
                                onOpen = { onOpenEpisode(episode, daftar) },
                                terakhir = episode.mdaId == terakhir,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                }

                if (tanpaTahun.isNotEmpty()) {
                    item(key = "tanpa-tahun") {
                        MicroLabel(
                            text = stringResource(R.string.rm_sbs_tanpa_tanggal),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    items(tanpaTahun, key = { "ep-${it.mdaId}" }) { episode ->
                        SbsRow(
                            episode = episode,
                            kueri = "",
                            onOpen = { onOpenEpisode(episode, daftar) },
                            terakhir = episode.mdaId == terakhir,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }

                item(key = "akhir") {
                    MicroLabel(
                        text = stringResource(R.string.rm_sbs_akhir),
                        modifier = Modifier.padding(top = 32.dp),
                    )
                }
            }
        }
    }
}

/**
 * Kepala halaman: tautan kembali, judul, jumlah episode, jangkauan nomornya, dan
 * catatan asal videonya.
 *
 * Jangkauannya ditulis dari episode paling lama ke paling baru, dan ikut
 * berubah karena daftarnya diambil ulang saat halaman ini dibuka.
 *
 * Episode khusus tidak ikut dihitung: nomornya dipakai ulang, jadi nomor 1
 * episode khusus 2022 akan terbaca sebagai episode paling lama padahal bukan.
 */
@Composable
private fun KepalaSbs(daftar: List<EpisodeSbs>, onBack: () -> Unit) {
    BackRow(stringResource(R.string.rm_kembali_index), onBack)
    PageTitle(stringResource(R.string.rm_sbs_judul))
    PageSub(stringResource(R.string.rm_sbs_sub), iconRes = R.drawable.ic_tv)

    val biasa = daftar.filterNot { it.spesial }
    val terlama = biasa.minByOrNull { it.nomor } ?: return
    val terbaru = biasa.maxByOrNull { it.nomor } ?: return

    Spacer(Modifier.height(16.dp))
    CountPill(
        iconRes = R.drawable.ic_list_video,
        count = daftar.size.toString(),
        suffix = stringResource(R.string.rm_sbs_tersedia),
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = if (terlama.nomor == terbaru.nomor) {
            stringResource(R.string.rm_sbs_jangkauan_satu, nomorTiga(terlama.nomor))
        } else {
            stringResource(
                R.string.rm_sbs_jangkauan,
                nomorTiga(terlama.nomor),
                nomorTiga(terbaru.nomor),
            )
        },
        modifier = Modifier.fillMaxWidth(),
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))
    InfoNote(
        iconRes = R.drawable.ic_external_link,
        text = stringResource(R.string.rm_sbs_info),
    )
    Spacer(Modifier.height(12.dp))
    // Keterangan label "Pratinjau" duduk di kepala halaman, bukan cuma di baris
    // atau di layar menonton: pemakainya tahu arti labelnya sebelum memilih.
    InfoNote(
        iconRes = R.drawable.ic_play,
        text = stringResource(R.string.rm_sbs_pratinjau_ket),
    )
    Spacer(Modifier.height(12.dp))
}

/**
 * Episode yang nomor, judul, atau tahunnya memuat kata kunci.
 *
 * Episode khusus tidak dicari lewat nomornya: SBS memakai ulang nomor kecil
 * untuk episode khusus, jadi mencari "001" akan memunculkan episode 2010 dan
 * episode khusus sekaligus. Yang dicari darinya cuma [labelSpesial] dan judulnya.
 */
private fun saringSbs(daftar: List<EpisodeSbs>, jarum: String, labelSpesial: String): List<EpisodeSbs> {
    if (jarum.isEmpty()) return daftar
    return daftar.filter { episode ->
        val nomorCocok = !episode.spesial &&
            (episode.nomor.toString().contains(jarum) || nomorTiga(episode.nomor).contains(jarum))
        val spesialCocok = episode.spesial && labelSpesial.contains(jarum, ignoreCase = true)
        nomorCocok ||
            episode.judul.contains(jarum, ignoreCase = true) ||
            episode.tahun?.toString()?.contains(jarum) == true ||
            spesialCocok
    }
}

/** Kalimat status di atas kotak cari, mengikuti keadaan daftarnya sekarang. */
@Composable
private fun statusSbs(
    mencari: Boolean,
    jumlahHasil: Int,
    jumlahTampil: Int,
    jumlahSemua: Int,
    adaTertutup: Boolean,
): String = when {
    mencari -> stringResource(R.string.rm_cari_hasil, jumlahHasil)
    adaTertutup -> stringResource(R.string.rm_sbs_tampil, jumlahTampil, jumlahSemua)
    else -> stringResource(R.string.rm_jumlah_episode, jumlahSemua)
}
