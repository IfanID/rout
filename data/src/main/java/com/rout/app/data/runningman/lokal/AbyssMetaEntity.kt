package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Satu baris: keadaan unduhan terakhir daftar episode abyss.
 *
 * [id] dipaku 0 supaya tabelnya tidak bisa berisi lebih dari satu baris, sama
 * seperti tabel jadwal.
 *
 * [folderInduk] diingat supaya penyegaran berikutnya tidak perlu mencari folder
 * "Running Man" dari root lagi, dan [terakhirBangun] dipakai memutuskan kapan
 * seluruh arsip perlu dibuka ulang. Nilai 0 berarti seluruh arsip belum pernah
 * dibangun.
 *
 * [terakhirSubtitle] membatasi pemeriksaan status subtitle episode yang belum
 * berlencana, supaya tidak diulang di setiap penyegaran.
 */
@Entity(tableName = "abyss_meta")
data class AbyssMetaEntity(
    @PrimaryKey val id: Int = 0,
    val folderInduk: String,
    val terakhirBangun: Long,
    val terakhirSubtitle: Long = 0,
)
