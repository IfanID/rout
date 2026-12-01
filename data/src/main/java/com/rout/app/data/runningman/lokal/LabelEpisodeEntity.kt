package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Label biasa yang menempel di satu episode.
 *
 * [nomor] dipakai sebagai kunci utama, jadi satu episode hanya bisa memuat satu
 * label biasa. Tanda R tidak disimpan di sini: tanda itu hanya boleh ada di satu
 * episode, jadi tempatnya di [LabelREntity].
 */
@Entity(tableName = "label_episode")
data class LabelEpisodeEntity(
    @PrimaryKey val nomor: Int,
    val label: String,
)
