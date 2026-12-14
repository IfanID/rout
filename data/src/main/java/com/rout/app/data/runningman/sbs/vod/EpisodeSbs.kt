package com.rout.app.data.runningman.sbs.vod

import java.io.Serializable
import java.time.LocalDate

/**
 * Satu episode Running Man dari arsip VOD SBS.
 *
 * [mdaId] yang bisa diputar, bukan [nomor]. Keduanya berbeda: [nomor] dipakai
 * untuk dibaca manusia, sedangkan [mdaId] dipakai pemutar SBS. Nomor yang sama
 * bisa punya beberapa entri di arsip, dan [mdaId] yang memisahkannya.
 *
 * [spesial] menandai episode khusus, dan itu bukan hiasan: SBS memakai ulang
 * nomor kecil untuk episode khusus, jadi nomor 1 dipakai dua kali (episode 2010
 * dan episode khusus 2022). Barisnya ditulis "Spesial" tanpa nomor, supaya satu
 * nomor tidak menunjuk dua episode yang berbeda.
 *
 * [judul] datang apa adanya dari SBS (judul Korea), dan [gambar] adalah alamat
 * sampul absolut, atau kosong kalau SBS tidak menyebutkannya. [tanggal] null
 * berarti SBS tidak menyebutkan tanggal tayangnya, bukan tanggal hari ini.
 *
 * [gratis] datang dari penanda `free` di daftar SBS, dan itu cuma petunjuk:
 * SBS pernah menandai episode yang ternyata hanya pratinjau sebagai gratis.
 * Penanda yang benar-benar menentukan ada di jawaban detail saat episodenya
 * dibuka. Repositori menambal baris di sekitar batasnya lewat jawaban detail
 * sebelum daftarnya diserahkan ke layar, jadi yang meleset cuma baris di luar
 * pemeriksaan itu. Bawaannya `true` supaya baris tanpa penanda tidak dicap
 * berbayar tanpa dasar.
 *
 * Kelasnya `Serializable` karena daftarnya dibawa halaman daftar ke halaman
 * menonton lewat keadaan rute, dan keadaan rute disimpan sebagai Bundle.
 */
data class EpisodeSbs(
    val mdaId: String,
    val nomor: Int,
    val judul: String,
    val tanggal: LocalDate?,
    val gambar: String,
    val spesial: Boolean = false,
    val gratis: Boolean = true,
) : Serializable {

    /** Tahun tayang, atau null kalau tanggalnya tidak terbaca. */
    val tahun: Int?
        get() = tanggal?.year
}
