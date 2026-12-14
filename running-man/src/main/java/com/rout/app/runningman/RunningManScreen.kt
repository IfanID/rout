package com.rout.app.runningman

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rout.app.data.lokasi.LokasiTerakhir
import com.rout.app.data.runningman.RunningManRepositori
import com.rout.app.data.runningman.TerakhirDitonton
import com.rout.app.data.runningman.abyss.AbyssRepositori
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.data.runningman.label.LabelRepositori
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.data.runningman.viu.ViuRepositori
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.data.runningman.sbs.vod.SbsVodRepositori
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.Jadwal
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.rout.app.runningman.beranda.IndexPage
import com.rout.app.runningman.beranda.KerangkaBeranda
import com.rout.app.runningman.detail.DetailPage
import com.rout.app.runningman.episode.EpisodePage
import com.rout.app.runningman.episode.StreamingPage
import com.rout.app.runningman.klip.ClipPage
import com.rout.app.runningman.klip.PreviewPage
import com.rout.app.runningman.sbs.SbsEpisodePage
import com.rout.app.runningman.sbs.SbsPlayerScreen
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.RunningManSort
import com.rout.app.runningman.ui.SebabGagal
import com.rout.app.runningman.ui.pesanGagal
import com.rout.app.runningman.ui.rincianGagal
import com.rout.app.runningman.ui.sebabGagal
import com.rout.app.runningman.viu.ViuEpisodePage
import com.rout.app.runningman.viu.ViuPlayerScreen

// Rute internal modul. Modul ini tidak memakai navigasi milik app: seluruh
// perpindahan halaman Running Man hidup di sini, sehingga app hanya perlu
// memanggil satu pintu masuk.
private const val RuteIndex = "index"
private const val RuteDetail = "detail"
private const val RuteEpisode = "episode"
private const val RuteStreaming = "streaming"
private const val RutePreview = "preview"
private const val RuteKlip = "klip"
private const val RuteViu = "viu"
private const val RuteViuTonton = "viu-tonton"
private const val RuteSbs = "sbs"
private const val RuteSbsTonton = "sbs-tonton"

/**
 * Penyimpan daftar episode yang sedang ditonton.
 *
 * Daftarnya dibawa dari halaman Episode by.viu dan ditahan di keadaan rute,
 * jadi layar menontonnya tidak membaca ulang dari Viu. Ikut disimpan supaya
 * daftar itu tidak hilang kalau proses aplikasinya dibunuh.
 */
private val SaverDaftarViuTonton = listSaver<List<EpisodeViu>, EpisodeViu>(
    save = { it },
    restore = { it },
)

/**
 * Penyimpan daftar arsip SBS yang sedang ditonton.
 *
 * Sama seperti daftar Viu: daftarnya dibawa dari halaman daftar arsip dan
 * ditahan di keadaan rute, jadi layar menonton tidak mengunduh ulang belasan
 * permintaan tahunan dari SBS.
 */
private val SaverDaftarSbsTonton = listSaver<List<EpisodeSbs>, EpisodeSbs>(
    save = { it },
    restore = { it },
)

/**
 * Rute yang aman dipulihkan dari simpanan.
 *
 * Halaman yang butuh data bawaan (pemutar, halaman tonton yang membawa daftar,
 * klip yang butuh id) dipetakan ke halaman induknya supaya membuka aplikasi
 * tidak menahan pemakai di layar tanpa isi. Nama yang tidak dikenal kembali ke
 * beranda.
 */
private fun ruteDipulihkan(tersimpan: String): String = when (tersimpan) {
    RuteIndex, RuteDetail, RuteEpisode, RutePreview, RuteViu, RuteSbs -> tersimpan
    RuteStreaming -> RuteEpisode
    RuteViuTonton -> RuteViu
    RuteSbsTonton -> RuteSbs
    RuteKlip -> RutePreview
    else -> RuteIndex
}

/** Nama urutan yang dikenal, atau urutan bawaan kalau namanya tidak cocok. */
private fun urutanDipulihkan(tersimpan: String): String =
    RunningManSort.entries.firstOrNull { it.name == tersimpan }?.name
        ?: RunningManSort.TERBARU.name

