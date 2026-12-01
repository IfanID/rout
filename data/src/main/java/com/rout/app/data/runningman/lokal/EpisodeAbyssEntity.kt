package com.rout.app.data.runningman.lokal

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rout.app.data.runningman.model.Episode
import java.time.LocalDate

/**
 * Satu episode abyss yang sudah bisa diputar.
 *
 * Tabelnya menyimpan hasil unduhan berkas terbitan supaya halaman episode bisa
 * langsung tampil dari HP, dan unduhan ulangnya berjalan di belakang.
 *
 * [adaSubtitle] diingat supaya lencana SUB bisa tampil dari HP, tanpa menunggu
 * jaringan setiap kali halaman episode dibuka.
 */
@Entity(tableName = "episode_abyss")
data class EpisodeAbyssEntity(
    @PrimaryKey val nomor: Int,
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

internal fun Episode.keEntity(): EpisodeAbyssEntity = EpisodeAbyssEntity(
    nomor = nomor,
    tanggal = tanggal,
    ukuranMb = ukuranMb,
    resolusi = resolusi,
    pemutar = pemutar,
    adaSubtitle = adaSubtitle,
)
