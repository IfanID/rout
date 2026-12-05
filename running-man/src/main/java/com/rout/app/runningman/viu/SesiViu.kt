package com.rout.app.runningman.viu

import android.content.Context
import android.webkit.CookieManager
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Penanda sesi Viu.
 *
 * Setelah masuk, JWT akunnya tinggal di cookie `token` milik WebView. Nilainya
 * dipinjam sebentar dari sana untuk meminta aliran episode berbayar, tapi Rout
 * tidak menyimpannya sendiri dan tidak mengirimnya ke mana pun selain Viu. Penanda
 * di sini cuma memberi tahu UI bahwa sesinya ada, jadi halaman Episode by.viu
 * tetap tampil tanpa masuk; yang butuh sesi hanya pemutaran episode premium.
 *
 * Penandanya sengaja ikut memeriksa cookie: kalau pemakai membersihkan data
 * aplikasi, penanda yang tersisa tidak boleh lagi dianggap sesi yang hidup.
 */
internal object SesiViu {

    private const val BERKAS = "viu_session"
    private const val KUNCI = "sudah_masuk"
    private const val ALAMAT = "https://www.viu.com/"

    /** True bila penandanya tersimpan dan cookie sesinya masih ada. */
    fun sudahMasuk(konteks: Context): Boolean =
        simpanan(konteks).getBoolean(KUNCI, false) && tokenAktif() != null

    /** Menyimpan penanda sesi setelah layar masuk ditutup. */
    fun simpan(konteks: Context, masuk: Boolean) {
        simpanan(konteks).edit().putBoolean(KUNCI, masuk).apply()
    }

    /**
     * Keluar: penandanya dibuang dan cookie sesinya kedaluwarsa.
     *
     * Hanya cookie `token` yang dihapus, bukan seluruh cookie jar, sebab cookie
     * persetujuan Viu ditanam ulang oleh pemutarnya dan tidak ada hubungannya
     * dengan sesi akun.
     */
    fun lupakan(konteks: Context) {
        simpanan(konteks).edit().remove(KUNCI).apply()
        CookieManager.getInstance().apply {
            // Cookie sesi Viu dipasang untuk `.viu.com`, jadi penghapusnya juga
            // harus membawa Domain itu. Tanpa Domain, yang kedaluwarsa cuma
            // cookie host-only, dan pemutarnya tetap memutar sebagai akun.
            setCookie(ALAMAT, "token=; Domain=.viu.com; Path=/; Max-Age=0")
            setCookie(ALAMAT, "token=; Path=/; Max-Age=0")
            flush()
        }
    }

    /**
     * JWT akun dari cookie `token`, atau null kalau cookie itu tidak ada atau
     * kosong. Nilainya dipakai sebagai `Authorization: Bearer` saat meminta
     * aliran episode berbayar.
     */
    fun tokenAktif(): String? {
        val jar = runCatching { CookieManager.getInstance().getCookie(ALAMAT) }.getOrNull()
            ?: return null
        val mentah = jar.split("; ")
            .firstOrNull { it.startsWith("token=") }
            ?.removePrefix("token=")
            ?.takeIf { it.isNotBlank() }
            ?: return null
        // Cookie kerap datang ter-encode; JWT yang sudah polos tidak punya tanda
        // persen, jadi dekode hanya dijalankan kalau memang perlu.
        return if ('%' in mentah) {
            runCatching { URLDecoder.decode(mentah, StandardCharsets.UTF_8.name()) }
                .getOrDefault(mentah)
        } else {
            mentah
        }
    }

    private fun simpanan(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
