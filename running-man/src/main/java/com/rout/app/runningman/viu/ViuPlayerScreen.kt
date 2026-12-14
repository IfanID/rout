package com.rout.app.runningman.viu

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebChromeClient.CustomViewCallback
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import com.rout.app.data.runningman.viu.AliranViu
import com.rout.app.data.runningman.viu.EpisodeViu
import com.rout.app.data.runningman.viu.ViuRepositori
import com.rout.app.player.LayarPemutar
import com.rout.app.player.MesinMedia
import com.rout.app.player.PilihBerkasSubtitle
import com.rout.app.player.R as RPemutar
import com.rout.app.player.StatusTerjemahan
import com.rout.app.player.SubtitleMedia
import com.rout.app.player.TerjemahanPemutar
import com.rout.app.player.aktifitasDari
import com.rout.app.runningman.R
import com.rout.app.runningman.beranda.KodeSambungan
import com.rout.app.runningman.beranda.uaChrome
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.LayarPenuh
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.bukaTautan

// Tinggi minimum panel bawah supaya isinya masih terbaca. Di bawah ini panel
// disembunyikan: lebih baik cuma videonya daripada panel yang terpotong.
private val TinggiMinPanel = 200.dp

// Selang pemasangan ulang skrip fokus: halaman Viu mengganti-ganti simpulnya
// saat hidrasi, dan penanda pada simpul yang diganti ikut hilang.
private const val SelangSkripFokus = 2_000L

// Selang pemeriksaan kesiapan dan posisi video. Cukup rapat supaya pemain
// terasa langsung muncul, tanpa membebani halaman.
private const val SelangPeriksa = 400L

// Jaring pengaman layar sapaan: kalau penanda kesiapan tidak pernah datang,
// pemain tetap dibuka supaya pemakai tidak terkunci di layar menunggu.
private const val BatasSapaan = 12_000L

/** Keadaan pemutar: menunggu, siap, atau gagal memuat. */
private enum class KeadaanPemutar { MENUNGGU, SIAP, GAGAL }

private val BentukPemutarViu = RoundedCornerShape(12.dp)

/**
 * Halaman menonton satu episode Viu.
 *
 * Sama seperti halaman menonton abyss: kerangka Rout tetap dipakai, pemutarnya
 * duduk di kotak 16:9 yang tidak ikut bergulir, dan daftar episode lain berada
 * di bawahnya. Berkasnya dibaca Rout sendiri lewat pemutar Media3, dan track
 * subtitle Viu ikut terbawa di dalam aliran HLS-nya.
 *
 * Episode berbayar ikut jalur Media3 selama sesi akun Viu ada: token akunnya
 * dipinjam dari cookie WebView, lalu dipakai meminta distribusinya. Episode
 * yang tidak ada di daftar, dan episode mana pun yang alirannya tidak bisa
 * dibaca, ditonton lewat halaman Viu di WebView, jadi tidak ada yang hilang
 * dibanding sebelum pemutar Media3 dipakai.
 */
@Composable
internal fun ViuPlayerScreen(
    repositori: ViuRepositori,
    daftar: List<EpisodeViu>,
    nomor: Int,
    onClose: () -> Unit,
    onPindah: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var nomorDipilih by remember { mutableStateOf(nomor) }
    val diputar = daftar.firstOrNull { it.nomor == nomorDipilih }

    // Pindah episode di dalam pemutar ikut dicatat sebagai episode terakhir,
    // sama seperti pemutar SBS: begitu pemakainya kembali, daftar mendarat di
    // episode yang barusan ditonton, bukan yang pertama dibuka.
    val pilih: (Int) -> Unit = { nomorBaru ->
        nomorDipilih = nomorBaru
        onPindah(nomorBaru)
    }

    // Episode yang tidak ada di daftar dan episode yang alirannya gagal dibaca
    // ditonton lewat halaman Viu di WebView.
    var paksaWeb by remember(nomorDipilih) { mutableStateOf(false) }
    val lewatWeb = diputar == null || paksaWeb

    if (lewatWeb) {
        LayarViuWeb(
            daftar = daftar,
            nomor = nomorDipilih,
            onClose = onClose,
            onPindah = onPindah,
            modifier = modifier,
        )
    } else {
        IsiTontonViu(
            repositori = repositori,
            daftar = daftar,
            diputar = diputar,
            onClose = onClose,
            onPilih = pilih,
            onGagalKeWeb = { paksaWeb = true },
            modifier = modifier,
        )
    }
}

