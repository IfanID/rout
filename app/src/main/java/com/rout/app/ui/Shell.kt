package com.rout.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.rout.app.R
import com.rout.app.aktivitas.RiwayatAktivitas
import com.rout.app.data.lokasi.LokasiTerakhir
import com.rout.app.data.lokasi.SetelanIngat
import com.rout.app.data.runningman.abyss.buatAbyssRepositori
import com.rout.app.data.runningman.klip.buatKlipRepositori
import com.rout.app.data.runningman.label.buatLabelRepositori
import com.rout.app.data.runningman.buatRunningManRepositori
import com.rout.app.data.runningman.sbs.vod.buatSbsVodRepositori
import com.rout.app.data.runningman.viu.buatViuRepositori
import com.rout.app.data.runningman.model.Jadwal
import com.rout.app.notif.PengingatTayang
import com.rout.app.notif.PilihanPengingat
import com.rout.app.notif.masihDiDepan
import com.rout.app.notif.PengingatViu
import com.rout.app.runningman.RunningManScreen
import com.rout.app.runningman.panaskanRunningMan
import com.rout.app.ui.aktivitas.AktivitasScreen
import com.rout.app.ui.aktivitas.pesanAktivitas
import com.rout.app.ui.beranda.BerandaScreen
import com.rout.app.ui.navigation.ActivityItem
import com.rout.app.ui.navigation.BottomNav
import com.rout.app.ui.navigation.Header
import com.rout.app.ui.navigation.HomeSlot
import com.rout.app.ui.navigation.RunningManSlot
import com.rout.app.ui.navigation.SearchSlot
import com.rout.app.ui.navigation.SettingsSlot
import com.rout.app.ui.navigation.navLabels
import com.rout.app.ui.search.SearchScreen
import com.rout.app.ui.settings.SettingsScreen
import com.rout.app.ui.theme.Theme
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Rangka tetap aplikasi: header di atas, navbar di bawah, isi layar di
 * antaranya.
 *
 * Kueri pencarian dan keadaan panelnya disimpan di sini, bukan di layarnya.
 * Alasannya, layar dilepas saat slot navbar berganti; kalau kueri ikut
 * dilepas, kembali ke slot Cari akan mengosongkan ketikan yang belum selesai.
 */
