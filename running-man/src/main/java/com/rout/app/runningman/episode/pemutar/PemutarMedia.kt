package com.rout.app.runningman.episode.pemutar

import android.view.ViewGroup
import com.rout.app.data.runningman.GayaSubtitle

/**
 * Permukaan yang dipakai lapisan Compose untuk mengendalikan satu pemutaran.
 *
 * UI tidak pernah menyentuh mesin pemutarnya langsung: ia membaca [keadaan] dan
 * mengirim perintah lewat fungsi di sini. Dengan begitu satu susunan kendali
 * bisa melayani sumber mana pun, dan mesinnya bisa diganti tanpa menyentuh UI.
 */
interface PemutarMedia {

    val keadaan: KeadaanPemutar

    fun pasangHost(baru: ViewGroup)
    fun lepasHost()

    fun mulai()
    fun tutup()
    fun putarJeda()
    fun jeda()
    fun lanjutSetelahKembali()
    fun cobaLagi()
    fun cariKe(posisi: Long)

    fun aturKecepatan(kecepatan: Float)
    fun aturSkala(skala: SkalaPemutar)
    fun gantiMutu(indeks: Int)

    fun pilihAudio(id: Int)
    fun pilihSubtitle(id: Int)
    fun gantiSubtitle(subtitle: List<SubtitleMedia>)
    fun aturGayaSubtitle(gaya: GayaSubtitle)
    fun aturSetelan(baru: SetelanPemutar)

    fun toggleKendali()
    fun toggleKunci()

    fun volumeSistemPersen(): Int
    fun aturVolumeSistemPersen(persen: Int)

    fun simpanPosisi()
}
