package com.rout.app.runningman.beranda

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.http.SslError
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.bukaTautan

private val LiveShape = RoundedCornerShape(12.dp)

// Keterangan memuat duduk di atas kotak video yang masih gelap, jadi warnanya
// tetap putih, sama seperti penanda durasi di daftar klip.
private val Scrim = Color.Black.copy(alpha = 0.72f)

// Selang dan panjang pemeriksaan keadaan pemutar. Pemutar yang dibungkus tidak
// melapor sendiri ke sisi aplikasi, jadi keadaannya ditanyakan berkala sampai
// jelas: jalan, atau menolak.
private const val SelangPeriksa = 1_000L
private const val TenggangPeriksa = 7_000L

// Pemutar dipasang satu setengah tinggi layar dari atas, jadi setengah layar
// sebelum bagiannya terlihat. Menyiapkannya sendiri butuh waktu sejenak.
private const val AmbangPasang = 1.5f

// Pemutar yang bagiannya sudah mendekati layar pun ditahan selama ini setelah
// tabnya dibuka. Membuat WebView menyalakan mesin peramban di dalam proses dan
// memakan ratusan milidetik; kalau ongkos itu jatuh selagi tetesan navbar
// bergerak, animasi perpindahan tabnya terlihat meloncat. Tetesan itu bergerak
// 300 ms, jadi setiap nilai di atas itu cukup.
private const val JedaPasangMs = 500L

private const val EmbedBase = "https://www.youtube.com/embed/"

// Pangkalan dokumen pembungkus, sekaligus identitas embedder yang dikirim ke
// YouTube, sebab pangkalan itu menjadi perujuk bagi frame di dalamnya. Nilainya
// harus jujur: memakai youtube.com sebagai pangkalan berarti mengaku sebagai
// YouTube sendiri, dan YouTube menolaknya dengan galat 152
// ("embedder.identity.denied", lihat base.js pemutarnya). Ranah aplikasi ini
// sendiri membuat YouTube menerima identitasnya seperti situs lain yang
// menyematkan pemutar.
private const val IdentityBase = "https://rout.app/"

// Hanya kode sambungan yang berarti halaman benar-benar tidak bisa dimuat.
// Permintaan yang dibatalkan dilaporkan sebagai ERROR_UNKNOWN, dan baik YouTube
// maupun Viu sering membatalkan permintaan yang tidak jadi dipakai, jadi kode
// itu tidak boleh membuat halaman menuduh sambungannya bermasalah.
internal val KodeSambungan = setOf(
    WebViewClient.ERROR_HOST_LOOKUP,
    WebViewClient.ERROR_CONNECT,
    WebViewClient.ERROR_TIMEOUT,
    WebViewClient.ERROR_IO,
    WebViewClient.ERROR_PROXY_AUTHENTICATION,
    WebViewClient.ERROR_REDIRECT_LOOP,
    WebViewClient.ERROR_FAILED_SSL_HANDSHAKE,
    WebViewClient.ERROR_UNSUPPORTED_SCHEME,
    WebViewClient.ERROR_BAD_URL,
    WebViewClient.ERROR_FILE_NOT_FOUND,
    WebViewClient.ERROR_TOO_MANY_REQUESTS,
)

private const val TagPemutar = "RoutRunningMan"

/**
 * User agent Chrome biasa. WebView menambahkan penanda `; wv` dan `Version/4.0`
 * pada user agent bawaannya, dan penanda itu tidak pernah ada di Chrome. Karena
 * pemutar YouTube dan situs Viu memutuskan berdasarkan lingkungan pemanggilnya,
 * penanda yang membuat lingkungan ini berbeda dari browser dibuang di sini.
 */
internal fun uaChrome(konteks: Context): String =
    WebSettings.getDefaultUserAgent(konteks).replace("; wv", "").replace(" Version/4.0", "")

/** Pertanyaan keadaan untuk pemutar, dijawab oleh `routKeadaan()` di halamannya. */
private const val SkripKeadaan = "window.routKeadaan ? window.routKeadaan() : ''"

/**
 * Halaman pembungkus pemutar. Bukan `<iframe>` mentah, melainkan IFrame API
 * resmi YouTube, sebab API-nya melapor saat pemutarnya siap dan bisa
 * memerintahkan putar begitu itu terjadi. Frame-nya ditaruh di dalam dokumen
 * sendiri supaya perujuknya bisa diatur: `WebView` tidak bisa menyetel perujuk
 * pada permintaan yang dikeluarkannya sendiri.
 *
 * Seluruh ukuran ditetapkan dalam piksel, bukan persen atau `vh`. Dengan mode
 * ringkasan WebView dimatikan (lihat `loadWithOverviewMode` di bawah), tinggi
 * viewport tata letak halaman bisa nol untuk halaman yang isinya setinggi nol
 * seperti halaman ini, dan pada keadaan begitu persen serta `vh` sama-sama
 * menghasilkan nol sehingga kotak pemutarnya tidak tergambar walau isinya jalan.
 * Piksel tidak bergantung pada viewport. Ukurannya ditetapkan berkali-kali,
 * sebab pemutar YouTube memasang gayanya sendiri dan menimpanya.
 */