/** Isi halaman menonton Viu setelah alirannya terbaca dari Viu. */
@Composable
private fun IsiTontonViu(
    repositori: ViuRepositori,
    daftar: List<EpisodeViu>,
    diputar: EpisodeViu,
    onClose: () -> Unit,
    onPilih: (Int) -> Unit,
    onGagalKeWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current

    // Penanda di kepala halaman mengikuti keadaan terjemahan episode ini: saat
    // menerjemahkan ia menunjukkan persentasenya, saat siap ia menyebut
    // hasilnya, dan ia hilang begitu subtitle Indo resmi terbit.
    val statusTerjemahan = TerjemahanViu.alir.collectAsState().value[diputar.nomor]
        ?: StatusTerjemahan.BELUM
    val progresTerjemahan = TerjemahanViu.progres.collectAsState().value[diputar.nomor]

    RunningManPage(
        modifier = modifier,
        tetap = {
            BackRow(stringResource(R.string.rm_viu_kembali), onClose)
            PageTitle(stringResource(R.string.rm_viu_tonton_judul, diputar.nomor))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageSub(stringResource(R.string.rm_tonton_sub))
                when (statusTerjemahan) {
                    StatusTerjemahan.MENYIAPKAN -> LabelTerjemahan(
                        menyiapkan = true,
                        persen = progresTerjemahan?.takeIf { it.total > 0 }?.persen,
                    )

                    StatusTerjemahan.SIAP -> LabelTerjemahan(
                        menyiapkan = false,
                        persen = null,
                    )

                    else -> Unit
                }
            }

            Spacer(Modifier.height(24.dp))
            // Kotak 16:9 yang tetap, di luar area bergulir, sama seperti halaman
            // menonton abyss. Tingginya mengikuti ruang yang tersisa supaya di
            // layar pendek pemutar ikut menyusut dan daftar di bawahnya tetap
            // bisa digulir.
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
                        .clip(BentukPemutarViu)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    KotakPemutarViu(
                        repositori = repositori,
                        episode = diputar,
                        onKembali = onClose,
                        onGagal = onGagalKeWeb,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        },
    ) {
        Spacer(Modifier.height(16.dp))
        PanelViu(
            daftar = daftar,
            diputar = diputar,
            onBukaViu = { bukaTautan(konteks, diputar.tautan) },
            onPilih = onPilih,
        )
    }
}

/**
 * Pemutar satu episode Viu: aliran HLS-nya dibaca Rout sendiri lewat Media3.
 *
 * Aliran dibaca lebih dulu dari Viu untuk membentuk daftar mutu dan perujuknya.
 * Selama pembacaan itu kotaknya menampilkan penanda muat. Kalau alirannya tidak
 * terbaca, pemutarnya diarahkan mundur ke halaman Viu di WebView lewat
 * [onGagal].
 */
