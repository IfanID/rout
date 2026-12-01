package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rout.app.data.runningman.sbs.jadwal.TerakhirTayang
import java.time.LocalDate

/**
 * Satu baris: episode terakhir yang sudah tayang menurut SBS.
 *
 * [id] dipaku 0 supaya tabelnya tidak bisa berisi lebih dari satu baris.
 * Menimpa baris yang sama lebih jelas maksudnya daripada menambah baris baru
 * lalu harus menyaring yang terbaru saat membaca.
 *
 * Yang disimpan episode terakhir, bukan jadwal berikutnya yang sudah dihitung.
 * Hasil hitungannya bergantung pada tanggal hari ini, jadi menyimpannya hanya
 * akan basi; yang tahan lama justru bahan mentahnya.
 */
@Entity(tableName = "jadwal_terakhir")
data class JadwalEntity(
    @PrimaryKey val id: Int = 0,
    val nomor: Int,
    val tanggal: LocalDate,
)

internal fun JadwalEntity.keTerakhir(): TerakhirTayang = TerakhirTayang(nomor, tanggal)

internal fun TerakhirTayang.keEntity(): JadwalEntity = JadwalEntity(nomor = nomor, tanggal = tanggal)
