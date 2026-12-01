package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Satu label yang bisa dipilih di panel label.
 *
 * Daftar ini disimpan supaya label buatan pemakai tidak hilang. [id] mengurutkan
 * label sesuai waktu masuknya, dan [nama] dibuat unik supaya menambahkan label
 * yang sudah ada tidak menggandakannya.
 */
@Entity(tableName = "label_tersedia", indices = [Index(value = ["nama"], unique = true)])
data class LabelTersediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
)
