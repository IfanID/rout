package com.rout.app.runningman.viu

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rout.app.runningman.R
import com.rout.app.runningman.beranda.uaChrome

/**
 * Layar masuk Viu: WebView penuh dengan bilah atas berisi alamat host, tombol
 * selesai, dan bilah progres.
 *
 * Setelah masuk, sesinya tinggal di cookie jar WebView. Cookie `token`-nya
 * dipinjam sebentar saat episode berbayar diminta, supaya alirannya terbuka di
 * pemutar Media3; Rout tidak menyimpannya dan tidak mengirimnya ke mana pun
 * selain Viu. WebView-nya sendiri tetap tersedia sebagai jalur cadangan.
 *
 * [onSelesai] diberi true bila cookie berubah selama layar ini terbuka, tanda
 * ada sesi baru. Itu satu-satunya petunjuk yang bisa dibaca sisi Rout tanpa
 * menyentuh sandi, jadi penandanya perkiraan yang jujur: kalau pemakai menutup
 * layar ini tanpa sungguh masuk, penandanya bisa saja ikut menyala.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ViuLoginScreen(onSelesai: (Boolean) -> Unit) {
    var progres by remember { mutableIntStateOf(0) }
    var host by remember { mutableStateOf("viu.com") }
    var pandang by remember { mutableStateOf<WebView?>(null) }

    // Cookie saat halaman dibuka disimpan sebagai pembanding: tanpa pembanding
    // ini, sesi tamu dan sesi akun tidak bisa dibedakan.
    val awal by remember { mutableStateOf(CookieManager.getInstance().getCookie(AlamatViu)) }
    val colors = MaterialTheme.colorScheme

    // Menutup layar selalu lewat sini supaya cookie dibandingkan dulu.
    fun tutup() {
        val pengelola = CookieManager.getInstance()
        pengelola.flush()
        val berubah = pengelola.getCookie(AlamatViu)?.let { it != awal } ?: false
        onSelesai(berubah)
    }

    // Tombol kembali menelusuri riwayat halaman dulu, baru menutup layarnya.
    BackHandler {
        val view = pandang
        if (view != null && view.canGoBack()) view.goBack() else tutup()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            // Formulir masuk butuh ruang saat papan ketiknya terbuka; tanpa ini
            // kolom isian Viu tertutup papan ketik.
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.rm_viu_masuk),
                    fontSize = 15.sp,
                    lineHeight = 22.5.sp,
                    color = colors.onSurface,
                )
                Text(
                    text = host,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = ::tutup) {
                Text(
                    text = stringResource(R.string.rm_viu_login_selesai),
                    color = colors.primary,
                )
            }
        }

        if (progres in 1..99) {
            LinearProgressIndicator(
                progress = { progres / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = colors.primary,
                trackColor = colors.surfaceContainerHigh,
                drawStopIndicator = {},
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(colors.surfaceContainerHigh),
            )
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { konteks ->
                WebView(konteks).apply {
                    setBackgroundColor(AndroidColor.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    // Halaman Viu menolak WebView yang menandai dirinya, jadi
                    // penanda bawaannya dibuang sebelum halamannya dimuat.
                    settings.userAgentString = uaChrome(konteks)

                    // Halaman masuk Viu menyisipkan isinya dari ranah lain, jadi
                    // kukinya harus diterima.
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(
                            view: WebView,
                            url: String?,
                            favicon: Bitmap?,
                        ) {
                            progres = 1
                            url?.let {
                                Uri.parse(it).host?.removePrefix("www.")?.let { h -> host = h }
                            }
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            progres = 0
                            // Cookie di-flush tiap halaman selesai supaya
                            // sesinya bertahan sampai layar ini ditutup.
                            CookieManager.getInstance().flush()
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean {
                            val alamat = request.url
                            if (alamat.scheme == "http" || alamat.scheme == "https") return false
                            // mailto:, tel:, intent:, dan sejenisnya diserahkan
                            // ke app lain.
                            runCatching {
                                view.context.startActivity(Intent(Intent.ACTION_VIEW, alamat))
                            }
                            return true
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView, newProgress: Int) {
                            progres = newProgress
                        }

                        override fun onReceivedTitle(view: WebView, title: String?) {
                            val bersih = title?.trim().orEmpty()
                            if (bersih.isNotEmpty() && !bersih.startsWith("http")) host = bersih
                        }
                    }

                    pandang = this
                    // Bilah persetujuan Viu ditanam lebih dulu supaya layar
                    // masuknya tidak tertutup lapisan itu.
                    tanamCookieViu()
                    loadUrl(AlamatViu)
                }
            },
            onRelease = { view ->
                view.stopLoading()
                CookieManager.getInstance().flush()
                view.destroy()
            },
        )
    }
}

/** Halaman awal Viu, sama dengan yang dibuka pemutar; dari sini tombol masuknya. */
private const val AlamatViu = "https://www.viu.com/ott/id/id"
