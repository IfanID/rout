package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rout.app.data.runningman.model.Klip
import java.time.LocalDate

/**
 * Bentuk tabel klip.
 *
 * Sengaja terpisah dari [Klip] yang dipakai layar. Kolom basis data mengikuti
 * apa yang dikirim sumbernya, sedangkan model layar mengikuti apa yang
 * ditampilkan; keduanya bisa berubah sendiri-sendiri.
 */
@Entity(tableName = "klip")
data class KlipEntity(
    @PrimaryKey val id: String,
    val judul: String,
    val nomorEpisode: Int,
    val tanggal: LocalDate,
    val detik: Int,
    val populer: Int,
)

fun KlipEntity.keModel(): Klip = Klip(
    id = id,
    judul = judul,
    nomorEpisode = nomorEpisode,
    tanggal = tanggal,
    detik = detik,
    populer = populer,
)

fun Klip.keEntity(): KlipEntity = KlipEntity(
    id = id,
    judul = judul,
    nomorEpisode = nomorEpisode,
    tanggal = tanggal,
    detik = detik,
    populer = populer,
)