/** Keadaan pembacaan isi halaman Running Man. */
private sealed interface KeadaanIsi {
    data object Memuat : KeadaanIsi
    data class Siap(val isi: IsiRunningMan) : KeadaanIsi
    data class Gagal(val sebab: SebabGagal) : KeadaanIsi
}

/**
 * Seluruh bagian Running Man: delapan halaman dengan navigasi sendiri.
 *
 * Isi Running Man dibaca satu kali lewat [repositori], lalu diteruskan ke setiap
 * halaman sebagai satu nilai. Selama pembacaan belum selesai halaman diganti
 * keadaan memuat, dan kegagalannya diberi tombol coba lagi, bukan layar kosong.
 *
 * Daftar episode Viu dibaca terpisah lewat [repositoriViu], dan baru dibaca saat
 * halaman Viu yang dibuka. Kalau ikut dibaca di sini, membuka beranda Running
 * Man selalu menunggu dua sumber sekaligus.
 *
 * Daftar episode abyss juga terpisah lewat [repositoriAbyss], dan baru dibaca
 * saat halaman daftar episode atau halaman menontonnya dibuka. Alasannya sama
 * dengan Viu: beranda tidak boleh ikut menunggu unduhan yang panjang.
 *
 * Arsip klip juga terpisah lewat [repositoriKlip]. Sumbernya arsip SBS yang
 * panjang dan dibaca sepotong-sepotong saat bagian klipnya digulir, jadi
 * bagiannya punya keadaan memuat dan gagalnya sendiri dan tidak ikut menahan
 * beranda.
 *
 * Keadaan pengingat tayang tidak dibaca modul ini: modul tidak mengenal
 * `AlarmManager` maupun simpanan pengaturan app. [pengingatAktif] dan
 * [onTogglePengingat] datang dari app, yang memegang pengingatnya.
 *
 * [bukaViuAwal] juga datang dari app: kartu notifikasi episode baru memintanya
 * true supaya halaman Episode by.viu langsung terbuka. Setelah dipakai,
 * [onBukaViuAwalDipakai] dipanggil agar permintaannya tidak terulang.
 *
 * [ingatHalaman] dan [ingatGulir] datang dari saklar di layar Pengaturan.
 * [ingatHalaman] memulihkan halaman terakhir saat aplikasi dibuka ulang, dan
 * [ingatGulir] menyimpan posisi gulir Arsip Episode, Episode by.viu, dan Arsip
 * SBS sampai aplikasi ditutup.
 */
