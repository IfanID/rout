package com.rout.app.runningman.viu

import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * Penyaring permintaan iklan di pemutar Viu.
 *
 * Iklannya datang dari Google Ad Manager. Alamat tag-nya tertulis di konfigurasi
 * halaman Viu sendiri: `ad_tag` dan `ad_stuff` menunjuk
 * `pubads.g.doubleclick.net/gampad/ads` dengan akun `94348418`, jadi menolak host
 * itu sudah cukup untuk menghentikan pengunduhan materi iklannya. Akhiran yang
 * dipakai menangkap ketiga host yang terlihat di sana sekaligus, yaitu
 * `pubads`, `securepubads`, dan `googleads`.
 *
 * Ini penyaringan yang disengaja: Rout sengaja menolak permintaan iklan Viu,
 * bukan cuma menyembunyikannya. Sebabnya, lapisan iklan Bitmovin jatuh di luar
 * cabang pemutar yang dipertahankan skrip fokus, sehingga yang terdengar cuma
 * suaranya tanpa gambarnya. Karena itu iklan yang tidak bisa ditampilkan dengan
 * benar lebih baik tidak diunduh sama sekali.
 *
 * Balasannya VAST kosong, bukan galat HTTP: pemutar diberi tahu "tidak ada
 * iklan", jadi ia melanjutkan ke konten tanpa menganggapnya kegagalan. Itu sama
 * dengan jawaban peladen iklan saat persediaan iklannya habis, dan lebih halus
 * daripada permintaan yang gagal di tingkat sambungan.
 *
 * Tidak disaring di sini: permintaan iklan yang datang dari host lain milik Viu
 * sendiri. Host itu baru bisa dipastikan kalau nanti terbukti masih ada iklan
 * yang lolos, dan sampai sekarang yang terlihat di halaman Viu cuma Ad Manager.
 */
internal fun hostIklanViu(host: String): Boolean {
    val nama = host.lowercase()
    return nama == DOMAIN_IKLAN || nama.endsWith(".$DOMAIN_IKLAN")
}

private const val DOMAIN_IKLAN = "doubleclick.net"

/** Isi balasan "tidak ada iklan": VAST kosong yang tetap sah. */
private const val VAST_KOSONG = """<?xml version="1.0" encoding="UTF-8"?><VAST version="3.0"></VAST>"""

/**
 * Balasan untuk permintaan tag iklan.
 *
 * Header CORS disertakan karena tag ini biasanya diminta lewat permintaan
 * lintas ranah; tanpa header itu jawabannya ditolak di sisi halaman dan
 * hasilnya kembali jadi kegagalan yang justru ingin dihindari.
 */
internal fun balasanTanpaIklan(): WebResourceResponse = WebResourceResponse(
    "text/xml",
    "utf-8",
    200,
    "OK",
    mapOf("Access-Control-Allow-Origin" to "*"),
    ByteArrayInputStream(VAST_KOSONG.toByteArray(Charsets.UTF_8)),
)
