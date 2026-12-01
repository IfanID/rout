package com.rout.app.runningman.viu

import android.webkit.CookieManager

// Cookie penanda Viu. Nama dan nilainya sama persis dengan yang ditulis halaman
// saat tombolnya ditekan, jadi menanamnya lebih dulu mencegah lapisan itu
// terbentuk sejak awal.
private const val AlamatCookieViu = "https://www.viu.com/"
private const val AtributCookieViu = "Domain=.viu.com; Path=/; Secure; SameSite=None"

/**
 * Menanam cookie penanda Viu sebelum halaman dimuat.
 *
 * Viu menampilkan bilah persetujuan (cookie `cookie_consent_accept`) dan lembar
 * "Nonton di Aplikasi" (cookie `home_web_to_app_banner`) selama kedua cookie itu
 * belum ada, lalu menutupnya sendiri beberapa saat kemudian. Nilai yang ditanam
 * di sini sama dengan yang ditulis halaman saat tombolnya ditekan, jadi kedua
 * lapisan itu tidak pernah dibuat. Cookie dibaca saat komponen Viu pertama
 * dirender, sebab itu penanamannya harus selesai sebelum halaman dimuat.
 *
 * Dipakai bersama oleh pemutar dan layar masuk, supaya layar masuknya tidak
 * tertutup bilah persetujuan.
 */
internal fun tanamCookieViu() {
    val cookie = CookieManager.getInstance()
    // Umurnya mengikuti halaman: persetujuan setahun, ajakan aplikasi seminggu.
    val setahun = 365L * 24 * 60 * 60
    val seminggu = 7L * 24 * 60 * 60
    cookie.setCookie(
        AlamatCookieViu,
        "cookie_consent_accept=true; $AtributCookieViu; Max-Age=$setahun",
    )
    cookie.setCookie(
        AlamatCookieViu,
        "home_web_to_app_banner=true; $AtributCookieViu; Max-Age=$seminggu",
    )
    cookie.flush()
}