private fun halamanEmbed(id: String): String = """
<!DOCTYPE html>
<html>
  <head>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <style>html, body { margin: 0; background: #000; overflow: hidden; }</style>
  </head>
  <body>
    <div id="pemutar"></div>
    <script>
      window.routGalat = null;
      window.routPemutar = null;

      function ukuranPiksel() {
        var w = window.innerWidth || 0;
        var h = window.innerHeight || 0;
        if (w <= 0) w = document.documentElement.clientWidth || 0;
        if (h <= 0) h = document.documentElement.clientHeight || 0;
        if (w <= 0) w = 1080;
        if (h <= 0) h = 608;
        return { w: w, h: h };
      }

      function pasangUkuran() {
        try {
          var u = ukuranPiksel();
          var akar = document.documentElement;
          var badan = document.body;
          var p = window.routPemutar;
          var f = p && p.getIframe ? p.getIframe() : null;

          // html dan body ikut diberi tinggi piksel. Kalau tinggi viewport tata
          // letaknya nol, persen dan `vh` di dalamnya juga nol, jadi ukuran
          // dasarnya dipasang eksplisit lebih dulu.
          if (akar) {
            akar.style.margin = '0';
            akar.style.width = u.w + 'px';
            akar.style.height = u.h + 'px';
            akar.style.overflow = 'hidden';
          }
          if (badan) {
            badan.style.margin = '0';
            badan.style.width = u.w + 'px';
            badan.style.height = u.h + 'px';
            badan.style.overflow = 'hidden';
          }

          if (p && p.setSize) p.setSize(u.w, u.h);
          if (f) {
            var pasang = function (e) {
              e.style.position = 'fixed';
              e.style.top = '0px';
              e.style.left = '0px';
              e.style.width = u.w + 'px';
              e.style.height = u.h + 'px';
              e.style.border = '0';
            };
            pasang(f);
            // Pemutar YouTube menaruh frame-nya di dalam satu elemen pembungkus,
            // dan pembungkus itu ikut menentukan hasilnya.
            if (f.parentNode && f.parentNode.style) pasang(f.parentNode);
          }
        } catch (e) {}
      }

      function onYouTubeIframeAPIReady() {
        var awal = ukuranPiksel();
        window.routPemutar = new YT.Player('pemutar', {
          videoId: '$id',
          width: awal.w,
          height: awal.h,
          playerVars: { autoplay: 1, mute: 1, playsinline: 1, rel: 0 },
          events: {
            onReady: function (e) {
              pasangUkuran();
              e.target.mute();
              e.target.playVideo();
            },
            onError: function (e) { window.routGalat = e.data; }
          }
        });
        // Pemutar memasang ukurannya sendiri setelah terbentuk dan bisa menimpa
        // ukuran di atas, jadi ukurannya ditempel lagi beberapa kali dan sekali
        // lagi kalau ternyata belum jalan.
        [0, 400, 1000, 2000, 4000, 7000].forEach(function (t) {
          setTimeout(function () {
            pasangUkuran();
            var p = window.routPemutar;
            if (p && p.playVideo && p.getPlayerState && p.getPlayerState() !== 1) p.playVideo();
          }, t);
        });
        var rajin = setInterval(pasangUkuran, 800);
        setTimeout(function () { clearInterval(rajin); }, 20000);
        window.addEventListener('resize', pasangUkuran);
      }

      window.routKeadaan = function () {
        if (window.routGalat !== null) return 'galat=' + window.routGalat;
        var p = window.routPemutar;
        if (!p || !p.getPlayerState) return 'belum';
        return 'keadaan=' + p.getPlayerState();
      };
    </script>
    <script src="https://www.youtube.com/iframe_api"></script>
  </body>
</html>
""".trimIndent()

/** Keadaan pemutar. */
private sealed interface LiveState {
    data object Memuat : LiveState
    data object Siap : LiveState
    data object Gagal : LiveState
}

/** Menanyakan keadaan pemutar lewat JavaScript, lalu menunggu jawabannya. */
private suspend fun tanya(pemutar: WebView, skrip: String): String = suspendCoroutine { lanjut ->
    pemutar.evaluateJavascript(skrip) { hasil -> lanjut.resume(hasil?.trim('"') ?: "") }
}

private fun muat(pemutar: WebView, id: String) {
    pemutar.loadDataWithBaseURL(IdentityBase, halamanEmbed(id), "text/html", "utf-8", null)
}

