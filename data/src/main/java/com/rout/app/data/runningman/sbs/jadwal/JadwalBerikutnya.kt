package com.rout.app.data.runningman.sbs.jadwal

import com.rout.app.data.runningman.model.Jadwal
import java.time.LocalDate
import java.time.ZoneId

/** Jam tayang tetap dari minggu ke minggu. */
private const val JAM_KST = 18
private const val MENIT = 10

/** WIB dua jam di belakang KST. */
private const val SELISIH_WIB = 2

/** Berapa kali penggeseran seminggu boleh diulang sebelum menyerah. */
private const val PUTARAN_MAKS = 520

/** Zona acara. Tanggal tayang SBS memakai tanggal Korea, bukan tanggal lokal. */
private val ZonaAcara: ZoneId = ZoneId.of("Asia/Seoul")

/**
 * Episode terakhir yang diketahui tayang.
 *
 * Dipakai saat SBS tidak menjawab, dan sekaligus jadi lantai: jawaban SBS yang
 * lebih tua dari ini diabaikan, supaya daftar yang terpotong atau jawaban lama
 * yang masih tersimpan di perantara tidak menarik jadwal mundur. Kalau nomor
 * dari SBS sudah lebih besar, angka dari SBS yang menang dan nilai di sini
 * tidak perlu disentuh.
 *
 * Tanggalnya bukan tebakan: 22 November 2026 adalah tanggal tayang episode 828.
 */
private val TerakhirDiketahui = TerakhirTayang(828, LocalDate.of(2026, 11, 22))

/** Tanggal hari ini menurut zona acara, bukan zona perangkat. */
internal fun hariIniDiZonaAcara(): LocalDate = LocalDate.now(ZonaAcara)

/**
 * Episode berikutnya beserta tanggal dan jam tayangnya.
 *
 * Nomornya satu di atas episode terakhir. Tanggalnya tanggal terakhir ditambah
 * tujuh hari, lalu digeser seminggu lagi selama masih lebih tua dari hari ini:
 * Running Man tayang mingguan, jadi kalau tanggal itu sudah lewat tanpa episode
 * baru muncul di menu tonton ulang, berarti minggu itu memang tidak ada
 * tayangan.
 *
 * Tanggal yang jatuh tepat di hari ini dibiarkan, bukan digeser. Episode yang
 * belum muncul di menu tonton ulang pada hari tayangnya tetap berarti "tayang
 * hari ini", bukan "minggu depan".
 *
 * [hariIni] masuk sebagai argumen, bukan dibaca di dalam fungsi, supaya
 * aturannya bisa diuji dengan tanggal apa pun.
 */
internal fun berikutnyaDari(terakhir: TerakhirTayang?, hariIni: LocalDate): Jadwal {
    val dasar = if (terakhir == null || terakhir.nomor < TerakhirDiketahui.nomor) {
        TerakhirDiketahui
    } else {
        terakhir
    }

    var tanggal = dasar.tanggal.plusWeeks(1)
    var putaran = 0
    while (tanggal.isBefore(hariIni) && putaran < PUTARAN_MAKS) {
        tanggal = tanggal.plusWeeks(1)
        putaran++
    }

    return Jadwal(
        nomor = dasar.nomor + 1,
        tanggal = tanggal,
        jamKst = JAM_KST,
        menit = MENIT,
        selisihWib = SELISIH_WIB,
    )
}
