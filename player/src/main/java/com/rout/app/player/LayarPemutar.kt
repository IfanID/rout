package com.rout.app.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.view.WindowManager
import android.view.WindowInsetsController
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rout.app.data.runningman.PosisiSubtitle
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Panel pilihan yang sedang terbuka di atas pemutar. */
private enum class PanelPemutar { SUBTITLE, LAIN }

// Arah gestur geser yang sedang berjalan. Diputuskan setelah gerakan jari
// melewati ambang, supaya gerakan miring tidak langsung dikunci ke satu arah.
private const val GESER_TIDAK = 0
private const val GESER_VERTIKAL = 1
private const val GESER_CARI = 2

/** Lama menahan sebelum kecepatan naik; di bawah ini masih dianggap ketukan. */
private const val AMBANG_TAHAN_MS = 300L

// Jarak bawah teks subtitle dari tepi permukaan gambar, dalam dp. Saat kendali
// bawah tampil, subtitle cukup dinaikkan sampai duduk tepat di atas bar
// kemajuan. Bar itu berpusat 84 dp di atas tepi bawah di kotak halaman menonton
// dan 108 dp di layar penuh (dari susunan baris kendali di KendaliPemutar),
// ditambah sedikit jarak supaya teksnya tidak menempel ke garisnya.
private const val SubtitleBawahDiamRingkas = 24f
private const val SubtitleBawahDiamPenuh = 24f
private const val SubtitleBawahNaikRingkas = 94f
private const val SubtitleBawahNaikPenuh = 120f

// Tambahan jarak dari pilihan posisi subtitle pemakai. Nilainya kecil supaya
// subtitle tetap jelas di kotak halaman menonton yang pendek.
private fun tambahanPosisi(posisi: PosisiSubtitle): Float = when (posisi) {
    PosisiSubtitle.RENDAH -> 0f
    PosisiSubtitle.SEDANG -> 16f
    PosisiSubtitle.TINGGI -> 32f
}

/**
 * Layar pemutar Arsip Episode, memutar berkas abyss di perangkat sendiri.
 *
 * Pemutar memakai satu permukaan gambar ExoPlayer. Di kotak halaman menonton
 * ia tampil seukuran kotaknya dengan kendali ringkas; saat layar penuh dipilih
 * dari menu opsi lain, permukaan yang sama dipindahkan ke jendela penuh
 * sehingga putarnya tidak pernah terputus dan tidak ada pemutar kedua.
 *
 * Gestur mengikuti pemutar VLC: geser mendatar untuk melompat, geser vertikal
 * di sisi kanan untuk volume dan di sisi kiri untuk kecerahan, ketuk ganda di
 * tepi untuk melompat, dan tahan layar untuk mempercepat video sementara
 * dengan pil kecepatan di atas tengah. Masing-masing bisa dimatikan di panel
 * Setelan pemutar.
 */
