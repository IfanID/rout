package com.rout.app.runningman.klip

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebChromeClient.CustomViewCallback
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.runningman.R
import com.rout.app.runningman.beranda.uaChrome
import com.rout.app.runningman.ui.LayarPenuh
import com.rout.app.runningman.ui.aktifitasDari
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Mutu klip di sisi SBS: 1280x720. */
private const val MutuTinggi = "05"

/** Mutu klip di sisi SBS: 856x480. */
private const val MutuRendah = "01"

/** Pustaka hls.js yang dibundel bersama aplikasi. */
private const val BerkasHls = "klip/hls.min.js"

/** Penanda log halaman pemutar, berguna saat halamannya sendiri gagal. */
private const val TagKlip = "RoutKlip"

/**
 * Asal dokumen pemutar.
 *
 * Halamannya dimuat lewat `loadDataWithBaseURL` supaya punya asal yang tetap,
 * bukan `null`. Playlist dan potongan videonya disajikan SBS dengan
 * `Access-Control-Allow-Origin: *`, jadi asal ini diterima dan `hls.js` boleh
 * mengunduhnya.
 */
private const val AsalHalaman = "https://localhost/"

/** Keadaan pengambilan alamat putar. */
private sealed interface Sumber {
    data object Memuat : Sumber
    data object TakBisa : Sumber
    data class Siap(val alamat: String) : Sumber
}