@Composable
private fun KotakPemutarViu(
    repositori: ViuRepositori,
    episode: EpisodeViu,
    onKembali: () -> Unit,
    onGagal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current
    val judul = stringResource(R.string.rm_viu_tonton_judul, episode.nomor)

    var memuat by remember(episode.ccsProductId) { mutableStateOf(true) }
    var aliran by remember(episode.ccsProductId) { mutableStateOf<AliranViu?>(null) }

    val statusTerjemahan = TerjemahanViu.alir.collectAsState().value[episode.nomor]
        ?: StatusTerjemahan.BELUM
    val progresTerjemahan = TerjemahanViu.progres.collectAsState().value[episode.nomor]

    // Episode yang baru dibuka ikut memicu penyiapan terjemahannya, walau
    // pemeriksa episode baru belum sempat menjadwalkannya. Yang pernah menyerah
    // tidak dijadwalkan ulang di sini, karena memicunya lagi otomatis bisa
    // berputar tanpa henti; pemakai memakainya lewat tombol di panel subtitle.
    LaunchedEffect(episode.ccsProductId, statusTerjemahan) {
        if (statusTerjemahan == StatusTerjemahan.BELUM) {
            jadwalkanTerjemahanViu(konteks, episode.nomor)
        }
    }

    LaunchedEffect(episode.ccsProductId) {
        memuat = true
        // Token akun dipinjam dari cookie sesi WebView supaya episode berbayar
        // ikut terbuka; episode gratis tetap jalan dengan token tamu.
        val hasil = repositori.aliran(episode.ccsProductId, SesiViu.tokenAktif())
        if (hasil == null) {
            onGagal()
            return@LaunchedEffect
        }
        // Subtitle Indo resmi bisa muncul di tengah masa tayang episode, jadi
        // terjemahan yang tersimpan dibuang begitu track itu ada.
        TerjemahanViu.sinkron(konteks, episode.nomor, hasil.subtitle)
        aliran = hasil
        memuat = false
    }

    when {
        memuat -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }

        aliran != null -> {
            val bahan = aliran!!
            // Track terjemahan hanya dipasang kalau Viu belum punya subtitle
            // Indo resmi untuk episode ini.
            val terjemahan = TerjemahanViu.track(konteks, episode.nomor, bahan.subtitle)
            val pemutar = remember(episode.ccsProductId, bahan) {
                MesinMedia(
                    konteks = konteks,
                    sumber = bahan.keSumberMedia(terjemahan),
                    judul = judul,
                    kunciPosisi = "viu-${episode.nomor}",
                )
            }

            // Berkas terjemahan yang baru selesai disiapkan dipasang tanpa
            // memulai ulang pemutaran, jadi posisi tontonan tidak hilang.
            LaunchedEffect(statusTerjemahan) {
                if (statusTerjemahan != StatusTerjemahan.SIAP) return@LaunchedEffect
                val media = TerjemahanViu.track(konteks, episode.nomor, bahan.subtitle)
                    ?: return@LaunchedEffect
                pemutar.gantiSubtitle(listOf(media))
            }

            // Berkas subtitle pilihan pemakai dipasang tanpa memulai ulang
            // pemutaran, dan hasilnya diberitahukan sebentar.
            var pesanSubtitle by remember(episode.ccsProductId) { mutableStateOf<String?>(null) }
            val pemilihSubtitle = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { berkas ->
                if (berkas == null) return@rememberLauncherForActivityResult
                val dipilih = PilihBerkasSubtitle.dari(konteks.contentResolver, berkas)
                pesanSubtitle = if (dipilih == null) {
                    konteks.getString(RPemutar.string.rm_pemutar_subtitle_tak_dikenal)
                } else {
                    // Track terjemahan yang sudah ada ikut dipasang ulang supaya
                    // memilih berkas tidak mencabutnya. Berkas pilihan pemakai
                    // bertanda bawaan, jadi ia yang terpilih lebih dulu.
                    pemutar.gantiSubtitle(
                        listOfNotNull(TerjemahanViu.track(konteks, episode.nomor, bahan.subtitle)) +
                            SubtitleMedia(
                                bahasa = dipilih.nama,
                                url = berkas.toString(),
                                jenis = dipilih.jenis,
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
                onCadangan = onGagal,
                teksCadangan = stringResource(R.string.rm_viu_buka),
                modifier = modifier,
                terjemahan = TerjemahanPemutar(
                    status = statusTerjemahan,
                    onSiapkan = { jadwalkanTerjemahanViu(konteks, episode.nomor) },
                    progres = progresTerjemahan,
                ),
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
    }
}

/**
 * Layar cadangan: berkasnya dimuat oleh halaman Viu sendiri di WebView, lengkap
 * dengan episode sebelum, sesudah, dan daftar episode lain di bawahnya.
 *
 * Halaman ini berdiri di dalam shell Rout, jadi header dan navbar aplikasi tetap
 * tampil selama videonya jalan, sama seperti halaman menonton abyss. Latarnya
 * tetap hitam dan skema warnanya tetap skema pemutar.
 *
 * Yang dimuat adalah halaman episode di Viu, bukan berkas videonya. Halaman itu
 * yang menyusun pemutarnya sendiri, lalu [ViuFokusScript] menyembunyikan seluruh
 * bagian halaman di luar pemutar, jadi yang tampak cuma videonya. Kendali putar,
 * mutu, subtitle, dan suaranya tetap milik Viu, dan pendaftaran Viu di WebView
 * yang sama ikut terbawa.
 *
 * Menekan episode lain menukar halaman di WebView yang sama, bukan membuka layar
 * baru: daftar episodenya datang dari halaman Episode by.viu, jadi tidak ada
 * unduhan ulang dan tidak ada layar yang bertumpuk.
 *
 * Tidak ada tombol kembali di sini: sudut kiri atas gambarnya dibiarkan bersih,
 * dan keluar dari layar menonton memakai tombol atau gesture kembali sistem.
 * Layar penuh dari halaman Viu tetap ditangani [LayarPenuh]; yang menampungnya
 * adalah activity shell, dan activity itu sudah menangani `configChanges`
 * sehingga putaran mendatar tidak membangun ulang WebView-nya.
 */
@Composable
private fun LayarViuWeb(
    daftar: List<EpisodeViu>,
    nomor: Int,
    onClose: () -> Unit,
    onPindah: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current

    var nomorDipilih by remember { mutableStateOf(nomor) }
    val diputar = daftar.firstOrNull { it.nomor == nomorDipilih }
    val tautan = diputar?.tautan.orEmpty()

    // Menaikkan angka ini memaksa muat ulang dari tombol coba lagi.
    var percobaan by remember(nomorDipilih) { mutableIntStateOf(0) }
    var keadaan by remember(nomorDipilih) { mutableStateOf(KeadaanPemutar.MENUNGGU) }
    // Rasio bawah video (0..1) terhadap tinggi WebView, dikirim dari skrip.
    var rasioBawah by remember(nomorDipilih) { mutableFloatStateOf(0f) }
    var tinggiPemutar by remember { mutableIntStateOf(0) }

    // Kalau penanda kesiapan tidak kunjung datang, pemain tetap dibuka.
    LaunchedEffect(tautan, percobaan) {
        if (keadaan != KeadaanPemutar.MENUNGGU) return@LaunchedEffect
        delay(BatasSapaan)
        if (keadaan == KeadaanPemutar.MENUNGGU) keadaan = KeadaanPemutar.SIAP
    }

    TemaPemutarViu {
        // Klip ke batas sendiri: tanpa ini WebView sempat menimpa header pada frame pertama.
        Box(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
                .background(LayarHitam),
        ) {
            PemutarViu(
                tautan = tautan,
                percobaan = percobaan,
                keadaan = keadaan,
                onSiap = { keadaan = KeadaanPemutar.SIAP },
                onGagal = { keadaan = KeadaanPemutar.GAGAL },
                onRasioBawah = { rasioBawah = it },
                onTinggi = { tinggiPemutar = it },
                onClose = onClose,
                modifier = Modifier.fillMaxSize(),
            )

            when (keadaan) {
                KeadaanPemutar.MENUNGGU -> LayarSapaan(
                    nomor = diputar?.nomor ?: nomorDipilih,
                    sampul = diputar?.sampul.orEmpty(),
                    modifier = Modifier.fillMaxSize(),
                )

                KeadaanPemutar.GAGAL -> LayarGagal(
                    onCobaLagi = {
                        // Keadaannya dikembalikan ke menunggu dulu, bukan cuma
                        // memuat ulang: tanpa itu layar gagal tidak pernah berganti
                        // walau halamannya berhasil dimuat lagi.
                        keadaan = KeadaanPemutar.MENUNGGU
                        percobaan++
                    },
                    onBukaViu = { bukaTautan(konteks, tautan) },
                    modifier = Modifier.fillMaxSize(),
                )

                KeadaanPemutar.SIAP -> if (diputar != null) {
                    PanelBawahViu(
                        daftar = daftar,
                        diputar = diputar,
                        tinggiPemutar = tinggiPemutar,
                        rasioBawah = rasioBawah,
                        onBukaViu = { bukaTautan(konteks, tautan) },
                        onPilih = { nomorDipilih = it; onPindah(it) },
                    )
                }
            }
        }
    }
}

/**
 * Meletakkan panel isi tepat di bawah gambar, lalu menyisakan sisa tinggi layar
 * untuk isinya yang bisa digulir.
 *
 * Panel disembunyikan kalau sisanya terlalu sempit, misalnya saat layar mendatar
 * tanpa layar penuh: lebih baik cuma videonya daripada panel yang terpotong.
 */
@Composable
private fun PanelBawahViu(
    daftar: List<EpisodeViu>,
    diputar: EpisodeViu,
    tinggiPemutar: Int,
    rasioBawah: Float,
    onBukaViu: () -> Unit,
    onPilih: (Int) -> Unit,
) {
    if (rasioBawah <= 0f || tinggiPemutar <= 0) return

    val rapat = LocalDensity.current
    val atas = (rasioBawah * tinggiPemutar).toInt() + with(rapat) { 6.dp.roundToPx() }
    val sisa = tinggiPemutar - atas
    if (sisa < with(rapat) { TinggiMinPanel.roundToPx() }) return

    Column(
        modifier = Modifier
            .offset { IntOffset(0, atas) }
            .height(with(rapat) { sisa.toDp() })
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.rm_viu_tonton_judul, diputar.nomor),
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        PanelViu(
            daftar = daftar,
            diputar = diputar,
            onBukaViu = onBukaViu,
            onPilih = onPilih,
        )
    }
}

/**
 * Layar sapaan: sampul, nomor episode, dan status menyiapkan pemain.
 *
 * Sifatnya clickable tanpa aksi supaya sentuhan ditahan di sini selama pemain
 * belum terpasang, dan tidak jatuh ke halaman Viu yang masih setengah jadi.
 */
@Composable
private fun LayarSapaan(nomor: Int, sampul: String, modifier: Modifier = Modifier) {
    val interaksi = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LayarHitam)
            .clickable(interactionSource = interaksi, indication = null, onClick = {}),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(240.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF14233A)),
        ) {
            SampulLayar(alamat = sampul, modifier = Modifier.fillMaxSize())
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.rm_viu_tonton_judul, nomor),
            fontSize = 18.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Medium,
            color = TeksLayar,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.rm_viu_menyiapkan),
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
            color = TeksLayarRedup,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = AksenLayar,
            strokeWidth = 2.dp,
        )
    }
}

