package com.rout.app.runningman.klip

import android.net.Uri

/**
 * Alamat halaman klip di situs SBS, dibentuk dari idnya.
 *
 * Cukup dari id, tanpa membaca daftar lebih dulu: halamannya bisa dibuka untuk
 * klip mana pun, termasuk yang belum pernah dimuat daftarnya.
 */
internal object TautanKlip {

    /**
     * Halaman klip di situs SBS, untuk tombol "Buka di SBS".
     *
     * `64958` adalah id bagian "예고보기" dan tidak menentukan klip mana yang
     * tampil; yang menentukan adalah id di ujung alamat.
     */
    fun halaman(id: String): String =
        "https://programs.sbs.co.kr/enter/runningman/clip/64958/${Uri.encode(id)}"
}
