package com.rout.app.data.basisdata

import androidx.room.TypeConverter
import java.time.LocalDate

/** Pemisah daftar mutu di dalam satu kolom teks. */
private const val PEMISAH_MUTU = "|"

/**
 * Bentuk kolom yang tidak dikenal SQLite.
 *
 * Tanggal disimpan sebagai jumlah hari sejak 1970. Angka dipilih, bukan teks,
 * supaya pengurutan dan pembandingan tanggal bisa langsung dikerjakan di dalam
 * query.
 *
 * Daftar mutu gambar disimpan sebagai satu kolom teks yang isinya dipisah
 * [PEMISAH_MUTU]. Tabelnya tidak perlu dinormalkan: daftar itu selalu dibaca
 * dan ditulis utuh bersama barisnya, tidak pernah ditanyakan satu per satu.
 */
class Konversi {

    @TypeConverter
    fun hariKeTanggal(hari: Long?): LocalDate? = hari?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun tanggalKeHari(tanggal: LocalDate?): Long? = tanggal?.toEpochDay()

    @TypeConverter
    fun daftarKeTeks(daftar: List<String>?): String? = daftar?.joinToString(PEMISAH_MUTU)

    @TypeConverter
    fun teksKeDaftar(teks: String?): List<String>? = when (teks) {
        null -> null
        "" -> emptyList()
        else -> teks.split(PEMISAH_MUTU)
    }
}
