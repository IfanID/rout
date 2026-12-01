package com.rout.app.runningman.episode

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Message
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebChromeClient.CustomViewCallback
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rout.app.runningman.beranda.uaChrome
import com.rout.app.runningman.ui.LayarPenuh
import com.rout.app.runningman.ui.aktifitasDari
import com.rout.app.runningman.ui.bukaTautan

/**
 * Asal dokumen pembungkus. Pemutar abyss menolak dibuka langsung sebagai
 * dokumen utama, jadi permintaannya datang dari halaman pembungkus ini.
 */
private const val AsalPembungkus = "https://player.abyssplayer.com/"

/** Penanda log pesan halaman pemutar, berguna saat halamannya sendiri gagal. */
private const val TagAbyss = "RoutAbyss"

/**
 * Pemutar satu episode abyss di dalam kotak halaman menonton.
 *
 * Yang dimuat adalah halaman pembungkus berisi satu iframe ke [pemutar], bukan
 * alamat pemutarnya langsung. Halaman pemutar abyss memeriksa apakah ia berada
 * di dalam frame; dibuka sebagai dokumen utama, ia mengalihkan pemakai ke
 * beranda abyss. Cara yang sama dipakai halaman web Rout, termasuk
 * `referrerpolicy="no-referrer"` dan tanpa sandbox, karena sandbox membuat
 * pemutarnya menolak berjalan.
 *
 * Kendali putar, mutu, dan suaranya tetap milik abyss. Layar penuhnya
 * ditangani [LayarPenuh], sama seperti pemutar Viu.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun AbyssPlayer(pemutar: String, modifier: Modifier = Modifier) {
    if (pemutar.isBlank()) return

    val konteks = LocalContext.current
    val aktifitas = remember(konteks) { aktifitasDari(konteks) }
    val layarPenuh = remember(aktifitas) { aktifitas?.let { LayarPenuh(it) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var penuh by remember { mutableStateOf(false) }
    val pandang = remember { mutableStateOf<WebView?>(null) }

    // Muat pertama dikerjakan dari dalam factory di bawah, saat kotaknya sudah
    // punya ukuran; efek ini hanya untuk episode berikutnya, supaya menekan
    // sebelum/sesudah benar-benar menukar video, bukan sekadar mengganti alamat
    // pada WebView yang sudah ada.
    var sudahMulai by remember { mutableStateOf(false) }
    LaunchedEffect(pemutar) {
        if (!sudahMulai) {
            sudahMulai = true
            return@LaunchedEffect
        }
        pandang.value?.let { muatPemutar(it, pemutar) }
    }

    // Tombol kembali sistem menutup layar penuh lebih dulu. Saat tidak penuh,
    // tombolnya dibiarkan ke halaman menonton supaya kembali tetap berjalan.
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
            pandang.value?.let { pemutarView ->
                pemutarView.stopLoading()
                pemutarView.loadUrl("about:blank")
                (pemutarView.parent as? ViewGroup)?.removeView(pemutarView)
                pemutarView.destroy()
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
                    // Episode harus bisa jalan sendiri; tanpa ini Android
                    // menunggu ketukan dan gambarnya diam di frame pertama.
                    settings.mediaPlaybackRequiresUserGesture = false
                    // Halaman abyss menolak WebView yang menandai dirinya
                    // sendiri, jadi user agent Chrome dipasang.
                    settings.userAgentString = uaChrome(konteksView)
                    // Sama seperti pemutar YouTube di beranda: mode ringkasan
                    // dimatikan supaya viewport tata letaknya tidak diturunkan
                    // dari tinggi isi halaman, dan viewport lebarnya dihormati.
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = false
                    // Media abyss disajikan dari ranah lain, jadi kukinya harus
                    // diterima.
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    // Jendela baru ditangani sendiri di onCreateWindow supaya
                    // iklan abyss tidak menendang pemutarnya dari WebView ini.
                    settings.setSupportMultipleWindows(true)
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)

                    webViewClient = object : WebViewClient() {
                        // Halaman pemutar abyss hanya boleh berada di dalam
                        // pembungkusnya. Kalau dokumen utamanya mencoba pindah
                        // ke tautan lain (iklan, pengalihan), pindahnya dibatalkan
                        // supaya pemutarnya tidak hilang di tengah jalan.
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean {
                            val alamat = request.url
                            if (alamat.scheme != "http" && alamat.scheme != "https") {
                                // mailto:, tel:, intent: dan sejenisnya diserahkan
                                // ke app lain.
                                bukaTautan(view.context, alamat.toString())
                                return true
                            }
                            // Perpindahan di dalam iframe (subframe) dibiarkan:
                            // pemutar memakai frame itu untuk dirinya sendiri.
                            if (!request.isForMainFrame) return false

                            val host = alamat.host.orEmpty()
                            val milikAbyss = host.endsWith("abyssplayer.com") ||
                                host.endsWith("abyss.to")
                            return !milikAbyss
                        }
                    }

                    // Tanpa WebChromeClient, tombol layar penuh di pemutar tidak
                    // berbuat apa-apa. Menolak onCreateWindow membuat iklan
                    // pop-under abyss tidak terbuka, sehingga pemutarnya tetap
                    // hidup di WebView ini.
                    webChromeClient = object : WebChromeClient() {
                        // Pesan konsol halaman pemutar diteruskan ke log aplikasi;
                        // kalau pemutarnya menolak jalan, alasannya biasanya cuma
                        // tampak di sini.
                        override fun onConsoleMessage(pesan: ConsoleMessage): Boolean {
                            Log.d(TagAbyss, "${pesan.message()} (${pesan.sourceId()}:${pesan.lineNumber()})")
                            return true
                        }

                        override fun onCreateWindow(
                            view: WebView,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message,
                        ): Boolean {
                            // true berarti permintaan jendela baru dianggap
                            // selesai tanpa jendela yang perlu dibuka.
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
                    // Halaman tidak dimuat sebelum kotaknya punya ukuran: tinggi
                    // viewport tata letak yang nol membuat pemutarnya terlanjur
                    // setinggi nol, dan ukuran nol itu ikut terbawa seterusnya.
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
                                muatPemutar(v as WebView, pemutar)
                            }
                        },
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Memuat halaman pembungkus untuk satu episode ke WebView yang sudah hidup. */
private fun muatPemutar(pemutarView: WebView, pemutar: String) {
    pemutarView.loadDataWithBaseURL(
        AsalPembungkus,
        pembungkusPemutar(pemutar),
        "text/html",
        "utf-8",
        null,
    )
}

