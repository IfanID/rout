package com.rout.app.data.runningman.lokal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

/**
 * Seluruh query Running Man ditulis di satu tempat, jadi kolomnya hanya
 * dirujuk di berkas ini kalau tabelnya berubah.
 */
@Dao
interface RunningManDao {

    @Query("SELECT COUNT(*) FROM klip")
    suspend fun jumlahKlip(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun sisipkanKlip(daftar: List<KlipEntity>)

    @Query("SELECT * FROM klip ORDER BY tanggal DESC, id ASC")
    suspend fun klip(): List<KlipEntity>

    @Query("SELECT * FROM jadwal_terakhir WHERE id = 0")
    suspend fun jadwalTerakhir(): JadwalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanJadwalTerakhir(jadwal: JadwalEntity)

    /** Seluruh episode abyss yang sudah bisa diputar, nomor terbesar di atas. */
    @Query("SELECT * FROM episode_abyss ORDER BY nomor DESC")
    suspend fun episodeAbyss(): List<EpisodeAbyssEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanEpisodeAbyss(daftar: List<EpisodeAbyssEntity>)

    /** Membuang seluruh simpanan, dipakai saat berkas terbitan tidak berisi episode. */
    @Query("DELETE FROM episode_abyss")
    suspend fun hapusEpisodeAbyss()

    /**
     * Membuang episode yang tidak ada lagi di berkas terbitan. Dipanggil
     * sesudah baris baru disimpan, jadi yang tersisa hanya episode yang masih
     * ada di sana.
     */
    @Query("DELETE FROM episode_abyss WHERE nomor NOT IN (:nomor)")
    suspend fun hapusEpisodeAbyssTanpa(nomor: List<Int>)

    /** Semua label biasa yang menempel, satu baris per episode. */
    @Query("SELECT * FROM label_episode")
    suspend fun labelEpisode(): List<LabelEpisodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanLabelEpisode(label: LabelEpisodeEntity)

    @Query("DELETE FROM label_episode WHERE nomor = :nomor")
    suspend fun hapusLabelEpisode(nomor: Int)

    /** Nomor episode yang memakai tanda R, atau null kalau belum dipakai. */
    @Query("SELECT nomor FROM label_r WHERE id = 0")
    suspend fun labelR(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanLabelR(label: LabelREntity)

    @Query("DELETE FROM label_r WHERE id = 0")
    suspend fun hapusLabelR()

    @Query("SELECT nama FROM label_tersedia ORDER BY id")
    suspend fun labelTersedia(): List<String>

    /**
     * Menambahkan label yang bisa dipilih. Nama yang sudah ada diabaikan, jadi
     * pemanggilnya boleh mengirim ulang daftar bawaan tanpa takut menggandakan.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun tambahLabelTersedia(label: LabelTersediaEntity)
}
