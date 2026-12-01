package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Satu baris: episode yang ditandai sebagai tontonan Running Man pertama.
 *
 * [id] dipaku 0 seperti tabel keadaan lain, jadi tabelnya tidak bisa berisi
 * lebih dari satu baris. Itu yang mengunci tanda R hanya bisa dipasang di satu
 * episode, bukan sekadar diatur kodenya.
 */
@Entity(tableName = "label_r")
data class LabelREntity(
    @PrimaryKey val id: Int = 0,
    val nomor: Int,
)
