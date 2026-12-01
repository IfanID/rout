package com.rout.app.runningman.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Aplikasi ini berbahasa Indonesia saja, jadi tanggal selalu diformat dengan
// lokalitas Indonesia, bukan mengikuti setelan perangkat.
private val LocalIndonesia = Locale.forLanguageTag("id-ID")

private val FormatTanggalPanjang = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", LocalIndonesia)
private val FormatTanggalPendek = DateTimeFormatter.ofPattern("d MMMM yyyy", LocalIndonesia)

/** `2026-11-29` jadi "Minggu, 29 November 2026". */
internal fun tanggalPanjang(tanggal: LocalDate): String = FormatTanggalPanjang.format(tanggal)

/** `2026-11-29` jadi "29 November 2026". */
internal fun tanggalPendek(tanggal: LocalDate): String = FormatTanggalPendek.format(tanggal)

/** Detik jadi `01:19`, bentuk yang lazim di daftar video pendek seperti klip. */
internal fun durasi(detik: Int): String {
    val menit = detik / 60
    val sisa = detik % 60
    return "%02d:%02d".format(menit, sisa)
}

/**
 * Detik jadi `01:43:08`. Episode Running Man berdurasi lebih dari satu jam, dan
 * bentuk menit saja akan menulisnya sebagai `103:08`, angka yang tidak berarti.
 */
internal fun durasiPanjang(detik: Int): String {
    val jam = detik / 3600
    val menit = (detik % 3600) / 60
    val sisa = detik % 60
    return "%02d:%02d:%02d".format(jam, menit, sisa)
}

/** Nomor episode jadi tiga digit, supaya lebarnya tidak berubah saat angkanya berganti. */
internal fun nomorTiga(nomor: Int): String = nomor.toString().padStart(3, '0')
