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
 *
 * Posisi tontonan tidak dikelola di sini: riwayatnya biarlah milik pemutar
 * abyss sendiri. Yang diperbaiki cuma putarnya, supaya episodenya jalan sendiri
 * tanpa disentuh.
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
 * Skrip di halaman ini menutup lapisan iklan pemutar, lalu memutar episodenya
 * tanpa menunggu disentuh. Autoplaynya hanya di awal dan lewat `jwplayer` yang
 * sama dengan kendali bawaan: `play()` dicoba terus sampai videonya benar-benar
 * jalan, dengan batas sekitar delapan detik sebagai jaring pengaman. Skrip
 * berhenti dan tidak pernah mencoba lagi begitu videonya jalan, dialog
 * lanjut-menonton muncul, atau pemakai menyentuh pemutarnya. Keadaan `playing`
 * dan `buffering` tidak pernah diganggu, sebab bar kemajuan jwplayer dibaca
 * lewat sentuhan yang sama. Elemen `<video>` tidak dipanggil langsung;
 * memutarnya di luar jwplayer membuat kendali pemutar, termasuk bar kemajuan,
 * tidak sinkron.
 *
 * Dialog lanjut-menonton milik pemutar abyss diperlakukan sebaliknya: begitu
 * dialog itu terlihat, putar otomatis berhenti dan tombolnya tidak pernah
 * ditekan skrip, jadi pemakainya yang memilih.
 *
 * Penutupan lapisan bekerja karena pembungkus dan iframe se-asal
 * (`player.abyssplayer.com`); kalau tidak, penutupannya gagal diam-diam dan
 * pemutar kembali ke perilaku manual.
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
        // Lapisan iklan halaman pemutar baru menyingkir setelah dua ketukan,
        // sebab antreannya berisi dua iklan. Ketukan itu dilakukan dari sini
        // selama autoplay masih berjalan, dan tidak menahan putarnya.
        function hapusLapisan() {
          var dokumen = dokPemutar();
          if (!dokumen) return;
          var lapisan = dokumen.getElementById('overlay');
          if (!lapisan) return;
          try { lapisan.click(); } catch (e) {}
          try { lapisan.click(); } catch (e) {}
        }
        // Lapisan iklan hilang kalau elemennya sudah tidak ada lagi. Dipakai
        // untuk menahan `play()` sampai iklannya benar-benar tersingkir.
        function lapisanHilang() {
          var dokumen = dokPemutar();
          if (!dokumen) return false;
          return !dokumen.getElementById('overlay');
        }
        // Bar kemajuan jwplayer menandai dirinya dengan kelas `jw-flag-dragging`
        // selama titiknya ditahan dan digeser. Selama itu jwplayer sendiri yang
        // menjeda videonya, dan keadaan `paused` itu tidak boleh disalahartikan
        // sebagai pemutar yang belum jalan: `play()` yang dikirim di situ
        // menarik videonya jalan lagi sehingga titiknya lepas dari jari.
        function sedangDigeser() {
          var dokumen = dokPemutar();
          if (!dokumen || typeof dokumen.querySelector !== 'function') return false;
          return !!dokumen.querySelector('.jw-flag-dragging');
        }
        // Keadaan pemutar, atau null kalau belum terpasang. Angka dan statusnya
        // dibaca satu per satu di dalam penjagaan sendiri, sebab pemutar yang
        // belum siap bisa melempar di salah satu pembacaan saja.
        function keadaanPemutar() {
          var jendela = jendelaPemutar();
          if (!jendela || !jendela.jwplayer) return null;
          try {
            var pemutar = jendela.jwplayer();
            if (!pemutar) return null;
            var detik = 0;
            var durasi = 0;
            var keadaan = '';
            try { if (typeof pemutar.getPosition === 'function') detik = Number(pemutar.getPosition()) || 0; } catch (e) {}
            try { if (typeof pemutar.getDuration === 'function') durasi = Number(pemutar.getDuration()) || 0; } catch (e) {}
            try { if (typeof pemutar.getState === 'function') keadaan = pemutar.getState() || ''; } catch (e) {}
            return { pemutar: pemutar, detik: detik, durasi: durasi, keadaan: keadaan };
          } catch (e) {
            return null;
          }
        }
        // Sentuhan pemakai pada pemutarnya berarti kendali sudah pindah ke
        // tangannya. Mulai saat itu paksaan putar tidak pernah jalan lagi, jadi
        // video tidak bisa terputar sendiri setelah pemakai menjeda atau
        // menggeser bar. Ketukan pada lapisan iklan dikecualikan: itu memang
        // cara menyingkirkannya. Selama jarinya masih menekan, pemeriksaannya
        // dilewati sama sekali. Pendengarnya pasif supaya cara sentuh halaman
        // pemutarnya tidak ikut berubah.
        var jariMenekan = false;
        var pemakaiMenyentuh = false;
        function catatSentuh(nama) {
          var k = keadaanPemutar();
          console.log('[Rout] ' + nama + ' keadaan=' + (k ? k.keadaan : 'n/a') +
            ' detik=' + (k ? Math.round(k.detik) : 0));
        }
        function tekanMulai(peristiwa) {
          jariMenekan = true;
          var sasaran = peristiwa && peristiwa.target;
          if (!sasaran || sasaran.id !== 'overlay') pemakaiMenyentuh = true;
          catatSentuh('tekan');
        }
        function tekanSelesai() { jariMenekan = false; catatSentuh('lepas'); }
        var sentuhPada = null;
        function pasangSentuh() {
          var dokumen = dokPemutar();
          if (!dokumen || dokumen === sentuhPada) return;
          var opsi = { capture: true, passive: true };
          try {
            dokumen.addEventListener('pointerdown', tekanMulai, opsi);
            dokumen.addEventListener('pointerup', tekanSelesai, opsi);
            dokumen.addEventListener('pointercancel', tekanSelesai, opsi);
            dokumen.addEventListener('touchstart', tekanMulai, opsi);
            dokumen.addEventListener('touchend', tekanSelesai, opsi);
            dokumen.addEventListener('touchcancel', tekanSelesai, opsi);
            sentuhPada = dokumen;
          } catch (e) {}
        }
        // Pemutar dianggap sudah berjalan kalau statusnya `playing`, waktunya
        // sudah lewat nol, atau elemen `<video>`-nya tidak dijeda. Status
        // `buffering` sengaja tidak dihitung sendiri: itu keadaan yang muncul
        // sesaat setelah bar kemajuan digeser, dan menghentikan autoplay di situ
        // membuatnya berhenti sebelum videonya benar-benar jalan.
        function sedangJalan() {
          var k = keadaanPemutar();
          if (k && (k.keadaan === 'playing' || k.detik > 0)) return true;
          var dokumen = dokPemutar();
          if (dokumen) {
            var video = dokumen.querySelector('video');
            if (video && !video.paused && !video.ended) return true;
          }
          return false;
        }
        // Putar diminta hanya saat pemutarnya benar-benar diam: statusnya belum
        // ada, `idle`, atau `paused`. Keadaan `playing` dan `buffering` sengaja
        // tidak disentuh, sebab memanggil `play()` di tengah geseran bar
        // kemajuan membatalkan geserannya. Saat bar benar-benar digeser,
        // permintaannya ditahan sama sekali: jwplayer menjeda sendiri selama
        // geseran, dan jeda itu bukan tanda pemutarnya belum jalan. Jalur
        // jwplayer ini sama dengan kendali bawaannya; elemen `<video>` tidak
        // dipanggil langsung. Mengembalikan true kalau `play()` dikirim.
        function mintaPutar() {
          var k = keadaanPemutar();
          if (!k) return false;
          if (sedangDigeser()) return false;
          var diam = k.keadaan === '' || k.keadaan === 'idle' || k.keadaan === 'paused';
          if (!diam || typeof k.pemutar.play !== 'function') return false;
          console.log('[Rout] mintaPutar -> play() keadaan=' + k.keadaan);
          try { k.pemutar.play(); } catch (e) {}
          return true;
        }
        pasangUkuran();
        window.addEventListener('resize', pasangUkuran);
        [0, 300, 1000, 2000, 4000].forEach(function (t) { setTimeout(pasangUkuran, t); });
        // Dialog lanjut-menonton abyss menahan putar dan menunggu pilihan
        // pemakai. Selama dialognya terlihat, putar otomatis dihentikan; skrip
        // tidak pernah menekan tombolnya, jadi pemakainya yang menentukan.
        function adaDialogLanjut() {
          var dokumen = dokPemutar();
          if (!dokumen || !dokumen.body) return false;
          // textContent dipakai, bukan innerText: innerText memaksa tata ulang
          // halaman pemutar dan pemeriksaan berkala itu sendiri yang membuat
          // pemutarannya tersendat.
          var teks = dokumen.body.textContent || '';
          if (/continue watching/i.test(teks)) return true;
          var tombol = dokumen.querySelectorAll('button, a, [role="button"]');
          var adaContinue = false;
          var adaCancel = false;
          for (var i = 0; i < tombol.length; i++) {
            var t = (tombol[i].textContent || '').replace(/\s+/g, ' ').trim().toLowerCase();
            if (t === 'continue') adaContinue = true;
            if (t.indexOf('cancel') === 0) adaCancel = true;
          }
          return adaContinue && adaCancel;
        }
        // Putar dicoba terus sampai videonya benar-benar jalan, bukan dijatah
        // beberapa kali: percobaan yang datang sebelum pemutarnya siap pernah
        // habis duluan sehingga videonya lama hitam. Percobaannya berhenti dan
        // tidak pernah dimulai lagi begitu videonya jalan, dialog
        // lanjut-menonton muncul, bar kemajuan digeser, atau pemakai menyentuh
        // pemutarnya. Batas empat puluh tik (sekitar delapan detik) cuma jaring
        // pengaman kalau pemutarnya gagal memuat. Jeda 200 ms dipakai supaya
        // tidak ada tambahan tunggu satu tik penuh saat pemutarnya baru siap.
        var tik = 0;
        var penjaga = null;
        function langkah() {
          tik++;
          if (tik > 40) { clearInterval(penjaga); return; }
          pasangSentuh();
          if (pemakaiMenyentuh) { console.log('[Rout] autoplay mati: pemakai menyentuh'); clearInterval(penjaga); return; }
          if (sedangDigeser()) { console.log('[Rout] autoplay mati: bar kemajuan digeser'); clearInterval(penjaga); return; }
          hapusLapisan();
          if (!lapisanHilang()) return;
          if (jariMenekan) return;
          if (adaDialogLanjut()) { console.log('[Rout] autoplay mati: ada dialog'); clearInterval(penjaga); return; }
          if (sedangJalan()) { console.log('[Rout] autoplay mati: video jalan'); clearInterval(penjaga); return; }
          mintaPutar();
        }
        penjaga = setInterval(langkah, 200);
        // Iframe biasanya selesai memuat sebelum tik berikutnya, jadi langkah
        // dijalankan segera saat itu supaya iklannya lekas tersingkir dan
        // putarnya lekas diminta.
        var kotak = document.getElementById('pemutar');
        if (kotak) {
          try { kotak.addEventListener('load', langkah); } catch (e) {}
        }
        langkah();
      </script>
    </body>
    </html>
""".trimIndent()
