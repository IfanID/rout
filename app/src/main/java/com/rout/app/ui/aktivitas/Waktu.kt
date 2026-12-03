package com.rout.app.ui.aktivitas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.rout.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Zona HP, dipakai bersama oleh pengelompokan dan tampilan waktu. */
private val Zona: ZoneId = ZoneId.systemDefault()

private val FormatJam = DateTimeFormatter.ofPattern("HH:mm")
private val FormatTanggal = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Tanggal lokal satu peristiwa, dasar pengelompokan halaman riwayat. */
internal fun tanggalLokal(pada: Long): LocalDate =
    Instant.ofEpochMilli(pada).atZone(Zona).toLocalDate()

/** Jam:menit, dipakai baris di dalam kelompok tanggal. */
internal fun jamMenit(pada: Long): String =
    FormatJam.format(Instant.ofEpochMilli(pada).atZone(Zona))

/**
 * Waktu relatif untuk panel: baru saja, sekian menit lalu, sekian jam lalu,
 * kemarin, atau tanggal lengkap untuk yang lebih lama. Lebih dari sehari
 * diputuskan per tanggal, bukan per 24 jam, supaya "kemarin" tetap berarti
 * hari kalender sebelumnya.
 */
@Composable
internal fun waktuRelatif(pada: Long): String {
    val selisih = remember(pada) { System.currentTimeMillis() - pada }

    return when {
        selisih < 60_000L -> stringResource(R.string.waktu_baru)
        selisih < 60L * 60_000L -> stringResource(R.string.waktu_menit, (selisih / 60_000L).toInt())
        selisih < 24L * 60 * 60_000L -> stringResource(R.string.waktu_jam, (selisih / 3_600_000L).toInt())
        tanggalLokal(pada) == LocalDate.now().minusDays(1) -> stringResource(R.string.waktu_kemarin)
        else -> FormatTanggal.format(Instant.ofEpochMilli(pada).atZone(Zona))
    }
}

/** Label kelompok tanggal: Hari ini, Kemarin, atau tanggal lengkap. */
@Composable
internal fun labelTanggal(tanggal: LocalDate): String = when (tanggal) {
    LocalDate.now() -> stringResource(R.string.aktivitas_hari_ini)
    LocalDate.now().minusDays(1) -> stringResource(R.string.waktu_kemarin)
    else -> FormatTanggal.format(tanggal)
}
