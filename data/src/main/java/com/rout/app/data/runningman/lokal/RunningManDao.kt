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

    /**
     * Membuang episode yang foldernya tidak ada lagi di abyss. Dipanggil
     * sesudah daftar folder yang lengkap didapat, bukan sebelumnya: daftar yang
     * belum lengkap akan menghapus baris yang sebenarnya masih sah.
     */
    @Query("DELETE FROM episode_abyss WHERE idFolder NOT IN (:idFolder)")
    suspend fun hapusEpisodeAbyssTanpa(idFolder: List<String>)

    /**
     * Id folder yang sudah punya baris. Dipakai penyegaran tambahan untuk tahu
     * folder mana yang belum pernah dibuka.
     */
    @Query("SELECT idFolder FROM episode_abyss")
    suspend fun idFolderAbyss(): List<String>

    @Query("SELECT * FROM abyss_meta WHERE id = 0")
    suspend fun metaAbyss(): AbyssMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpanMetaAbyss(meta: AbyssMetaEntity)

    /** Episode yang lencana SUB-nya belum menyala, untuk diperiksa ulang. */
    @Query("SELECT * FROM episode_abyss WHERE adaSubtitle = 0")
    suspend fun episodeAbyssTanpaSubtitle(): List<EpisodeAbyssEntity>

    @Query("UPDATE episode_abyss SET adaSubtitle = :adaSubtitle WHERE nomor = :nomor")
    suspend fun tandaSubtitle(nomor: Int, adaSubtitle: Boolean)

    @Query("UPDATE abyss_meta SET terakhirSubtitle = :waktu WHERE id = 0")
    suspend fun perbaruiTerakhirSubtitle(waktu: Long)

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