@Composable
fun LayarPemutar(
    pemutar: PemutarMedia,
    onKembali: () -> Unit,
    onCadangan: () -> Unit,
    teksCadangan: String,
    modifier: Modifier = Modifier,
    terjemahan: TerjemahanPemutar? = null,
    /** Pesan singkat yang tampil sebentar di atas gambar, misalnya hasil pemasangan subtitle. */
    pesan: String? = null,
    /** Membuka pemilih berkas subtitle dari perangkat; null berarti tidak ada. */
    onPilihBerkasSubtitle: (() -> Unit)? = null,
) {
    val konteks = LocalContext.current
    val aktifitas = remember(konteks) { aktifitasDari(konteks) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val keadaan = pemutar.keadaan

    // Orientasi dibaca dari setelan pemutar, bukan state lokal, supaya pilihan
    // dari tombol siklus di bar dan dari panel setelan selalu sinkron.
    val orientasi = keadaan.setelan.orientasi
    var penuh by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<PanelPemutar?>(null) }
    var petunjuk by remember { mutableStateOf<String?>(null) }
    var petunjukTampil by remember { mutableStateOf<String?>(null) }
    var hostKotak by remember { mutableStateOf<ViewGroup?>(null) }

    // Keadaan tahan layar. Kecepatan sebelum tahan diingat supaya pelepasannya
    // kembali ke setelan pemakai, bukan selalu ke 1x.
    var cepatAktif by remember { mutableStateOf(false) }
    var kecepatanSebelumCepat by remember { mutableStateOf(1f) }

    val mulaiCepat: () -> Unit = {
        if (!keadaan.terkunci) {
            kecepatanSebelumCepat = keadaan.kecepatan
            pemutar.aturKecepatan(keadaan.setelan.kecepatanTahan)
            cepatAktif = true
        }
    }

    val akhiriCepat: () -> Unit = {
        if (cepatAktif) {
            pemutar.aturKecepatan(kecepatanSebelumCepat)
            cepatAktif = false
        }
    }

    // Jaring pengaman kalau peristiwa pelepasan jari hilang: kecepatan
    // dikembalikan setelah semenit. Tidak dipendekkan karena tahan layar
    // memang boleh dipakai lama.
    LaunchedEffect(cepatAktif) {
        if (!cepatAktif) return@LaunchedEffect
        delay(60_000)
        if (cepatAktif) {
            pemutar.aturKecepatan(kecepatanSebelumCepat)
            cepatAktif = false
        }
    }

    // Pemutaran dimulai saat layar terbuka, dan sumber dayanya dilepas saat
    // layar ditutup. Penutupan menyimpan posisi terakhir lebih dulu.
    LaunchedEffect(pemutar) { pemutar.mulai() }
    DisposableEffect(pemutar) {
        onDispose { pemutar.tutup() }
    }

    // Orientasi hanya dikunci saat layar penuh. Di kotak halaman menonton,
    // pemutar tidak memutar seluruh aplikasi: kotak 16:9 tetap di tempatnya dan
    // halaman di bawahnya tidak ikut terhimpit. Saat layar penuh dibuka, mode
    // otomatis memilih lanskap atau potret dari bentuk video yang sudah
    // dikoreksi mesin pemutar.
    DisposableEffect(penuh, orientasi, keadaan.lebarVideo, keadaan.tinggiVideo) {
        aktifitas?.requestedOrientation = if (penuh) {
            orientasi.layarUntuk(keadaan.lebarVideo, keadaan.tinggiVideo)
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {}
    }
    DisposableEffect(Unit) {
        onDispose {
            aktifitas?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Layar tetap menyala selama pemutar terbuka.
    DisposableEffect(aktifitas) {
        val jendela = aktifitas?.window
        jendela?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { jendela?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Video dijeda saat aplikasi ditinggalkan, lalu dilanjutkan kalau tadi
    // memang sedang berjalan. Pause yang disengaja pemakai tidak dilanjutkan.
    DisposableEffect(lifecycle) {
        val pengamat = LifecycleEventObserver { _, peristiwa ->
            when (peristiwa) {
                Lifecycle.Event.ON_STOP -> pemutar.jeda()
                Lifecycle.Event.ON_START -> pemutar.lanjutSetelahKembali()
                else -> Unit
            }
        }
        lifecycle.addObserver(pengamat)
        onDispose { lifecycle.removeObserver(pengamat) }
    }

    // Kecerahan layar dikembalikan ke setelan awal saat pemutar ditutup,
    // kecuali pemakai memilih menyimpan kecerahan yang sudah diatur.
    val kecerahanAwal = remember { aktifitas?.window?.attributes?.screenBrightness ?: -1f }
    DisposableEffect(Unit) {
        onDispose {
            if (!pemutar.keadaan.setelan.simpanKecerahan) {
                aktifitas?.window?.let { jendela ->
                    val atribut = jendela.attributes
                    atribut.screenBrightness = kecerahanAwal
                    jendela.attributes = atribut
                }
            }
        }
    }

    // Saat layar penuh ditutup, permukaan gambar dipindahkan kembali ke kotak
    // halaman. View-nya hanya dibuat sekali, jadi tidak masuk lagi lewat
    // factory saat mode berubah.
    LaunchedEffect(penuh) {
        if (!penuh) hostKotak?.let { pemutar.pasangHost(it) }
    }

    // Kendali menutup sendiri saat video berjalan, kecuali saat terkunci atau
    // ada panel terbuka, supaya tombolnya tidak hilang di tengah pilihan.
    LaunchedEffect(keadaan.kendaliTampil, keadaan.diputar, keadaan.terkunci, penuh, panel) {
        if (keadaan.kendaliTampil && keadaan.diputar && !keadaan.terkunci && panel == null) {
            delay(4_000)
            if (pemutar.keadaan.kendaliTampil) pemutar.toggleKendali()
        }
    }

    // Teks petunjuk disimpan sekali lagi supaya animasi keluarnya masih punya
    // isi saat keadaan sudah kosong.
    LaunchedEffect(petunjuk) {
        if (petunjuk != null) {
            petunjukTampil = petunjuk
            delay(1_500)
            petunjuk = null
        }
    }

    // Tombol kembali menutup panel lebih dulu, lalu keluar layar penuh, baru
    // kemudian menutup pemutar.
    BackHandler(enabled = panel != null || penuh) {
        when {
            panel != null -> panel = null
            penuh -> penuh = false
        }
    }

    val bukaPanel: (PanelPemutar) -> Unit = { panel = it }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Permukaan di dalam kotak halaman menonton. View-nya dipegang sendiri
        // oleh pemutar, jadi satu instance Media3 melayani kedua mode.
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { konteksView: Context ->
                FrameLayout(konteksView).also { kotak ->
                    hostKotak = kotak
                    if (!penuh) pemutar.pasangHost(kotak)
                }
            },
            onRelease = { pemutar.lepasHost() },
        )

        LapisanKendali(
            pemutar = pemutar,
            keadaan = keadaan,
            orientasi = orientasi,
            ringkas = true,
            penuh = false,
            aktifitas = aktifitas,
            petunjuk = petunjuk,
            petunjukTampil = petunjukTampil,
            pesan = pesan,
            onKembali = onKembali,
            onBukaPanel = bukaPanel,
            onPutarJeda = { pemutar.putarJeda() },
            onPetunjuk = { petunjuk = it },
            onOrientasiBerikut = {
                pemutar.aturSetelan(
                    keadaan.setelan.copy(orientasi = keadaan.setelan.orientasi.berikutnya),
                )
            },
            onLayarPenuh = { penuh = true },
            onCadangan = onCadangan,
            teksCadangan = teksCadangan,
            cepatAktif = cepatAktif,
            onCepatMulai = mulaiCepat,
            onCepatSelesai = akhiriCepat,
        )

        // Di kotak halaman menonton, panel muncul sebagai popup yang turun dari
        // tepi bawah kotak video, bukan jendela penuh, supaya tetap dekat
        // dengan tombol yang membukanya. Jendela penuh memakai Dialog di bawah.
        if (panel != null && !penuh) {
            when (panel) {
                PanelPemutar.SUBTITLE -> PopupPanelSubtitle(
                    keadaan = keadaan,
                    onPilihSubtitle = { id ->
                        pemutar.pilihSubtitle(id)
                        panel = null
                    },
                    onPilihGaya = { gaya -> pemutar.aturGayaSubtitle(gaya) },
                    onTutup = { panel = null },
                    terjemahan = terjemahan,
                    onPilihBerkas = onPilihBerkasSubtitle,
                )

                PanelPemutar.LAIN -> PopupPanelLain(
                    keadaan = keadaan,
                    onPilihAudio = { id -> pemutar.pilihAudio(id) },
                    onPilihMutu = { indeks -> pemutar.gantiMutu(indeks) },
                    onPilihSkala = { skala -> pemutar.aturSkala(skala) },
                    onPilihKecepatan = { nilai -> pemutar.aturKecepatan(nilai) },
                    onUbahSetelan = { setelan -> pemutar.aturSetelan(setelan) },
                    onTutup = { panel = null },
                )

                null -> Unit
            }
        }
    }

    if (penuh) {
        LayarPenuhPemutar(
            pemutar = pemutar,
            keadaan = keadaan,
            orientasi = orientasi,
            aktifitas = aktifitas,
            petunjuk = petunjuk,
            petunjukTampil = petunjukTampil,
            pesan = pesan,
            onTutup = { penuh = false },
            onBukaPanel = bukaPanel,
            onPutarJeda = { pemutar.putarJeda() },
            onPetunjuk = { petunjuk = it },
            onOrientasiBerikut = {
                pemutar.aturSetelan(
                    keadaan.setelan.copy(orientasi = keadaan.setelan.orientasi.berikutnya),
                )
            },
            onCadangan = onCadangan,
            teksCadangan = teksCadangan,
            cepatAktif = cepatAktif,
            onCepatMulai = mulaiCepat,
            onCepatSelesai = akhiriCepat,
        )
    }

    // Di layar penuh, panel dibuka sebagai jendela sendiri supaya tidak
    // terhimpit permukaan gambar yang memenuhi layar.
    if (panel != null && penuh) {
        Dialog(
            onDismissRequest = { panel = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            SembunyikanBilahSistem()

            Box(Modifier.fillMaxSize()) {
                when (panel) {
                    PanelPemutar.SUBTITLE -> PanelSubtitle(
                        keadaan = keadaan,
                        onPilihSubtitle = { id ->
                            pemutar.pilihSubtitle(id)
                            panel = null
                        },
                        onPilihGaya = { gaya -> pemutar.aturGayaSubtitle(gaya) },
                        onTutup = { panel = null },
                        terjemahan = terjemahan,
                        onPilihBerkas = onPilihBerkasSubtitle,
                    )

                    PanelPemutar.LAIN -> PanelLain(
                        keadaan = keadaan,
                        onPilihAudio = { id -> pemutar.pilihAudio(id) },
                        onPilihMutu = { indeks -> pemutar.gantiMutu(indeks) },
                        onPilihSkala = { skala -> pemutar.aturSkala(skala) },
                        onPilihKecepatan = { nilai -> pemutar.aturKecepatan(nilai) },
                        onUbahSetelan = { setelan -> pemutar.aturSetelan(setelan) },
                        onTutup = { panel = null },
                    )

                    null -> Unit
                }
            }
        }
    }
}

/**
 * Jendela layar penuh pemutar. Permukaan gambar yang sudah hidup dipindahkan
 * ke sini, dan bilah sistem disembunyikan selama jendelanya terbuka.
 */
@Composable
private fun LayarPenuhPemutar(
    pemutar: PemutarMedia,
    keadaan: KeadaanPemutar,
    orientasi: OrientasiPemutar,
    aktifitas: Activity?,
    petunjuk: String?,
    petunjukTampil: String?,
    pesan: String?,
    onTutup: () -> Unit,
    onBukaPanel: (PanelPemutar) -> Unit,
    onPutarJeda: () -> Unit,
    onPetunjuk: (String) -> Unit,
    onOrientasiBerikut: () -> Unit,
    onCadangan: () -> Unit,
    teksCadangan: String,
    cepatAktif: Boolean,
    onCepatMulai: () -> Unit,
    onCepatSelesai: () -> Unit,
) {
    Dialog(
        onDismissRequest = onTutup,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        SembunyikanBilahSistem(latarHitam = true)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { konteksView: Context ->
                    FrameLayout(konteksView).also { pemutar.pasangHost(it) }
                },
            )

            LapisanKendali(
                pemutar = pemutar,
                keadaan = keadaan,
                orientasi = orientasi,
                ringkas = false,
                penuh = true,
                aktifitas = aktifitas,
                petunjuk = petunjuk,
                petunjukTampil = petunjukTampil,
                pesan = pesan,
                onKembali = onTutup,
                onBukaPanel = onBukaPanel,
                onPutarJeda = onPutarJeda,
                onPetunjuk = onPetunjuk,
                onOrientasiBerikut = onOrientasiBerikut,
                onLayarPenuh = onTutup,
                onCadangan = onCadangan,
                teksCadangan = teksCadangan,
                cepatAktif = cepatAktif,
                onCepatMulai = onCepatMulai,
                onCepatSelesai = onCepatSelesai,
            )
        }
    }
}

/**
 * Menyembunyikan bilah status dan navigasi pada jendela dialog pemutar.
 *
 * Dialog pemutar dan dialog panel sama-sama memakainya. Tanpa ini, panel yang
 * dibuka sebagai jendela kedua akan memunculkan kembali bilah sistem saat ia
 * mengambil fokus, dan tata letak kendali ikut bergeser.
 *
 * [latarHitam] diisi untuk dialog pemutar layar penuh: latar jendelanya dibuat
 * hitam pekat supaya halaman di belakangnya tidak tembus pandang. Dialog panel
 * tidak memakainya karena jendelanya memang harus tetap tembus pandang.
 */
@Composable
private fun SembunyikanBilahSistem(latarHitam: Boolean = false) {
    val pandangan = LocalView.current
    val jendelaDialog = (
        (pandangan.parent as? DialogWindowProvider)
            ?: (pandangan.parent?.parent as? DialogWindowProvider)
        )?.window

    DisposableEffect(jendelaDialog, latarHitam) {
        jendelaDialog?.let { jendela ->
            jendela.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            jendela.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (latarHitam) {
                jendela.setBackgroundDrawable(
                    android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK),
                )
            }
            jendela.insetsController?.let { kendali ->
                kendali.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                kendali.hide(android.view.WindowInsets.Type.systemBars())
            }
        }
        onDispose {}
    }
}

/**
 * Seluruh lapisan di atas permukaan gambar: gestur, HUD, petunjuk, penanda
 * muat dan galat, kunci kendali, serta panel pilihan. Dipakai bersama kotak
 * halaman menonton dan jendela layar penuh.
 */
@Composable
private fun LapisanKendali(
    pemutar: PemutarMedia,
    keadaan: KeadaanPemutar,
    orientasi: OrientasiPemutar,
    ringkas: Boolean,
    penuh: Boolean,
    aktifitas: Activity?,
    petunjuk: String?,
    petunjukTampil: String?,
    pesan: String?,
    onKembali: () -> Unit,
    onBukaPanel: (PanelPemutar) -> Unit,
    onPutarJeda: () -> Unit,
    onPetunjuk: (String) -> Unit,
    onOrientasiBerikut: () -> Unit,
    onLayarPenuh: () -> Unit,
    onCadangan: () -> Unit,
    teksCadangan: String,
    cepatAktif: Boolean,
    onCepatMulai: () -> Unit,
    onCepatSelesai: () -> Unit,
) {
    val konteks = LocalContext.current
    val kepadatan = LocalDensity.current

    // Keterangan "sambungan lambat" baru muncul setelah menunggu cukup lama,
    // supaya pemuatan yang wajar tidak diberi keterangan berlebihan.
    var lambat by remember { mutableStateOf(false) }
    LaunchedEffect(keadaan.memuat) {
        lambat = false
        if (keadaan.memuat) {
            delay(8_000)
            lambat = true
        }
    }

    // Tombol buka kunci muncul sebentar lalu hilang; pemakai mengetuk dua kali
    // untuk memunculkannya lagi. Penghitung `segarkanKunci` menandai tiap
    // permintaan muncul supaya hitungan tiga detiknya mulai dari awal lagi.
    var kunciTampil by remember { mutableStateOf(true) }
    var segarkanKunci by remember { mutableStateOf(0) }
    LaunchedEffect(keadaan.terkunci, segarkanKunci) {
        if (!keadaan.terkunci) return@LaunchedEffect
        kunciTampil = true
        delay(3_000)
        kunciTampil = false
    }

    // Lompatan dengan teks petunjuk. Dipakai tombol maju/mundur dan ketukan
    // ganda di tepi layar.
    val lompat: (Long) -> Unit = { delta ->
        val durasi = keadaan.durasi
        if (durasi > 0) {
            val target = (keadaan.posisi + delta).coerceIn(0L, durasi)
            pemutar.cariKe(target)
            val tanda = if (delta >= 0) "+" else ""
            onPetunjuk(
                konteks.getString(
                    R.string.rm_pemutar_geser,
                    "$tanda${delta / 1_000}s",
                    keWaktu(target),
                )
            )
        }
    }

    val geserTunjuk: (Long, Long) -> Unit = { lompatan, target ->
        val tanda = if (lompatan >= 0) "+" else ""
        val detik = (lompatan / 1_000f).roundToInt()
        onPetunjuk(
            konteks.getString(
                R.string.rm_pemutar_geser,
                "$tanda${detik}s",
                keWaktu(target),
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val lebarPx = with(kepadatan) { maxWidth.toPx() }
        val tinggiPx = with(kepadatan) { maxHeight.toPx() }
        val xdpi = konteks.resources.displayMetrics.xdpi

        LapisanGestur(
            modifier = Modifier.fillMaxSize(),
            terkunci = keadaan.terkunci,
            cepatAktif = cepatAktif,
            lebarPx = lebarPx,
            tinggiPx = tinggiPx,
            xdpi = xdpi,
            posisi = keadaan.posisi,
            durasi = keadaan.durasi,
            setelan = keadaan.setelan,
            onTap = { pemutar.toggleKendali() },
            onKetukDuaKunci = { segarkanKunci++ },
            onPutarJeda = onPutarJeda,
            onCepatMulai = onCepatMulai,
            onCepatSelesai = onCepatSelesai,
            onLompat = lompat,
            onGeserTunjuk = geserTunjuk,
            onGeserSelesai = { target -> pemutar.cariKe(target) },
            onAmbilVolume = { pemutar.volumeSistemPersen() },
            onVolume = { persen ->
                pemutar.aturVolumeSistemPersen(persen)
                onPetunjuk(
                    konteks.getString(R.string.rm_pemutar_volume, pemutar.volumeSistemPersen())
                )
            },
            onKecerahan = { delta ->
                aktifitas?.window?.let { jendela ->
                    val atribut = jendela.attributes
                    val kini = if (atribut.screenBrightness < 0f) {
                        0.5f
                    } else {
                        atribut.screenBrightness
                    }
                    val target = (kini + delta).coerceIn(0.01f, 1f)
                    atribut.screenBrightness = target
                    jendela.attributes = atribut
                    onPetunjuk(
                        konteks.getString(
                            R.string.rm_pemutar_cerah,
                            (target * 100).roundToInt(),
                        )
                    )
                }
            },
        )

        // Subtitle digambar sendiri di sini, bukan oleh Media3, supaya
        // ketebalan tepi hurufnya bisa diatur. Posisinya sama seperti kendali
        // bawah: dinaikkan saat kendali tampil supaya tidak tertutup bar
        // kemajuan.
        keadaan.teksSubtitle?.takeIf { it.isNotBlank() }?.let { teks ->
            val kendaliTampil = keadaan.kendaliTampil && !keadaan.terkunci
            val dasar = if (kendaliTampil) {
                if (penuh) SubtitleBawahNaikPenuh else SubtitleBawahNaikRingkas
            } else {
                if (penuh) SubtitleBawahDiamPenuh else SubtitleBawahDiamRingkas
            }
            val bawah = (dasar + tambahanPosisi(keadaan.gayaSubtitle.posisi)).dp
            // Ukuran huruf mengikuti tinggi permukaan gambar, sama seperti
            // penggambar Media3, tapi tidak ikut skala huruf sistem supaya
            // ukurannya tetap terhadap video.
            val ukuranTeks = with(kepadatan) {
                (tinggiPx * keadaan.gayaSubtitle.ukuran.pecahan / density / fontScale).sp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = bawah)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                TeksSubtitleBergaya(
                    gaya = keadaan.gayaSubtitle,
                    teks = teks,
                    ukuranTeks = ukuranTeks,
                )
            }
        }

        if (keadaan.terkunci) {
            OverlayKunci(
                tampil = kunciTampil,
                onBukaKunci = { pemutar.toggleKunci() },
            )
        } else {
            KendaliPemutar(
                keadaan = keadaan,
                terlihat = keadaan.kendaliTampil,
                orientasi = orientasi,
                ringkas = ringkas,
                penuh = penuh,
                onKembali = onKembali,
                onPutarJeda = onPutarJeda,
                onCariSejauh = lompat,
                onCariKe = { pemutar.cariKe(it) },
                onBukaSubtitle = { onBukaPanel(PanelPemutar.SUBTITLE) },
                onSiklusOrientasi = onOrientasiBerikut,
                onBukaLain = { onBukaPanel(PanelPemutar.LAIN) },
                onLayarPenuh = onLayarPenuh,
                onKunci = { pemutar.toggleKunci() },
            )
        }

        if (keadaan.memuat && keadaan.galat == null) {
            PenandaMemuat(
                lambat = lambat,
                modifier = Modifier.fillMaxSize(),
            )
        }

        keadaan.galat?.let { pesan ->
            GalatPemutar(
                pesan = pesan,
                onCobaLagi = { pemutar.cobaLagi() },
                onKembali = onKembali,
                onBukaCadangan = onCadangan,
                teksCadangan = teksCadangan,
            )
        }

        AnimatedVisibility(
            visible = petunjuk != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
        ) {
            petunjukTampil?.let { PetunjukGestur(teks = it) }
        }

        // Pesan dari luar pemutar, misalnya hasil memasang berkas subtitle.
        // Ia memakai pil yang sama dengan petunjuk gestur, tetapi umurnya diatur
        // pemanggil karena hanya pemanggil yang tahu kapan pesannya basi.
        AnimatedVisibility(
            visible = pesan != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
        ) {
            pesan?.let { PetunjukGestur(teks = it) }
        }

        // Pil kecepatan tahan layar, di atas tengah supaya tidak menutupi
        // kendali bawah dan meniru pemutar lain.
        AnimatedVisibility(
            visible = cepatAktif,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (penuh) 56.dp else 12.dp),
        ) {
            PenandaCepat(kecepatan = keadaan.kecepatan)
        }
    }
}

/**
 * Lapisan gestur pemutar. Semua callback dibaca lewat keadaan terbaru supaya
 * `pointerInput` yang dipasang sekali tidak memakai closure lama saat posisi
 * atau durasinya sudah berubah.
 */
@Composable
private fun LapisanGestur(
    terkunci: Boolean,
    cepatAktif: Boolean,
    lebarPx: Float,
    tinggiPx: Float,
    xdpi: Float,
    posisi: Long,
    durasi: Long,
    setelan: SetelanPemutar,
    onTap: () -> Unit,
    onKetukDuaKunci: () -> Unit,
    onPutarJeda: () -> Unit,
    onCepatMulai: () -> Unit,
    onCepatSelesai: () -> Unit,
    onLompat: (Long) -> Unit,
    onGeserTunjuk: (Long, Long) -> Unit,
    onGeserSelesai: (Long) -> Unit,
    onAmbilVolume: () -> Int,
    onVolume: (Int) -> Unit,
    onKecerahan: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val posisiKini by rememberUpdatedState(posisi)
    val durasiKini by rememberUpdatedState(durasi)
    val setelanKini by rememberUpdatedState(setelan)
    val onTapKini by rememberUpdatedState(onTap)
    val onKetukDuaKunciKini by rememberUpdatedState(onKetukDuaKunci)
    val onPutarJedaKini by rememberUpdatedState(onPutarJeda)
    val onCepatMulaiKini by rememberUpdatedState(onCepatMulai)
    val onCepatSelesaiKini by rememberUpdatedState(onCepatSelesai)
    val onLompatKini by rememberUpdatedState(onLompat)
    val onGeserTunjukKini by rememberUpdatedState(onGeserTunjuk)
    val onGeserSelesaiKini by rememberUpdatedState(onGeserSelesai)
    val onAmbilVolumeKini by rememberUpdatedState(onAmbilVolume)
    val onVolumeKini by rememberUpdatedState(onVolume)
    val onKecerahanKini by rememberUpdatedState(onKecerahan)

    // Ketukan yang menyusul pelepasan tahan diabaikan supaya kendali tidak
    // ikut berkedip saat kecepatan kembali normal.
    var abaikanKetuk by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(terkunci, cepatAktif) {
                // Selagi tahan layar, geser dimatikan sementara supaya gerakan
                // jari sedikit saja tidak membatalkan tahan.
                if (terkunci || cepatAktif) return@pointerInput

                var mode = GESER_TIDAK
                var awalX = 0f
                var totalDx = 0f
                var totalDy = 0f
                var volumeAwal = 0
                var targetCari = 0L
                var cariAktif = false

                detectDragGestures(
                    onDragStart = { titik ->
                        awalX = titik.x
                        totalDx = 0f
                        totalDy = 0f
                        mode = GESER_TIDAK
                        cariAktif = false
                        volumeAwal = onAmbilVolumeKini()
                    },
                    onDrag = { perubahan, gerak ->
                        perubahan.consume()
                        totalDx += gerak.x
                        totalDy += gerak.y
                        if (mode == GESER_TIDAK && (abs(totalDx) > 24f || abs(totalDy) > 24f)) {
                            mode = if (abs(totalDy) > abs(totalDx)) GESER_VERTIKAL else GESER_CARI
                        }

                        when (mode) {
                            GESER_VERTIKAL -> {
                                // Sisi kanan mengubah volume, sisi kiri mengubah
                                // kecerahan; gerakan di tengah diabaikan, dan
                                // gestur yang dimatikan di setelan tidak bereaksi.
                                if (awalX > lebarPx * 4 / 7f) {
                                    if (setelanKini.gesturVolume) {
                                        val delta = -(totalDy / tinggiPx * 100f * 1.25f)
                                        onVolumeKini((volumeAwal + delta).toInt())
                                    }
                                } else if (awalX < lebarPx * 3 / 7f) {
                                    if (setelanKini.gesturKecerahan) {
                                        onKecerahanKini(-gerak.y / tinggiPx * 1.25f)
                                    }
                                }
                            }

                            GESER_CARI -> {
                                if (!setelanKini.geserCari || durasiKini <= 0) {
                                    return@detectDragGestures
                                }
                                val jarakCm = totalDx / xdpi * 2.54f
                                var koef = if (abs(totalDx) > 1f) abs(totalDy / totalDx) else 1f
                                if (koef < 1f) koef = 1f
                                // Rumus jarak lompatan sama dengan pemutar VLC.
                                val lompatan = (
                                    sign(jarakCm) * (
                                        600_000 * (jarakCm / 8f).toDouble().pow(4.0) + 3_000
                                        ) / koef
                                    ).toLong()
                                val kini = posisiKini
                                var hasil = lompatan
                                if (hasil > 0 && kini + hasil > durasiKini) {
                                    hasil = durasiKini - kini
                                }
                                if (hasil < 0 && kini + hasil < 0) hasil = -kini
                                targetCari = kini + hasil
                                cariAktif = true
                                onGeserTunjukKini(hasil, targetCari)
                            }
                        }
                    },
                    onDragEnd = {
                        if (cariAktif) onGeserSelesaiKini(targetCari)
                        cariAktif = false
                        mode = GESER_TIDAK
                    },
                    onDragCancel = {
                        cariAktif = false
                        mode = GESER_TIDAK
                    },
                )
            }
            .pointerInput(terkunci) {
                if (terkunci) {
                    // Saat terkunci hanya ada tombol buka kunci. Ketuk dua kali
                    // memunculkannya lagi setelah hilang; ketukan tunggal tetap
                    // diteruskan seperti sebelumnya.
                    detectTapGestures(
                        onTap = { onTapKini() },
                        onDoubleTap = { onKetukDuaKunciKini() },
                    )
                    return@pointerInput
                }
                detectTapGestures(
                    onTap = {
                        // Ketukan yang menyusul pelepasan tahan diabaikan supaya
                        // kendali tidak ikut berkedip saat kecepatan kembali.
                        if (abaikanKetuk) {
                            abaikanKetuk = false
                        } else {
                            onTapKini()
                        }
                    },
                    onDoubleTap = { titik ->
                        abaikanKetuk = false
                        val jeda = setelanKini.jedaKetukGandaDetik * 1_000L
                        when {
                            titik.x < lebarPx / 4f ->
                                if (setelanKini.ketukGandaCari) onLompatKini(-jeda)

                            titik.x > lebarPx * 3 / 4f ->
                                if (setelanKini.ketukGandaCari) onLompatKini(jeda)

                            else -> if (setelanKini.ketukGandaPutar) onPutarJedaKini()
                        }
                    },
                    onPress = {
                        // Kalau tahan layar dimatikan, tekan apa pun diperlakukan
                        // seperti ketukan biasa: cukup tunggu jari dilepas.
                        if (!setelanKini.tahanCepat) {
                            runCatching { tryAwaitRelease() }
                            return@detectTapGestures
                        }
                        // Tekan yang dilepas sebelum ambang tetap dianggap
                        // ketukan biasa, jadi hanya tahan sungguhan yang
                        // mempercepat video.
                        val dilepasAwal = withTimeoutOrNull(AMBANG_TAHAN_MS) { tryAwaitRelease() }
                        if (dilepasAwal != null) return@detectTapGestures
                        onCepatMulaiKini()
                        runCatching { tryAwaitRelease() }
                        // Kecepatan selalu dipulihkan, termasuk saat gestur
                        // dibatalkan lapisan lain.
                        onCepatSelesaiKini()
                        abaikanKetuk = true
                    },
                )
            },
    )
}