/**
 * Koordinat paling luar dari susunan ini. Tingginya dipakai sebagai tinggi
 * layar, jadi jarak ke tepi bawah layar bisa diukur tanpa membaca ukuran jendela.
 */
private tailrec fun LayoutCoordinates.akar(): LayoutCoordinates {
    val induk = parentLayoutCoordinates ?: return this
    return induk.akar()
}

/**
 * Bagian tayangan langsung: pemutar YouTube yang jalan sendiri dalam keadaan
 * senyap, dan tombol cadangan untuk membuka di YouTube. Kendali putar, mutu,
 * dan suaranya tetap milik YouTube.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun LiveSection(id: String, tautan: String, modifier: Modifier = Modifier) {
    val konteks = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var keadaan by remember(id) { mutableStateOf<LiveState>(LiveState.Memuat) }
    var percobaan by remember(id) { mutableIntStateOf(0) }
    val wadah = remember(id) { mutableStateOf<WebView?>(null) }

    // Siaran baru dipasang saat bagiannya mendekati layar: membuat WebView dan
    // menyalakan pemutar YouTube memakan ratusan milidetik di thread utama.
    var dekatLayar by remember(id) { mutableStateOf(false) }

    // Pemasangan pemutarnya sendiri ditahan sampai animasi perpindahan tabnya
    // selesai, walau bagiannya sudah mendekati layar sejak tabnya dibuka.
    var tenang by remember(id) { mutableStateOf(false) }

    LaunchedEffect(id) {
        delay(JedaPasangMs)
        tenang = true
    }

    // Percobaan pertama dimuat dari dalam factory di bawah, yang berikutnya dari
    // sini, supaya tidak ada WebView yang perlu disentuh langsung.
    LaunchedEffect(id, percobaan) {
        if (percobaan == 0) return@LaunchedEffect
        val pemutar = wadah.value ?: return@LaunchedEffect
        keadaan = LiveState.Memuat
        pemutar.stopLoading()
        muat(pemutar, id)
    }

    // Pemutar yang dibungkus tidak melapor sendiri ke sisi aplikasi, jadi
    // keadaannya ditanyakan berkala sampai jelas: jalan, atau menolak.
    // Pemeriksaannya baru berarti setelah pemutarnya dipasang.
    LaunchedEffect(id, percobaan, dekatLayar, tenang) {
        if (!dekatLayar || !tenang) return@LaunchedEffect
        var sisa = TenggangPeriksa
        while (sisa > 0) {
            delay(SelangPeriksa)
            sisa -= SelangPeriksa
            val pemutar = wadah.value ?: return@LaunchedEffect
            val jawab = tanya(pemutar, SkripKeadaan)
            when {
                // 1 = sedang jalan, 3 = sedang mengisi gambar.
                jawab.startsWith("keadaan=1") || jawab.startsWith("keadaan=3") -> {
                    keadaan = LiveState.Siap
                    return@LaunchedEffect
                }

                jawab.startsWith("galat=") -> {
                    Log.w(TagPemutar, "pemutar menolak: $jawab")
                    keadaan = LiveState.Gagal
                    return@LaunchedEffect
                }
            }
        }
        Log.w(TagPemutar, "pemutar tidak kunjung jalan dalam ${TenggangPeriksa} ms")
        keadaan = LiveState.Gagal
    }

    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(LiveShape)
                .background(Color.Black)
                // Diukur ke tepi bawah layar, bukan ke tepi halaman: yang
                // menentukan kapan pemutarnya perlu siap adalah layar pemakai.
                .onGloballyPositioned { koordinat ->
                    if (dekatLayar) return@onGloballyPositioned
                    val tinggiLayar = koordinat.akar().size.height
                    if (tinggiLayar <= 0) return@onGloballyPositioned
                    if (koordinat.boundsInRoot().top <= tinggiLayar * AmbangPasang) {
                        dekatLayar = true
                    }
                },
        ) {
            if (dekatLayar && tenang) {
                AndroidView(
                    factory = { konteksView ->
                        WebView(konteksView).apply {
                            setBackgroundColor(AndroidColor.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.userAgentString = uaChrome(konteksView)
                            // Halaman pemutar YouTube memasang viewport-nya
                            // sendiri, jadi meta viewport-nya dihormati. Mode
                            // ringkasan justru dimatikan: dengan mode itu WebView
                            // menentukan viewport tata letaknya dari tinggi isi
                            // halaman, dan pada halaman ini isinya setinggi nol,
                            // sehingga seluruh satuan persen dan `vh` di dalamnya
                            // ikut nol.
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = false
                            // Siaran langsung harus jalan sendiri; tanpa ini
                            // Android menunggu ketukan dan gambarnya diam di
                            // frame pertama.
                            settings.mediaPlaybackRequiresUserGesture = false
                            // Frame pemutar berdiri di ranah lain dari pangkalan
                            // halaman pembungkus, jadi kukinya harus diterima.
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    error: WebResourceError,
                                ) {
                                    // Permintaan susulan untuk isi halaman tidak
                                    // menentukan apa-apa.
                                    if (!request.isForMainFrame &&
                                        !request.url.toString().startsWith(EmbedBase)
                                    ) {
                                        return
                                    }
                                    if (keadaan != LiveState.Memuat) return
                                    if (error.errorCode !in KodeSambungan) return

                                    Log.w(
                                        TagPemutar,
                                        "pemutar tidak dimuat, kode ${error.errorCode}",
                                    )
                                    keadaan = LiveState.Gagal
                                }

                                // Sambungan yang hidup tapi ditolak YouTube tidak
                                // pernah lewat onReceivedError, jadi tanpa ini
                                // penolakannya hanya tampak sebagai kotak kosong.
                                override fun onReceivedHttpError(
                                    view: WebView,
                                    request: WebResourceRequest,
                                    respons: WebResourceResponse,
                                ) {
                                    if (!request.isForMainFrame &&
                                        !request.url.toString().startsWith(EmbedBase)
                                    ) {
                                        return
                                    }
                                    if (keadaan != LiveState.Memuat) return
                                    if (respons.statusCode < 400) return

                                    Log.w(TagPemutar, "pemutar ditolak, http ${respons.statusCode}")
                                    keadaan = LiveState.Gagal
                                }

                                override fun onReceivedSslError(
                                    view: WebView,
                                    handler: SslErrorHandler,
                                    error: SslError,
                                ) {
                                    // Perilaku bawaan WebView tetap
                                    // dipertahankan: permintaan yang ssl-nya
                                    // tidak sah dibatalkan.
                                    handler.cancel()
                                }
                            }

                            wadah.value = this
                            // Halaman tidak dimuat sebelum kotaknya punya
                            // ukuran: pemutar YouTube mengambil ukurannya saat
                            // terbentuk, dan ukuran nol membuat tingginya
                            // terlanjur nol seterusnya.
                            addOnLayoutChangeListener(
                                object : View.OnLayoutChangeListener {
                                    override fun onLayoutChange(
                                        v: View,
                                        kiri: Int,
                                        atas: Int,
                                        kanan: Int,
                                        bawah: Int,
                                        kiriLama: Int,
                                        atasLama: Int,
                                        kananLama: Int,
                                        bawahLama: Int,
                                    ) {
                                        if (kanan - kiri <= 0 || bawah - atas <= 0) return
                                        v.removeOnLayoutChangeListener(this)
                                        muat(v as WebView, id)
                                    }
                                },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Indikator memuat menggerakkan animasi tanpa henti, jadi ia tidak
            // dipasang selama bagian ini belum terlihat.
            if (dekatLayar && tenang && keadaan == LiveState.Memuat) LiveLoading()
        }

        Spacer(Modifier.height(12.dp))

        if (keadaan == LiveState.Gagal) {
            LiveFailed(onRetry = { percobaan++ })
            Spacer(Modifier.height(12.dp))
        }

        SecondaryButton(
            text = stringResource(R.string.rm_buka_youtube),
            onClick = { bukaTautan(konteks, tautan) },
            iconRes = R.drawable.ic_external_link,
            iconAtEnd = true,
        )
    }

    DisposableEffect(lifecycle, id) {
        val pengamat = LifecycleEventObserver { _, peristiwa ->
            when (peristiwa) {
                // Siaran yang dibiarkan jalan terus tetap berbunyi saat aplikasi
                // ditinggalkan, jadi pemutarnya dijeda lebih dulu.
                Lifecycle.Event.ON_STOP -> wadah.value?.onPause()
                Lifecycle.Event.ON_START -> wadah.value?.onResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(pengamat)

        onDispose {
            lifecycle.removeObserver(pengamat)
            wadah.value?.let { pemutar ->
                pemutar.stopLoading()
                pemutar.loadUrl("about:blank")
                // destroy() menuntut view-nya sudah lepas dari induknya.
                (pemutar.parent as? ViewGroup)?.removeView(pemutar)
                pemutar.destroy()
            }
            wadah.value = null
        }
    }
}

/** Keterangan selama gambar pertama pemutar belum tergambar. */
@Composable
private fun LiveLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Scrim)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = Color.White,
            strokeWidth = 2.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.rm_live_memuat),
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
    }
}

/** Keadaan gagal: pesannya dan satu tombol coba lagi. */
@Composable
private fun LiveFailed(onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = stringResource(R.string.rm_live_gagal),
        fontSize = 13.sp,
        lineHeight = 19.5.sp,
        color = colors.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))
    SecondaryButton(
        text = stringResource(R.string.rm_live_cobaLagi),
        onClick = onRetry,
    )
}