/**
 * Halaman pembungkus berisi satu iframe ke halaman pemutar abyss.
 *
 * Ukurannya dipasang dalam piksel lewat skrip, bukan diserahkan pada persen atau
 * `vh`. Halaman pemutar abyss memakai `100vh` untuk tingginya, dan di WebView
 * tinggi viewport tata letak bisa nol, sehingga persen dan `vh` sama-sama jatuh
 * jadi nol dan pemutarnya tidak tergambar walau isinya jalan. Cara yang sama
 * sudah dipakai pemutar YouTube di beranda (`LiveSection`).
 *
 * Skrip di halaman ini menutup lapisan iklan pemutar, supaya pemakai tidak
 * perlu mengetuk segitiga dua kali, lalu memutar episode yang belum pernah
 * ditonton. Episode yang punya posisi tersimpan TIDAK dipaksa putar: pemutar
 * abyss menampilkan dialog lanjut-menonton untuknya, dan pemaksaan putar membuat
 * pemakai tidak sempat memilih Continue atau Cancel.
 *
 * Penutupan lapisan dan pembacaan posisi tontonan bekerja karena pembungkus dan
 * iframe se-asal (`player.abyssplayer.com`); kalau tidak, keduanya gagal
 * diam-diam dan pemutar kembali ke perilaku manual.
 *
 * `allow="autoplay"` ditambahkan karena Chrome menahan putar otomatis di dalam
 * iframe yang tidak menyebut izinnya. Dua atribut lain disalin dari halaman web
 * Rout: `referrerpolicy="no-referrer"` dan `allowfullscreen`.
 */