@Composable
fun RunningManScreen(
    repositori: RunningManRepositori,
    repositoriKlip: KlipRepositori,
    repositoriViu: ViuRepositori,
    repositoriAbyss: AbyssRepositori,
    repositoriLabel: LabelRepositori,
    repositoriSbs: SbsVodRepositori,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
    bukaViuAwal: Boolean = false,
    onBukaViuAwalDipakai: () -> Unit = {},
    ingatHalaman: Boolean = false,
    ingatGulir: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // Menaikkan angka ini memaksa pembacaan diulang dari tombol coba lagi.
    var percobaan by remember { mutableIntStateOf(0) }

    // Isi terakhir yang sudah dibaca dipakai sebagai keadaan awal, jadi kembali
    // ke tab ini langsung menampilkan isinya, bukan menyusun kerangka dulu.
    val keadaan by produceState<KeadaanIsi>(
        initialValue = repositori.salinanTerakhir()
            ?.let { KeadaanIsi.Siap(it) }
            ?: KeadaanIsi.Memuat,
        repositori,
        percobaan,
    ) {
        // Kerangka hanya dipasang kalau belum ada isi yang bisa ditampilkan.
        // Kalau sudah ada, pembacaan ulangnya berjalan tanpa mengubah layar.
        if (value !is KeadaanIsi.Siap) value = KeadaanIsi.Memuat
        value = try {
            KeadaanIsi.Siap(repositori.muat())
        } catch (tertunda: CancellationException) {
            // Pembatalan bukan kegagalan: layarnya ditinggalkan, jadi coroutine-nya
            // harus benar-benar berhenti, bukan berganti jadi keadaan gagal.
            throw tertunda
        } catch (e: Exception) {
            KeadaanIsi.Gagal(sebabGagal(e))
        }
    }

    when (val sekarang = keadaan) {
        KeadaanIsi.Memuat -> IsiMemuat(
            pesan = stringResource(R.string.rm_memuat),
            modifier = modifier,
            kerangka = { KerangkaBeranda() },
        )
        is KeadaanIsi.Gagal -> IsiGagal(
            pesan = pesanGagal(sekarang.sebab, stringResource(R.string.rm_gagal)),
            onCobaLagi = { percobaan++ },
            modifier = modifier,
            detail = rincianGagal(sekarang.sebab),
        )
        is KeadaanIsi.Siap -> IsiSiap(
            isi = sekarang.isi,
            repositoriKlip = repositoriKlip,
            repositoriViu = repositoriViu,
            repositoriAbyss = repositoriAbyss,
            repositoriLabel = repositoriLabel,
            repositoriSbs = repositoriSbs,
            pengingatAktif = pengingatAktif,
            onTogglePengingat = onTogglePengingat,
            bukaViuAwal = bukaViuAwal,
            onBukaViuAwalDipakai = onBukaViuAwalDipakai,
            ingatHalaman = ingatHalaman,
            ingatGulir = ingatGulir,
            modifier = modifier,
        )
    }
}

/**
 * Isi yang sudah siap, beserta rute dan argumennya.
 *
 * Rute dan argumennya disimpan lewat `rememberSaveable`, jadi memutar layar
 * atau berpindah slot navbar lalu kembali tidak melempar pemakai ke halaman
 * pertama. Saat saklar "ingat halaman" menyala, nilai terakhirnya dikembalikan
 * lagi saat aplikasi dibuka ulang.
 */