/**
 * Pemutar satu klip di dalam kotak halaman klip.
 *
 * Yang diputar adalah berkas HLS klipnya, bukan halaman pemutar SBS. Alasannya
 * bukan selera: pemutar SBS lambat mulai dan berhenti-timbul di WebView ini
 * karena logika iklannya dan potongan videonya yang gagal dimuat, dan keduanya
 * berada di dalam mesin pemutarnya sendiri, di luar jangkauan aplikasi. Halaman
 * web Rout memilih jalur yang sama, memutar HLS-nya langsung, dan itu berjalan
 * lancar.
 *
 * Alamat playlist-nya diambil dari endpoint `preview` SBS saat mau memutar,
 * karena token di dalamnya cuma berlaku sekitar dua jam. Kualitasnya diminta
 * lebih dulu menurut keadaan jaringan, sebab playlist klip cuma berisi satu
 * kualitas dan pemutarnya tidak bisa menurunkan sendiri saat jaringan melambat.
 *
 * Pemutarannya memakai `hls.js` yang dibundel di dalam aplikasi, dengan kendali
 * putar bawaan WebView: tombol putar, durasi, suara, dan layar penuh. Layar
 * penuhnya ditangani [LayarPenuh], sama seperti pemutar abyss.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun KlipPlayer(
    repositori: KlipRepositori,
    id: String,
    poster: String?,
    judul: String,
    modifier: Modifier = Modifier,
) {
    if (id.isBlank()) return

    val konteks = LocalContext.current
    val aktifitas = remember(konteks) { aktifitasDari(konteks) }
    val layarPenuh = remember(aktifitas) { aktifitas?.let { LayarPenuh(it) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var penuh by remember { mutableStateOf(false) }
    // Halaman pemutar baru dimuat setelah kotaknya berukuran. Tinggi viewport
    // tata letak yang nol saat pemuatan membuat pemutarnya terlanjur setinggi
    // nol, dan ukuran itu ikut terbawa seterusnya; pemutar abyss sudah pernah
    // kena hal yang sama.
    var ukuranSiap by remember { mutableStateOf(false) }
    var halamanSiap by remember { mutableStateOf(false) }
    var pesanHalaman by remember { mutableStateOf(false) }
    val pandang = remember { mutableStateOf<WebView?>(null) }
    // Alamat yang sudah dimuat ke WebView, supaya halamannya tidak dimuat ulang
    // tiap kali composable ini digambar lagi.
    val terakhirDimuat = remember { mutableStateOf<String?>(null) }

    val sumber by produceState<Sumber>(Sumber.Memuat, repositori, id) {
        value = Sumber.Memuat
        val alamat = repositori.alamatPutar(id, pilihMutu(konteks))
        value = if (alamat.isNullOrBlank()) Sumber.TakBisa else Sumber.Siap(alamat)
    }

    // Pustaka hls.js dibaca dari aset sekali, di luar utas utama, lalu
    // ditanamkan di halaman pemutarnya.
    val pustaka by produceState("") {
        value = withContext(Dispatchers.IO) { bacaHls(konteks) }
    }

    // Jaring pengaman: halaman yang tidak juga selesai dimuat ditulis apa
    // adanya, supaya kegagalannya tidak berwujud kotak hitam tanpa sebab.
    LaunchedEffect(sumber, halamanSiap) {
        if (halamanSiap || sumber !is Sumber.Siap) return@LaunchedEffect
        delay(8_000)
        if (!halamanSiap) pesanHalaman = true
    }

    // Tombol kembali sistem menutup layar penuh lebih dulu. Saat tidak penuh,
    // tombolnya dibiarkan ke halaman klip supaya kembali tetap berjalan.
    BackHandler(enabled = penuh) {
        layarPenuh?.mintaKeluar()
        penuh = false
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

    Box(modifier.background(Color.Black)) {
        AndroidView(
            factory = { konteksView ->
                WebView(konteksView).apply {
                    setBackgroundColor(AndroidColor.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    // Klipnya harus jalan sendiri; tanpa ini Android menunggu
                    // ketukan dan gambarnya diam di frame pertama.
                    settings.mediaPlaybackRequiresUserGesture = false
                    // Sama seperti pemutar abyss: sebagian penyaji media menolak
                    // WebView yang menandai dirinya sendiri, jadi user agent
                    // Chrome dipasang.
                    settings.userAgentString = uaChrome(konteksView)
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = false
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            halamanSiap = true
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            // Galat dokumen utama ditulis ke log; galat potongan
                            // video sudah dilaporkan halaman pemutarnya sendiri.
                            if (request.isForMainFrame) {
                                Log.d(TagKlip, "galat ${error.errorCode} ${request.url}")
                            }
                        }
                    }

                    // Tanpa WebChromeClient, tombol layar penuh di kendali
                    // bawaan tidak berbuat apa-apa.
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(pesan: ConsoleMessage): Boolean {
                            Log.d(TagKlip, "${pesan.message()} (${pesan.sourceId()}:${pesan.lineNumber()})")
                            return true
                        }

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

                    pandang.value = this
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
                                ukuranSiap = true
                            }
                        },
                    )
                }
            },
            update = { pemutar ->
                val misi = sumber
                if (ukuranSiap && misi is Sumber.Siap && pustaka.isNotEmpty() &&
                    terakhirDimuat.value != misi.alamat
                ) {
                    terakhirDimuat.value = misi.alamat
                    pemutar.loadDataWithBaseURL(
                        AsalHalaman,
                        halamanKlip(pustaka, misi.alamat, poster, judul),
                        "text/html",
                        "utf-8",
                        null,
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Kegagalan ditulis DI ATAS pemutarnya, bukan menggantikannya, supaya
        // kotaknya tidak berubah tinggi dan posternya tetap terlihat.
        val pesan = when (sumber) {
            Sumber.Memuat -> stringResource(R.string.rm_klip_menyiapkan)
            Sumber.TakBisa -> stringResource(R.string.rm_klip_tak_bisa)
            is Sumber.Siap -> if (pesanHalaman) stringResource(R.string.rm_klip_tak_termuat) else null
        }
        if (pesan != null) {
            Text(
                text = pesan,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * Mutu yang diminta dari SBS menurut keadaan jaringan.
 *
 * 480p butuh sekitar 1,9 Mbps dan 720p sekitar 3,6 Mbps. Di bawah 3 Mbps, 720p
 * sudah tidak cukup dan klipnya tersendat sampai selesai; itu sebabnya di
 * jaringan lambat mutunya diturunkan sejak awal. Saat kecepatannya tidak bisa
 * dibaca, 480p yang dipilih, sebab pilihan itu yang masih jalan di jaringan
 * lemah.
 */
private fun pilihMutu(konteks: Context): String {
    val pengelola = konteks.getSystemService(Context.CONNECTIVITY_SERVICE)
        as? ConnectivityManager ?: return MutuRendah
    val jaringan = pengelola.activeNetwork ?: return MutuRendah
    val sifat = pengelola.getNetworkCapabilities(jaringan) ?: return MutuRendah
    return if (sifat.linkDownstreamBandwidthKbps >= 3_000) MutuTinggi else MutuRendah
}