/**
 * Tombol bergaris untuk latar gelap. Warnanya tetap, bukan dari colorScheme:
 * aksen tema digelapkan supaya terbaca di atas putih, dan di sini justru
 * tenggelam.
 */
@Composable
private fun TombolGarisLayar(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
) {
    val shape = RoundedCornerShape(8.dp)

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.dp, GarisLayar, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            fontWeight = FontWeight.Medium,
            color = AksenLayar,
        )
        if (iconRes != null) {
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = AksenLayar,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * Penanda kecil di kepala halaman menonton: subtitle Indonesia episode ini
 * disiapkan otomatis karena Viu belum menerbitkannya sendiri.
 *
 * Selama penyiapannya berjalan, penandanya memakai penanda putar dan menyebut
 * persentase kalau jumlah cue-nya sudah diketahui. Saat hasilnya siap, ia
 * berganti menjadi ikon bahasa dan label hasilnya.
 */
@Composable
private fun LabelTerjemahan(
    menyiapkan: Boolean,
    persen: Int?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val bentuk = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .clip(bentuk)
            .background(colors.secondaryContainer)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (menyiapkan) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = colors.onSecondaryContainer,
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_languages),
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = when {
                menyiapkan && persen != null ->
                    stringResource(RPemutar.string.rm_pemutar_terjemahan_menerjemah_ringkas, persen)

                menyiapkan -> stringResource(RPemutar.string.rm_pemutar_terjemahan_menyiapkan)
                else -> stringResource(R.string.rm_viu_terjemahan_indikator)
            },
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSecondaryContainer,
        )
    }
}

