package com.rout.app.runningman

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rout.app.data.runningman.RunningManRepositori
import com.rout.app.data.runningman.abyss.AbyssRepositori
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.data.runningman.label.LabelRepositori
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.data.runningman.viu.ViuRepositori
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.Jadwal
import kotlin.coroutines.cancellation.CancellationException
import com.rout.app.runningman.beranda.IndexPage
import com.rout.app.runningman.beranda.KerangkaBeranda
import com.rout.app.runningman.detail.DetailPage
import com.rout.app.runningman.episode.EpisodePage
import com.rout.app.runningman.episode.StreamingPage
import com.rout.app.runningman.klip.ClipPage
import com.rout.app.runningman.klip.PreviewPage
import com.rout.app.runningman.ui.IsiGagal
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.RunningManSort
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

/** Keadaan pembacaan isi halaman Running Man. */
private sealed interface KeadaanIsi {
    data object Memuat : KeadaanIsi
    data class Siap(val isi: IsiRunningMan) : KeadaanIsi
    data object Gagal : KeadaanIsi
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
 */
@Composable
fun RunningManScreen(
    repositori: RunningManRepositori,
    repositoriKlip: KlipRepositori,
    repositoriViu: ViuRepositori,
    repositoriAbyss: AbyssRepositori,
    repositoriLabel: LabelRepositori,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
    bukaViuAwal: Boolean = false,
    onBukaViuAwalDipakai: () -> Unit = {},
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
            KeadaanIsi.Gagal
        }
    }

    when (val sekarang = keadaan) {
        KeadaanIsi.Memuat -> IsiMemuat(
            pesan = stringResource(R.string.rm_memuat),
            modifier = modifier,
            kerangka = { KerangkaBeranda() },
        )
        KeadaanIsi.Gagal -> IsiGagal(
            pesan = stringResource(R.string.rm_gagal),
            onCobaLagi = { percobaan++ },
            modifier = modifier,
        )
        is KeadaanIsi.Siap -> IsiSiap(
            isi = sekarang.isi,
            repositoriKlip = repositoriKlip,
            repositoriViu = repositoriViu,
            repositoriAbyss = repositoriAbyss,
            repositoriLabel = repositoriLabel,
            pengingatAktif = pengingatAktif,
            onTogglePengingat = onTogglePengingat,
            bukaViuAwal = bukaViuAwal,
            onBukaViuAwalDipakai = onBukaViuAwalDipakai,
            modifier = modifier,
        )
    }
}

/**
 * Isi yang sudah siap, beserta rute dan argumennya.
 *
 * Rute dan argumennya disimpan lewat `rememberSaveable`, jadi memutar layar
 * atau berpindah slot navbar lalu kembali tidak melempar pemakai ke halaman
 * pertama.
 */
@Composable
private fun IsiSiap(
    isi: IsiRunningMan,
    repositoriKlip: KlipRepositori,
    repositoriViu: ViuRepositori,
    repositoriAbyss: AbyssRepositori,
    repositoriLabel: LabelRepositori,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
    bukaViuAwal: Boolean,
    onBukaViuAwalDipakai: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var rute by rememberSaveable { mutableStateOf(RuteIndex) }
    var argumen by rememberSaveable { mutableStateOf("") }
    var urutanNama by rememberSaveable { mutableStateOf(RunningManSort.TERBARU.name) }
    val urutan = RunningManSort.valueOf(urutanNama)

    // Posisi gulir daftar episode diangkat ke sini supaya bertahan saat rute
    // berganti. IsiSiap tetap hidup selama layar Running Man terbuka, jadi
    // kembali dari pemutar menempatkan daftar persis di titik gulir terakhir.
    val gulirEpisode = rememberScrollState()

    // Daftar dan nomor episode Viu yang sedang ditonton. Ditahan di sini supaya
    // layar menonton tidak mengunduh ulang daftar dari Viu setiap kali dibuka.
    var daftarViuTonton by rememberSaveable(stateSaver = SaverDaftarViuTonton) {
        mutableStateOf(emptyList<EpisodeViu>())
    }
    var nomorViuTonton by rememberSaveable { mutableStateOf(0) }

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
            onOpenEpisode = { nomor -> buka(RuteStreaming, nomor.toString()) },
        )

        RuteStreaming -> StreamingPage(
            repositori = repositoriAbyss,
            modifier = modifier,
            nomor = argumen.toIntOrNull() ?: isi.jadwal.nomor,
            onBack = { buka(RuteEpisode) },
            onOpenEpisode = { nomor -> buka(RuteStreaming, nomor.toString()) },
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
            modifier = modifier,
            onBack = { buka(RuteIndex) },
            // Menonton berjalan di dalam shell, jadi header dan navbar Rout tetap
            // tampil seperti halaman menonton abyss. Daftar penuh ditahan di
            // keadaan rute supaya layar menonton tidak membaca ulang dari Viu.
            onOpenEpisode = { episode, daftar ->
                daftarViuTonton = daftar
                nomorViuTonton = episode.nomor
                buka(RuteViuTonton)
            },
        )

        RuteViuTonton -> if (daftarViuTonton.any { it.nomor == nomorViuTonton }) {
            ViuPlayerScreen(
                daftar = daftarViuTonton,
                nomor = nomorViuTonton,
                onClose = { buka(RuteViu) },
                modifier = modifier,
            )
        } else {
            // Daftarnya kosong, misalnya saat keadaan rute dipulihkan tanpa
            // daftarnya ikut kembali: kembali ke halaman daftar, bukan menahan
            // pemakai di layar menonton yang tidak punya apa-apa.
            LaunchedEffect(Unit) { buka(RuteViu) }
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
            pengingatAktif = pengingatAktif,
            onTogglePengingat = onTogglePengingat,
        )
    }
}
