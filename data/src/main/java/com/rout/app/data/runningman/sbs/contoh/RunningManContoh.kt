package com.rout.app.data.runningman.sbs.contoh

import com.rout.app.data.runningman.model.Klip
import java.time.LocalDate

// Seluruh isi berkas ini data contoh untuk tabel arsip klip. Sumber aslinya
// belum tersambung, jadi angka dan tanggal di sini dipakai untuk menilai tata
// letaknya saja. Begitu arsip klip selesai diunduh, berkas ini berhenti dipakai
// dan isinya tidak lagi ditulis ke basis data.
//
// Daftar episode tidak ada di sini: sejak videonya diambil dari abyss.to,
// episodenya nyata, bukan contoh.
//
// Nomor dan tanggalnya berkisar pada episode terakhir yang sudah tayang, bukan
// angka lama, supaya daftar contoh tidak bertentangan dengan kartu jadwal yang
// sudah memakai angka sungguhan.

private const val NOMOR_DASAR = 828
private val TANGGAL_DASAR: LocalDate = LocalDate.of(2026, 11, 22)

/** Kumpulan data contoh untuk tabel klip. */
internal object RunningManContoh {

    private val topikKlip = listOf(
        "Sorotan", "Momen lucu", "Wawancara", "Tantangan", "Kameo", "Misi rahasia",
        "Reaksi", "Tarian", "Kunjungan", "Penutup", "Bloper", "Kuis",
    )

    val klip: List<Klip> = (0 until 12).map { posisi ->
        val nomor = NOMOR_DASAR - posisi
        Klip(
            id = "klip-$nomor",
            judul = "${topikKlip[posisi % topikKlip.size]} episode $nomor",
            nomorEpisode = nomor,
            tanggal = TANGGAL_DASAR.minusDays(posisi.toLong() * 2).minusDays(1),
            detik = 62 + (posisi * 17) % 118,
            populer = 900 - posisi * 57,
        )
    }
}