@Composable
fun Shell(
    modifier: Modifier = Modifier,
    mintaViu: Boolean = false,
    onViuDibuka: () -> Unit = {},
) {
    val konteks = LocalContext.current

    // Saklar fitur "ingat". Dibaca sekali saat mulai, lalu diperbarui dari layar
    // Pengaturan; nilainya juga diteruskan ke Running Man.
    var ingatHalaman by remember { mutableStateOf(SetelanIngat.halaman(konteks)) }
    var ingatGulir by remember { mutableStateOf(SetelanIngat.gulir(konteks)) }

    // Tab terakhir dibaca dari simpanan supaya membuka aplikasi lagi kembali ke
    // tempat terakhir, bukan selalu ke beranda. Saklarnya mematikan pembacaan.
    var active by rememberSaveable {
        mutableIntStateOf(
            if (ingatHalaman) {
                LokasiTerakhir.slot(konteks).takeIf { it in navLabels.indices } ?: 0
            } else {
                0
            },
        )
    }
    var query by rememberSaveable { mutableStateOf("") }
    var panelOpen by rememberSaveable { mutableStateOf(false) }

    // Permintaan sekali pakai untuk langsung membuka halaman Episode by.viu di
    // dalam slot Running Man. Setelah halamannya terbuka, nilainya kembali
    // false supaya pemakai bebas berpindah halaman seperti biasa.
    var bukaViuAwal by rememberSaveable { mutableStateOf(false) }

    // Halaman riwayat aktivitas ditampilkan di dalam shell, jadi keadaannya
    // cuma bendera, bukan slot navbar tambahan.
    var bukaAktivitas by rememberSaveable { mutableStateOf(false) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notAvailable = stringResource(R.string.cari_belum_ada_tujuan)
    val izinKurang = stringResource(R.string.pengingat_izin_kurang)

    // Repositori dirakit sekali dan dipakai bersama seluruh sesi. Kalau dibuat
    // ulang setiap kali slot berganti, isinya dibaca ulang dari jaringan tanpa
    // guna dan dua layar bisa menampilkan isi yang berbeda.
    val repositoriRunningMan = remember(konteks) { buatRunningManRepositori(konteks) }
    // Arsip klip punya sumber dan irama sendiri: dibaca sepotong-sepotong dari
    // SBS saat bagian klipnya digulir, jadi dipisah dari isi beranda.
    val repositoriKlip = remember(konteks) { buatKlipRepositori(konteks) }
    val repositoriViu = remember { buatViuRepositori() }
    // Arsip video asli SBS: sumbernya VOD resmi SBS, diunduh sekali saat halaman
    // arsipnya dibuka, bukan saat aplikasi dibuka.
    val repositoriSbs = remember { buatSbsVodRepositori() }
    // Daftarnya datang dari berkas terbitan di GitHub, jadi APK tidak membawa
    // kunci abyss sama sekali. Daftarnya tetap baru dibaca saat halaman episode
    // dibuka, bukan saat aplikasi dibuka.
    val repositoriAbyss = remember(konteks) { buatAbyssRepositori(konteks) }
    // Label episode milik pemakai: dibaca dan ditulis di HP, tidak menyentuh
    // jaringan.
    val repositoriLabel = remember(konteks) { buatLabelRepositori(konteks) }

    // Riwayat aktivitas dibaca dari simpanan sekali saat aplikasi dibuka,
    // setelah itu alirnya ikut diperbarui setiap ada peristiwa baru dicatat.
    val riwayat by RiwayatAktivitas.alir.collectAsState()
    LaunchedEffect(konteks) { RiwayatAktivitas.muat(konteks) }

    // Panel lonceng cuma menampilkan lima entri terbaru; yang dihitung belum
    // dibaca tetap seluruh daftar. Kalimatnya disusun helper yang sama dengan
    // halaman riwayat, supaya keduanya tidak bisa berbeda.
    val aktivitasHeader = riwayat.map { entri ->
        ActivityItem(
            id = entri.id,
            message = pesanAktivitas(entri),
            read = entri.dibaca,
            jenis = entri.jenis,
            pada = entri.pada,
        )
    }

    // Pengingat tayang dipasang sendiri saat aplikasi dibuka untuk episode
    // terbaru, dan bisa dilepas lewat lonceng di kartu jadwal beranda Running
    // Man. Keadaannya dibaca sekali dari simpanan waktu yang dipakai alarmnya,
    // lalu diperbarui setiap kali loncengnya ditekan.
    var pengingatAktif by remember {
        mutableStateOf(PengingatTayang.terpasang(konteks) != null)
    }

    // Android 13 ke atas menahan notifikasi sampai pemakainya memberi izin.
    // Izinnya diminta sekali di sini; kalau ditolak, pengingatnya tetap berjalan
    // tetapi kartunya tidak tampil, dan saat loncengnya ditekan izinnya diminta
    // lagi.
    val mintaIzinNotifikasi = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Kartu notifikasi episode baru membawa permintaan membuka halaman Viu.
    // Slotnya dipindah ke Running Man, dan halamannya dibuka oleh modulnya.
    LaunchedEffect(mintaViu) {
        if (mintaViu) {
            active = RunningManSlot
            bukaViuAwal = true
            onViuDibuka()
        }
    }

    // Setiap perpindahan tab dicatat kalau saklarnya menyala, jadi tempat
    // terakhir selalu yang terlihat.
    LaunchedEffect(active, ingatHalaman) {
        if (ingatHalaman) LokasiTerakhir.simpanSlot(konteks, active)
    }

    // Jendela pantau episode baru Viu dipasang dari jadwal tayang terbaru lewat
    // repositori Running Man yang sama, supaya tidak ada unduhan ganda saat
    // aplikasi dibuka.
    LaunchedEffect(repositoriRunningMan) {
        PengingatViu.pastikan(konteks, repositoriRunningMan)
    }

    // Isi beranda Running Man dipanaskan sekali di sini, jadi saat tabnya
    // ditekan isinya sudah siap dan tidak ada kerangka yang sempat tampil.
    // Mesin tanggal dan zonanya ikut dipanaskan di luar thread utama, karena
    // pemakaian pertamanya memakan ratusan milidetik dan tidak boleh jatuh di
    // frame yang sama dengan animasi perpindahan tabnya.
    LaunchedEffect(repositoriRunningMan) {
        launch(Dispatchers.Default) { panaskanRunningMan() }
        try {
            val isi = repositoriRunningMan.muat()

            // Lonceng pengingat tayang menyala bawaan: di sini pengingat episode
            // terbaru dipasang sendiri, jadi pemakainya tidak perlu menekan
            // loncengnya lebih dulu. Waktunya sekalian ditimpa dengan jadwal
            // terbaru, sama seperti yang terjadi saat loncengnya ditekan.
            // Pilihan pemakai untuk melepasnya disimpan, jadi pembukaan
            // berikutnya tidak memasangnya lagi. Jadwal yang jam tayangnya
            // sudah lewat dilewati, bukan dipasang: alarmnya akan langsung
            // berbunyi dan terulang tiap aplikasi dibuka.
            if (PilihanPengingat.nyala(konteks) && masihDiDepan(isi.jadwal)) {
                PengingatTayang.jadwalkan(konteks, isi.jadwal)
                pengingatAktif = true
            }
        } catch (batal: CancellationException) {
            throw batal
        } catch (_: Exception) {
            // Pemanasan yang gagal tidak perlu dilaporkan: layarnya membaca
            // ulang sendiri saat tabnya dibuka dan menampilkan keadaan gagalnya.
        }
    }

    // Lonceng di kartu jadwal: tekanan pertama memasang pengingat untuk episode
    // yang sedang tampil, tekanan berikutnya melepasnya. Jadwalnya ikut dari
    // kartu, jadi tanggal yang dipasang selalu yang terlihat di layar.
    // Pilihannya ikut disimpan supaya lonceng yang dimatikan tidak menyala lagi
    // sendiri saat aplikasi dibuka berikutnya.
    val ubahPengingat: (Jadwal) -> Unit = { jadwal ->
        if (pengingatAktif) {
            PengingatTayang.batalkan(konteks)
            PilihanPengingat.simpan(konteks, nyala = false)
            pengingatAktif = false
        } else {
            PengingatTayang.jadwalkan(konteks, jadwal)
            PilihanPengingat.simpan(konteks, nyala = true)
            pengingatAktif = true

            // Tanpa izin alarm tepat waktu alarmnya bisa telat sampai sekitar
            // satu jam. Izinnya tidak bisa diminta dari dalam aplikasi, jadi
            // pemakainya cukup diberi tahu lewat pesan sebentar.
            if (!PengingatTayang.bolehTepat(konteks)) {
                scope.launch { snackbar.showSnackbar(izinKurang) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                konteks.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Halaman riwayat ditutup lewat tombol kembali sistem.
    BackHandler(enabled = bukaAktivitas) { bukaAktivitas = false }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(
                title = if (bukaAktivitas) {
                    stringResource(R.string.aktivitas_judul)
                } else {
                    stringResource(navLabels[active])
                },
                activities = aktivitasHeader,
                onMarkAllRead = { RiwayatAktivitas.tandaiSemua(konteks) },
                onOpenHistory = { bukaAktivitas = true },
            )

            Box(Modifier.weight(1f)) {
                if (bukaAktivitas) {
                    AktivitasScreen(
                        aktivitas = riwayat,
                        onTandaiSemua = { RiwayatAktivitas.tandaiSemua(konteks) },
                        onHapus = { RiwayatAktivitas.hapus(konteks, it) },
                        onKosongkan = { RiwayatAktivitas.kosongkan(konteks) },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (active == SearchSlot) {
                    SearchScreen(
                        query = query,
                        onQueryChange = { query = it },
                        panelOpen = panelOpen,
                        onPanelClose = { panelOpen = false },
                        onResultClick = {
                            scope.launch { snackbar.showSnackbar(notAvailable) }
                        },
                    )
                } else if (active == RunningManSlot) {
                    RunningManScreen(
                        repositori = repositoriRunningMan,
                        repositoriKlip = repositoriKlip,
                        repositoriViu = repositoriViu,
                        repositoriAbyss = repositoriAbyss,
                        repositoriLabel = repositoriLabel,
                        repositoriSbs = repositoriSbs,
                        pengingatAktif = pengingatAktif,
                        onTogglePengingat = ubahPengingat,
                        bukaViuAwal = bukaViuAwal,
                        onBukaViuAwalDipakai = { bukaViuAwal = false },
                        ingatHalaman = ingatHalaman,
                        ingatGulir = ingatGulir,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (active == SettingsSlot) {
                    SettingsScreen(
                        ingatHalaman = ingatHalaman,
                        ingatGulir = ingatGulir,
                        onIngatHalamanChange = {
                            ingatHalaman = it
                            SetelanIngat.simpanHalaman(konteks, it)
                        },
                        onIngatGulirChange = {
                            ingatGulir = it
                            SetelanIngat.simpanGulir(konteks, it)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (active == HomeSlot) {
                    BerandaScreen(Modifier.fillMaxSize())
                } else {
                    Placeholder(Modifier.fillMaxSize())
                }

                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            BottomNav(
                active = active,
                onSelect = { index ->
                    // Menekan slot navbar menutup halaman riwayat lebih dulu.
                    bukaAktivitas = false
                    // Menekan slot Cari saat sudah di layar Cari membuka panel
                    // ketik; dari slot lain hanya berpindah ke layarnya.
                    if (index == SearchSlot && active == SearchSlot) {
                        panelOpen = true
                    } else {
                        active = index
                        panelOpen = false
                    }
                },
            )
        }
    }
}

@Preview
@Composable
private fun ShellPreview() {
    Theme { Shell() }
}