/** Keadaan gagal halaman Viu: pesannya, tombol coba lagi, dan jalan ke Viu. */
@Composable
private fun LayarGagal(
    onCobaLagi: () -> Unit,
    onBukaViu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LayarHitam)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.rm_viu_pemutar_gagal),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = TeksLayar,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        TombolGarisLayar(text = stringResource(R.string.rm_cobaLagi), onClick = onCobaLagi)
        Spacer(Modifier.height(10.dp))
        TombolGarisLayar(
            text = stringResource(R.string.rm_viu_buka),
            onClick = onBukaViu,
            iconRes = R.drawable.ic_external_link,
        )
    }
}

/**
 * Pemutar halaman Viu beserta pengelolaan layar penuhnya.
 *
 * Halaman Viu menolak WebView yang menandai dirinya sendiri, jadi user agent
 * bawaannya dibersihkan dulu lewat [uaChrome], sama seperti pemutar YouTube di
 * beranda.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PemutarViu(
    tautan: String,
    percobaan: Int,
    keadaan: KeadaanPemutar,
    onSiap: () -> Unit,
    onGagal: () -> Unit,
    onRasioBawah: (Float) -> Unit,
    onTinggi: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val konteks = LocalContext.current
    val aktifitas = remember(konteks) { aktifitasDari(konteks) }
    val layarPenuh = remember(aktifitas) { aktifitas?.let { LayarPenuh(it) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var penuh by remember { mutableStateOf(false) }
    val pandang = remember { mutableStateOf<WebView?>(null) }
    // Dipakai di dalam loop supaya nilainya selalu yang terbaru.
    val keadaanKini by rememberUpdatedState(keadaan)

    // Muat pertama dikerjakan dari dalam factory di bawah; efek ini hanya untuk
    // muat berikutnya, entah karena episode ditukar (tautan berubah) atau karena
    // tombol coba lagi ditekan.
    var sudahMulai by remember { mutableStateOf(false) }

    // Hidup saat dokumen yang sedang dimuat benar-benar sudah mulai
    // (onPageStarted). Kesiapan pemain baru dipercaya setelah penanda ini hidup:
    // tanpa itu penanda milik halaman lama yang masih ada di WebView terbaca,
    // layar sapaan terangkat terlalu cepat, dan episode lama sempat terlihat
    // sebelum halaman baru siap. Itulah kedip saat tukar episode.
    var dokumenMulai by remember { mutableStateOf(false) }
    val dokumenMulaiKini by rememberUpdatedState(dokumenMulai)

    LaunchedEffect(tautan, percobaan) {
        if (!sudahMulai) {
            sudahMulai = true
            return@LaunchedEffect
        }
        dokumenMulai = false
        pandang.value?.loadUrl(tautan)
    }

    // Pemeriksaan berkala: kesiapan pemain, posisi bawah video, dan pemasangan
    // ulang skrip fokus. Skrip halaman juga menjaga dirinya sendiri dengan
    // interval; ini jaring pengaman kalau halamannya mengganti simpulnya.
    LaunchedEffect(tautan) {
        var tik = 0
        while (true) {
            delay(SelangPeriksa)
            val pemutar = pandang.value ?: continue
            if (keadaanKini == KeadaanPemutar.MENUNGGU) {
                // Kesiapan hanya dipercaya setelah halaman baru mulai dimuat,
                // supaya penanda halaman lama tidak mengangkat sapaan terlalu
                // cepat.
                if (dokumenMulaiKini) {
                    pemutar.evaluateJavascript(ViuFokusScript.READ_READY) { mentah ->
                        if (mentah?.trim('"') == "2") onSiap()
                    }
                }
            } else if (keadaanKini == KeadaanPemutar.SIAP) {
                pemutar.evaluateJavascript(ViuFokusScript.READ_VIDEO_BOTTOM) { mentah ->
                    mentah?.trim('"')?.toFloatOrNull()?.let { if (it > 0f) onRasioBawah(it) }
                }
            }
            if (tik % (SelangSkripFokus / SelangPeriksa).toInt() == 0) {
                pemutar.evaluateJavascript(ViuFokusScript.SUMBER, null)
            }
            tik++
        }
    }

    // Tombol kembali sistem menutup layar penuh lebih dulu, baru halamannya.
    // Riwayat WebView sengaja tidak ditelusuri: halaman Viu kerap mengalihkan
    // alamatnya saat memuat, sehingga kembali ke belakang justru memuat ulang
    // halaman yang sama alih-alih menutup pemutarnya.
    BackHandler {
        if (penuh) {
            // Halaman diminta keluar lebih dulu; kalau tidak menjawab, keadaan
            // di sisi Rout tetap dibersihkan supaya tidak tersangkut.
            layarPenuh?.mintaKeluar()
            penuh = false
        } else {
            onClose()
        }
    }

    DisposableEffect(lifecycle) {
        val pengamat = LifecycleEventObserver { _, peristiwa ->
            when (peristiwa) {
                // Video yang dibiarkan jalan terus tetap berbunyi saat aplikasi
                // ditinggalkan, jadi pemutarnya dijeda lebih dulu.
                Lifecycle.Event.ON_STOP -> pandang.value?.onPause()
                Lifecycle.Event.ON_START -> pandang.value?.onResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(pengamat)

        onDispose {
            lifecycle.removeObserver(pengamat)
            // Layar penuh dilepas lebih dulu: view-nya menempel di luar Compose,
            // jadi harus dicabut sebelum WebView-nya dimusnahkan.
            layarPenuh?.lepas()
            pandang.value?.let { pemutar ->
                pemutar.stopLoading()
                pemutar.loadUrl("about:blank")
                (pemutar.parent as? ViewGroup)?.removeView(pemutar)
                pemutar.destroy()
            }
            pandang.value = null
        }
    }

    Box(modifier.background(LayarHitam)) {
        AndroidView(
            factory = { konteksView ->
                WebView(konteksView).apply {
                    setBackgroundColor(AndroidColor.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    // Episode harus bisa jalan sendiri; tanpa ini Android
                    // menunggu ketukan dan gambarnya diam di frame pertama.
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.userAgentString = uaChrome(konteksView)
                    // Halaman Viu menyisipkan pemutarnya dari ranah lain, jadi
                    // kukinya harus diterima.
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    // Renderer tidak boleh diturunkan prioritasnya hanya karena
                    // WebView tertutup layar sapaan; loop skrip fokus bisa mati
                    // kalau dokumennya dianggap tersembunyi.
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(
                            view: WebView,
                            url: String,
                            favicon: Bitmap?,
                        ) {
                            // Dokumen baru sudah mulai: mulai sekarang penanda
                            // kesiapannya boleh dipercaya.
                            dokumenMulai = true
                            // Dipasang sedini mungkin supaya dokumen hasil
                            // pengalihan pun langsung dipandu.
                            view.evaluateJavascript(ViuFokusScript.SUMBER, null)
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            view.evaluateJavascript(ViuFokusScript.SUMBER, null)
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            // Hanya halamannya sendiri yang menentukan; isi
                            // atau iklan yang gagal dimuat tidak.
                            if (!request.isForMainFrame) return
                            if (error.errorCode !in KodeSambungan) return
                            onGagal()
                        }

                        // Permintaan iklan ditolak sebelum keluar. Fungsinya
                        // murni karena callback ini jalan di thread latar
                        // WebView, bukan di thread Compose.
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse? {
                            if (!hostIklanViu(request.url.host.orEmpty())) return null
                            return balasanTanpaIklan()
                        }

                        // Sambungan yang hidup tetapi halamannya ditolak tidak
                        // pernah lewat onReceivedError, jadi tanpa ini
                        // penolakannya hanya tampak sebagai kotak kosong.
                        override fun onReceivedHttpError(
                            view: WebView,
                            request: WebResourceRequest,
                            respons: WebResourceResponse,
                        ) {
                            if (!request.isForMainFrame) return
                            if (respons.statusCode < 400) return
                            onGagal()
                        }

                        override fun onReceivedSslError(
                            view: WebView,
                            handler: SslErrorHandler,
                            error: SslError,
                        ) {
                            // Perilaku bawaan WebView tetap dipertahankan:
                            // permintaan yang ssl-nya tidak sah dibatalkan.
                            handler.cancel()
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean {
                            val alamat = request.url
                            if (alamat.scheme == "http" || alamat.scheme == "https") {
                                return false
                            }
                            // mailto:, tel:, whatsapp:, intent: dan sejenisnya
                            // diserahkan ke app lain.
                            bukaTautan(konteksView, alamat.toString())
                            return true
                        }
                    }

                    // Tanpa WebChromeClient, WebView menolak permintaan layar
                    // penuh dari halaman dan tombolnya tidak berbuat apa-apa.
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowCustomView(
                            view: View,
                            callback: CustomViewCallback,
                        ) {
                            if (layarPenuh == null) {
                                callback.onCustomViewHidden()
                                return
                            }
                            layarPenuh.masuk(view, callback)
                            penuh = true
                        }

                        override fun onHideCustomView() {
                            layarPenuh?.lepas()
                            penuh = false
                        }
                    }

                    tanamCookieViu()
                    pandang.value = this
                    loadUrl(tautan)
                }
            },
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { onTinggi(it.height) },
        )
    }
}

