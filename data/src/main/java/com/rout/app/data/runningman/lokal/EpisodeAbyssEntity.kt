package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rout.app.data.runningman.model.Episode
import java.time.LocalDate

/**
 * Satu episode abyss yang sudah bisa diputar.
 *
 * Tabelnya menyimpan hasil unduhan supaya halaman episode bisa langsung tampil
 * dari HP, dan unduhan ulangnya berjalan di belakang.
 *
 * [idFolder] ikut disimpan karena daftar folder dari abyss dipakai untuk tahu
 * folder mana yang belum ada di sini: penyegaran berikutnya hanya membuka folder
 * itu, bukan seluruh arsip.
 *
 * [adaSubtitle] diingat supaya lencana SUB tidak perlu menunggu pemeriksaan
 * jaringan setiap kali halaman episode dibuka.
 */
@Entity(tableName = "episode_abyss")
data class EpisodeAbyssEntity(
    @PrimaryKey val nomor: Int,
    val idFolder: String,
    val tanggal: LocalDate,
    val ukuranMb: Int,
    val resolusi: List<String>,
    val pemutar: String,
    val adaSubtitle: Boolean = false,
)

internal fun EpisodeAbyssEntity.keModel(): Episode = Episode(
    nomor = nomor,
    tanggal = tanggal,
    ukuranMb = ukuranMb,
    resolusi = resolusi,
    pemutar = pemutar,
    adaSubtitle = adaSubtitle,
)

internal fun Episode.keEntity(idFolder: String): EpisodeAbyssEntity = EpisodeAbyssEntity(
    nomor = nomor,
    idFolder = idFolder,
    tanggal = tanggal,
    ukuranMb = ukuranMb,
    resolusi = resolusi,
    pemutar = pemutar,
    adaSubtitle = adaSubtitle,
)