@Composable
private fun IsiSiap(
    isi: IsiRunningMan,
    repositoriKlip: KlipRepositori,
    repositoriViu: ViuRepositori,
    repositoriAbyss: AbyssRepositori,
    repositoriLabel: LabelRepositori,
    repositoriSbs: SbsVodRepositori,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
    bukaViuAwal: Boolean,
    onBukaViuAwalDipakai: () -> Unit,
    ingatHalaman: Boolean,
    ingatGulir: Boolean,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current

    // Nomor episode terakhir yang dibuka, satu per sumber. Dibaca sekali saat
    // layar ini hidup, lalu diperbarui di titik episode itu dibuka, supaya
    // penandanya sudah benar begitu pemakainya kembali ke daftar.
    var terakhirAbyss by remember { mutableStateOf(TerakhirDitonton.abyss(konteks)) }
    var terakhirViu by remember { mutableStateOf(TerakhirDitonton.viu(konteks)) }
    var terakhirSbs by remember { mutableStateOf(TerakhirDitonton.sbs(konteks)) }

    fun catatTerakhirAbyss(nomor: Int) {
        terakhirAbyss = nomor
        TerakhirDitonton.simpanAbyss(konteks, nomor)
    }

    fun catatTerakhirViu(nomor: Int) {
        terakhirViu = nomor
        TerakhirDitonton.simpanViu(konteks, nomor)
    }

    fun catatTerakhirSbs(mdaId: String) {
        terakhirSbs = mdaId
        TerakhirDitonton.simpanSbs(konteks, mdaId)
    }

    // Halaman dan urutan terakhir dibaca dari simpanan saat saklar "ingat
    // halaman" menyala, supaya membuka aplikasi lagi kembali ke tempat terakhir.
    var rute by rememberSaveable {
        mutableStateOf(if (ingatHalaman) ruteDipulihkan(LokasiTerakhir.rute(konteks)) else RuteIndex)
    }
    var argumen by rememberSaveable {
        mutableStateOf(if (ingatHalaman) LokasiTerakhir.argumen(konteks) else "")
    }
    var urutanNama by rememberSaveable {
        mutableStateOf(
            if (ingatHalaman) {
                urutanDipulihkan(LokasiTerakhir.urutan(konteks))
            } else {
                RunningManSort.TERBARU.name
            },
        )
    }
    val urutan = RunningManSort.valueOf(urutanNama)

    // Rute dan urutannya dicatat di sini, bukan di layar, karena IsiSiap hidup
    // selama layar Running Man terbuka. Penulisannya ikut saklarnya.
    LaunchedEffect(rute, argumen, ingatHalaman) {
        if (ingatHalaman) LokasiTerakhir.simpanRute(konteks, rute, argumen)
    }
    LaunchedEffect(urutanNama, ingatHalaman) {
        if (ingatHalaman) LokasiTerakhir.simpanUrutan(konteks, urutanNama)
    }

    // Posisi gulir daftar episode diangkat ke sini supaya bertahan saat rute
    // berganti. IsiSiap tetap hidup selama layar Running Man terbuka, jadi
    // kembali dari pemutar menempatkan daftar persis di titik gulir terakhir.
    // Saat saklar "ingat gulir" menyala, posisinya juga dibaca dari simpanan
    // supaya bertahan setelah aplikasi ditutup.
    val gulirEpisode = rememberScrollState(
        initial = if (ingatGulir) LokasiTerakhir.gulirEpisode(konteks) else 0,
    )

    // Posisi gulir daftar Viu diangkat dengan cara yang sama supaya kembali dari
    // pemutar Viu tidak melempar pemakai ke atas daftar.
    val posisiViu = if (ingatGulir) LokasiTerakhir.gulirViu(konteks) else 0 to 0
    val gulirViu = rememberLazyListState(
        initialFirstVisibleItemIndex = posisiViu.first,
        initialFirstVisibleItemScrollOffset = posisiViu.second,
    )

    // Posisi gulir arsip SBS diangkat dengan cara yang sama supaya kembali dari
    // pemutarnya tidak melempar pemakai ke atas daftar.
    val posisiSbs = if (ingatGulir) LokasiTerakhir.gulirSbs(konteks) else 0 to 0
    val gulirSbs = rememberLazyListState(
        initialFirstVisibleItemIndex = posisiSbs.first,
        initialFirstVisibleItemScrollOffset = posisiSbs.second,
    )

    // Perubahan gulir ditulis dengan jeda singkat supaya tidak menulis tiap
    // piksel, dan hanya saat saklarnya menyala.
    LaunchedEffect(gulirEpisode, ingatGulir) {
        if (!ingatGulir) return@LaunchedEffect
        snapshotFlow { gulirEpisode.value }.collectLatest { offset ->
            delay(300)
            LokasiTerakhir.simpanGulirEpisode(konteks, offset)
        }
    }
    LaunchedEffect(gulirViu, ingatGulir) {
        if (!ingatGulir) return@LaunchedEffect
        snapshotFlow {
            gulirViu.firstVisibleItemIndex to gulirViu.firstVisibleItemScrollOffset
        }.collectLatest { (index, offset) ->
            delay(300)
            LokasiTerakhir.simpanGulirViu(konteks, index, offset)
        }
    }
    LaunchedEffect(gulirSbs, ingatGulir) {
        if (!ingatGulir) return@LaunchedEffect
        snapshotFlow {
            gulirSbs.firstVisibleItemIndex to gulirSbs.firstVisibleItemScrollOffset
        }.collectLatest { (index, offset) ->
            delay(300)
            LokasiTerakhir.simpanGulirSbs(konteks, index, offset)
        }
    }

    // Daftar dan nomor episode Viu yang sedang ditonton. Ditahan di sini supaya
    // layar menonton tidak mengunduh ulang daftar dari Viu setiap kali dibuka.
    var daftarViuTonton by rememberSaveable(stateSaver = SaverDaftarViuTonton) {
        mutableStateOf(emptyList<EpisodeViu>())
    }
    var nomorViuTonton by rememberSaveable { mutableStateOf(0) }

    // Daftar arsip SBS dan id episode yang sedang ditonton. Alasannya sama
    // dengan Viu: daftarnya panjang dan mahal diunduh, jadi ditahan di sini.
    var daftarSbsTonton by rememberSaveable(stateSaver = SaverDaftarSbsTonton) {
        mutableStateOf(emptyList<EpisodeSbs>())
    }
    var mdaSbsTonton by rememberSaveable { mutableStateOf("") }

    // Episode yang dinaikkan ke layar begitu daftar Arsip SBS hidup lagi, yaitu
    // episode yang barusan dibuka dari sini. Diset saat membukanya, lalu dilepas
    // halaman daftar setelah lompatannya jalan, supaya sekali saja. Cuma di
    // memori, karena lompatan ini tidak perlu bertahan lebih lama dari pemutar.
    var lompatSbs by remember { mutableStateOf<String?>(null) }

    // Sama untuk daftar Episode by.viu, dengan nomor episode sebagai penandanya.
    var lompatViu by remember { mutableStateOf<Int?>(null) }

    fun buka(ruteBaru: String, arg: String = "") {
        rute = ruteBaru
        argumen = arg
    }

    // Permintaan dari kartu notifikasi episode baru: buka halaman Episode by.viu
    // sekali, lalu bersihkan permintaannya di app.
    LaunchedEffect(bukaViuAwal) {
        if (bukaViuAwal) {
            buka(RuteViu)
            onBukaViuAwalDipakai()
        }
    }

    // Tombol kembali sistem menutup halaman bertingkat, bukan keluar dari
    // aplikasi. Saat sudah di beranda, biarkan app yang menanganinya.
    BackHandler(enabled = rute != RuteIndex) {
        buka(
            when (rute) {
                RuteDetail -> RuteIndex
                RuteEpisode -> RuteIndex
                RuteStreaming -> RuteEpisode
                RutePreview -> RuteIndex
                RuteKlip -> RutePreview
                RuteViu -> RuteIndex
                RuteViuTonton -> RuteViu
                RuteSbs -> RuteIndex
                RuteSbsTonton -> RuteSbs
                else -> RuteIndex
            },
        )
    }

    val gantiUrutan: (RunningManSort) -> Unit = { urutanNama = it.name }

    when (rute) {
        RuteDetail -> DetailPage(
            isi = isi,
            modifier = modifier,
            onBack = { buka(RuteIndex) },
        )

        RuteEpisode -> EpisodePage(
            repositori = repositoriAbyss,
            repositoriLabel = repositoriLabel,
            scrollState = gulirEpisode,
            modifier = modifier,
            onBack = { buka(RuteIndex) },
            onOpenEpisode = { nomor ->
                catatTerakhirAbyss(nomor)
                buka(RuteStreaming, nomor.toString())
            },
            terakhir = terakhirAbyss,
        )

        RuteStreaming -> StreamingPage(
            repositori = repositoriAbyss,
            modifier = modifier,
            nomor = argumen.toIntOrNull() ?: isi.jadwal.nomor,
            onBack = { buka(RuteEpisode) },
            onOpenEpisode = { nomor ->
                catatTerakhirAbyss(nomor)
                buka(RuteStreaming, nomor.toString())
            },
        )

        RutePreview -> PreviewPage(
            repositori = repositoriKlip,
            modifier = modifier,
            urutan = urutan,
            onSortChange = gantiUrutan,
            onBack = { buka(RuteIndex) },
            onOpenClip = { id -> buka(RuteKlip, id) },
        )

        RuteKlip -> ClipPage(
            repositori = repositoriKlip,
            modifier = modifier,
            id = argumen,
            onBack = { buka(RutePreview) },
            onOpenClip = { id -> buka(RuteKlip, id) },
        )

        RuteViu -> ViuEpisodePage(
            repositori = repositoriViu,
            listState = gulirViu,
            modifier = modifier,
            onBack = { buka(RuteIndex) },
            // Menonton berjalan di dalam shell, jadi header dan navbar Rout tetap
            // tampil seperti halaman menonton abyss. Daftar penuh ditahan di
            // keadaan rute supaya layar menonton tidak membaca ulang dari Viu.
            onOpenEpisode = { episode, daftar ->
                catatTerakhirViu(episode.nomor)
                daftarViuTonton = daftar
                nomorViuTonton = episode.nomor
                lompatViu = episode.nomor
                buka(RuteViuTonton)
            },
            terakhir = terakhirViu,
            lompatKe = lompatViu,
            onLompatSelesai = { lompatViu = null },
        )

        RuteViuTonton -> if (daftarViuTonton.any { it.nomor == nomorViuTonton }) {
            ViuPlayerScreen(
                repositori = repositoriViu,
                daftar = daftarViuTonton,
                nomor = nomorViuTonton,
                onClose = { buka(RuteViu) },
                // Pindah episode di dalam pemutar ikut dicatat sebagai episode
                // terakhir, sekaligus jadi titik mendarat saat daftar dibuka
                // lagi, sama seperti pemutar SBS.
                onPindah = { nomor ->
                    catatTerakhirViu(nomor)
                    lompatViu = nomor
                },
                modifier = modifier,
            )
        } else {
            // Daftarnya kosong, misalnya saat keadaan rute dipulihkan tanpa
            // daftarnya ikut kembali: kembali ke halaman daftar, bukan menahan
            // pemakai di layar menonton yang tidak punya apa-apa.
            LaunchedEffect(Unit) { buka(RuteViu) }
        }

        RuteSbs -> SbsEpisodePage(
            repositori = repositoriSbs,
            listState = gulirSbs,
            modifier = modifier,
            onBack = { buka(RuteIndex) },
            // Layar menontonnya memakai kerangka Rout yang sama, dan daftar
            // penuh ditahan di keadaan rute supaya tidak diunduh ulang dari SBS.
            onOpenEpisode = { episode, daftar ->
                catatTerakhirSbs(episode.mdaId)
                daftarSbsTonton = daftar
                mdaSbsTonton = episode.mdaId
                lompatSbs = episode.mdaId
                buka(RuteSbsTonton)
            },
            terakhir = terakhirSbs,
            lompatKe = lompatSbs,
            onLompatSelesai = { lompatSbs = null },
        )

        RuteSbsTonton -> if (daftarSbsTonton.any { it.mdaId == mdaSbsTonton }) {
            SbsPlayerScreen(
                repositori = repositoriSbs,
                daftar = daftarSbsTonton,
                mdaId = mdaSbsTonton,
                onClose = { buka(RuteSbs) },
                // Pindah episode di dalam pemutar ikut dicatat sebagai episode
                // terakhir, sekaligus jadi titik mendarat saat daftar dibuka
                // lagi: pemakai kembali ke episode yang terakhir ditonton,
                // bukan yang pertama dibuka dari daftar.
                onPindah = { mdaId ->
                    catatTerakhirSbs(mdaId)
                    lompatSbs = mdaId
                },
                modifier = modifier,
            )
        } else {
            // Daftarnya kosong, misalnya saat keadaan rute dipulihkan tanpa
            // daftarnya ikut kembali: kembali ke halaman daftar, bukan menahan
            // pemakai di layar menonton yang tidak punya apa-apa.
            LaunchedEffect(Unit) { buka(RuteSbs) }
        }

        else -> IndexPage(
            isi = isi,
            repositoriKlip = repositoriKlip,
            modifier = modifier,
            urutan = urutan,
            onSortChange = gantiUrutan,
            onOpenDetail = { buka(RuteDetail) },
            onOpenEpisode = { buka(RuteEpisode) },
            onOpenPreview = { buka(RutePreview) },
            onOpenClip = { id -> buka(RuteKlip, id) },
            onOpenViu = { buka(RuteViu) },
            onOpenSbs = { buka(RuteSbs) },
            pengingatAktif = pengingatAktif,
            onTogglePengingat = onTogglePengingat,
        )
    }
}