private fun pembungkusPemutar(pemutar: String): String = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html, body { margin: 0; padding: 0; background: #000; overflow: hidden; }
        #pemutar { border: 0; display: block; }
      </style>
    </head>
    <body>
      <iframe id="pemutar" src="$pemutar" allow="autoplay; fullscreen; encrypted-media; picture-in-picture" allowfullscreen referrerpolicy="no-referrer" scrolling="no"></iframe>
      <script>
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
          var u = ukuranPiksel();
          var akar = document.documentElement;
          var badan = document.body;
          var pemutar = document.getElementById('pemutar');
          if (akar) {
            akar.style.width = u.w + 'px';
            akar.style.height = u.h + 'px';
            akar.style.overflow = 'hidden';
          }
          if (badan) {
            badan.style.width = u.w + 'px';
            badan.style.height = u.h + 'px';
            badan.style.overflow = 'hidden';
          }
          if (pemutar) {
            pemutar.style.width = u.w + 'px';
            pemutar.style.height = u.h + 'px';
          }
        }
        function dokPemutar() {
          var f = document.getElementById('pemutar');
          if (!f) return null;
          try { return f.contentDocument; } catch (e) { return null; }
        }
        function jendelaPemutar() {
          var f = document.getElementById('pemutar');
          if (!f) return null;
          try { return f.contentWindow; } catch (e) { return null; }
        }
        // Slug episode, yaitu bagian setelah '/' pada alamat pemutarnya. Dipakai
        // untuk mencari posisi tontonan yang disimpan halaman abyss.
        function slugPemutar() {
          var jendela = jendelaPemutar();
          if (!jendela) return '';
          try {
            var jalur = (jendela.location.pathname || '').replace(/^\/+/, '');
            return jalur.split('/')[0];
          } catch (e) {
            return '';
          }
        }
        // Halaman pemutar menyimpan posisi tontonan di localStorage dengan kunci
        // "watching:" + slug dan nilai angka detik. Kunci itu yang diperiksa
        // lebih dulu; awalan kuncinya bisa berubah, jadi kalau tidak ketemu,
        // nilainya dicari pada kunci mana pun yang berakhiran slug.
        function sudahPernahDitonton() {
          var jendela = jendelaPemutar();
          var slug = slugPemutar();
          if (!jendela || !slug) return false;
          try {
            var simpanan = jendela.localStorage;
            var utama = Number(simpanan.getItem('watching:' + slug));
            if (isFinite(utama) && utama > 0) return true;
            for (var i = 0; i < simpanan.length; i++) {
              var kunci = simpanan.key(i);
              if (!kunci || kunci.length < slug.length) continue;
              if (kunci.slice(-slug.length) !== slug) continue;
              var nilai = Number(simpanan.getItem(kunci));
              if (isFinite(nilai) && nilai > 0) return true;
            }
          } catch (e) {}
          return false;
        }
        // Lapisan iklan halaman pemutar baru menyingkir setelah dua ketukan,
        // sebab antreannya berisi dua iklan. Ketukan itu dilakukan dari sini.
        // Lapisan yang belum pernah ada belum dianggap hilang: iframe bisa masih
        // memuat dokumen kosong saat pemeriksaan pertama.
        var pernahAda = false;
        function hapusLapisan() {
          var dokumen = dokPemutar();
          if (!dokumen) return false;
          var lapisan = dokumen.getElementById('overlay');
          if (!lapisan) return pernahAda;
          pernahAda = true;
          try { lapisan.click(); } catch (e) {}
          try { lapisan.click(); } catch (e) {}
          return !dokumen.getElementById('overlay');
        }
        // Pemutar abyss tidak memutar sendiri di perangkat sentuh, jadi putarnya
        // diminta dari sini. Gagal diam-diam: tombol play bawaannya tetap ada.
        function mintaPutar() {
          var jendela = jendelaPemutar();
          if (!jendela) return false;
          try {
            if (!jendela.jwplayer) return false;
            var pemutar = jendela.jwplayer();
            if (!pemutar || typeof pemutar.play !== 'function') return false;
            var keadaan = pemutar.getState ? pemutar.getState() : '';
            if (keadaan === 'playing') return true;
            if (keadaan === '' || keadaan === 'idle' || keadaan === 'paused') pemutar.play();
            return false;
          } catch (e) {
            return false;
          }
        }
        pasangUkuran();
        window.addEventListener('resize', pasangUkuran);
        [0, 300, 1000, 2000, 4000].forEach(function (t) { setTimeout(pasangUkuran, t); });
        // Autoplay hanya untuk episode yang belum pernah ditonton. Episode yang
        // sudah punya posisi tersimpan dibiarkan di tombol play, supaya pemakai
        // sempat memilih Continue atau Cancel pada dialog lanjut-menonton abyss.
        var tik = 0;
        var penjaga = setInterval(function () {
          tik++;
          if (tik > 150) { clearInterval(penjaga); return; }
          if (!hapusLapisan()) return;
          var jendela = jendelaPemutar();
          if (!jendela || !jendela.jwplayer) return;
          if (sudahPernahDitonton()) { clearInterval(penjaga); return; }
          if (mintaPutar()) clearInterval(penjaga);
        }, 300);
      </script>
    </body>
    </html>
""".trimIndent()
