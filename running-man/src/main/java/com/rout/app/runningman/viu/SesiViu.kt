package com.rout.app.runningman.viu

import android.content.Context
import android.webkit.CookieManager

/**
 * Penanda sesi Viu.
 *
 * Kredensial tidak pernah dibaca aplikasi. Setelah masuk, JWT akunnya tinggal di
 * cookie `token` milik WebView, dan penanda di sini cuma memberi tahu UI bahwa
 * sesinya ada. Karena itu halaman Episode by.viu tetap tampil tanpa masuk; yang
 * butuh sesi hanya pemutaran episode premium.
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
        simpanan(konteks).getBoolean(KUNCI, false) && adaToken()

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

    /** Cookie `token` ada dan berisi, walau belum tentu milik akun. */
    private fun adaToken(): Boolean {
        val jar = runCatching { CookieManager.getInstance().getCookie(ALAMAT) }.getOrNull()
            ?: return false
        return jar.split("; ").any { bagian ->
            bagian.startsWith("token=") && bagian.removePrefix("token=").isNotBlank()
        }
    }

    private fun simpanan(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