/** Isi hls.js, atau string kosong kalau asetnya tidak terbaca. */
private fun bacaHls(konteks: Context): String =
    try {
        konteks.assets.open(BerkasHls).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        ""
    }

/** Halaman pemutar: satu elemen video, pesannya, lalu hls.js dan skrip pemula. */
private fun halamanKlip(pustaka: String, alamat: String, poster: String?, judul: String): String {
    val label = atribut(judul.ifBlank { "Klip" })
    // Poster SBS disajikan lewat http, sedangkan halamannya berjalan di https,
    // jadi peramban memblokirnya sebagai isi campuran. Yang http dibuang saja
    // daripada memicu galat yang tidak berguna.
    val posterAtribut = poster
        ?.takeIf { it.startsWith("https://") }
        ?.let { " poster=\"${atribut(it)}\"" }
        .orEmpty()

    return """
        <!DOCTYPE html>
        <html lang="id">
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width, initial-scale=1">
          <title>$label</title>
          <style>
            html, body { margin: 0; padding: 0; background: #000; overflow: hidden; }
            #pemutar {
              display: block;
              width: 100%;
              aspect-ratio: 16 / 9;
              min-height: 120px;
              object-fit: contain;
              background: #000;
            }
            #pesan { position: absolute; left: 8px; right: 8px; bottom: 8px; margin: 0;
                     padding: 6px 10px; border-radius: 8px;
                     background: rgb(0 0 0 / 0.72); color: #fff;
                     font: 13px/1.4 system-ui, sans-serif; }
            #pesan:empty { display: none; }
          </style>
        </head>
        <body>
          <video id="pemutar" controls playsinline preload="metadata"$posterAtribut aria-label="$label"></video>
          <p id="pesan" role="status"></p>
          <script>$pustaka</script>
          <script>
            var ROUT_SUMBER = ${kutip(alamat)};
            $SkripHalaman
          </script>
        </body>
        </html>
    """.trimIndent()
}

/**
 * Skrip pemula halaman.
 *
 * `hls.js` dipakai lebih dulu karena ia yang menggambar videonya lewat
 * compositor WebView, bukan permukaan sistem terpisah; itu menghindari kotak
 * hitam yang dulu muncul di perangkat ini. Pekerja latarnya dimatikan: di
 * WebView, pekerja yang dibuat dari alamat blob kadang ditolak saat dokumennya
 * dimuat dari data, dan menyalakannya di utas utama jauh lebih ringan daripada
 * gagal sama sekali.
 *
 * Autoplay yang bersuara bisa ditolak walau WebView sudah mengizinkan media
 * tanpa sentuhan, jadi percobaan keduanya tanpa suara, dengan keterangan supaya
 * tidak terlihat seperti klip yang rusak.
 */
private val SkripHalaman = """
    (function () {
      var v = document.getElementById('pemutar');
      var p = document.getElementById('pesan');
      function tulis(t) { p.textContent = t || ''; }
      function mulai() {
        var janji = v.play();
        if (!janji || !janji.catch) return;
        janji.catch(function () {
          v.muted = true;
          var ulang = v.play();
          if (ulang && ulang.catch) ulang.catch(function () {
            tulis('Tekan tombol putar untuk memutar klip.');
          });
        });
      }
      if (window.Hls && Hls.isSupported()) {
        var hls = new Hls({ enableWorker: false });
        hls.on(Hls.Events.MANIFEST_PARSED, function () { mulai(); });
        hls.on(Hls.Events.ERROR, function (peristiwa, galat) {
          if (!galat || !galat.fatal) return;
          tulis('Klip ini gagal diputar.');
          try { hls.destroy(); } catch (e) {}
        });
        hls.loadSource(ROUT_SUMBER);
        hls.attachMedia(v);
      } else if (v.canPlayType('application/vnd.apple.mpegurl')) {
        v.src = ROUT_SUMBER;
        v.addEventListener('loadedmetadata', mulai, { once: true });
      } else {
        tulis('Peramban ini tidak bisa memutar klip ini.');
      }
    })();
""".trimIndent()

/** Teks untuk atribut HTML. */
private fun atribut(nilai: String): String = nilai
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")

/** Nilai untuk disisipkan sebagai literal JavaScript. */
private fun kutip(nilai: String): String =
    JSONObject.quote(nilai).replace("<", "\\u003c")
