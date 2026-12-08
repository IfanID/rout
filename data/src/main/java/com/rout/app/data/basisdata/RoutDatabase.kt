package com.rout.app.data.basisdata

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rout.app.data.runningman.lokal.EpisodeAbyssEntity
import com.rout.app.data.runningman.lokal.JadwalEntity
import com.rout.app.data.runningman.lokal.KlipEntity
import com.rout.app.data.runningman.lokal.LabelEpisodeEntity
import com.rout.app.data.runningman.lokal.LabelREntity
import com.rout.app.data.runningman.lokal.LabelTersediaEntity
import com.rout.app.data.runningman.lokal.RunningManDao

/** Nama berkas basis datanya di dalam folder aplikasi. */
const val NAMA_BASIS_DATA = "rout.db"

/**
 * Basis data aplikasi. Isinya arsip klip, satu baris jadwal tayang terakhir,
 * dan daftar episode abyss.
 *
 * Daftar episode abyss disimpan supaya halaman episode bisa tampil seketika dan
 * hanya disegarkan di belakang; mengandalkan tahanan memori saja berarti setiap
 * proses aplikasi yang baru menunggu unduhan jaringan.
 */
@Database(
    entities = [
        KlipEntity::class,
        JadwalEntity::class,
        EpisodeAbyssEntity::class,
        LabelEpisodeEntity::class,
        LabelREntity::class,
        LabelTersediaEntity::class,
    ],
    version = 10,
)
@TypeConverters(Konversi::class)
abstract class RoutDatabase : RoomDatabase() {

    abstract fun runningManDao(): RunningManDao
}

/**
 * Tabel jadwal ditambahkan setelah versi pertama. Migrasinya hanya membuat
 * tabel baru; isi klip dan episode tidak disentuh, jadi arsip yang sudah ada
 * tidak perlu diunduh ulang.
 */
private val MigrasiKeJadwal = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `jadwal_terakhir` (" +
                "`id` INTEGER NOT NULL, " +
                "`nomor` INTEGER NOT NULL, " +
                "`tanggal` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

/**
 * Tabel episode dibuang setelah daftarnya pindah ke abyss.to. Isinya memang
 * data contoh, jadi tidak ada yang perlu diselamatkan; yang tersisa cuma tabel
 * klip dan jadwal.
 */
private val MigrasiBuangEpisode = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `episode`")
    }
}

/**
 * Daftar episode abyss kembali disimpan, kali ini sebagai hasil unduhan yang
 * sungguhan. Tabelnya baru, jadi tidak ada isi lama yang perlu dipindahkan;
 * pengisian pertamanya dikerjakan repositorinya saat halaman episode dibuka.
 */
private val MigrasiKeEpisodeAbyss = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `episode_abyss` (" +
                "`nomor` INTEGER NOT NULL, " +
                "`idFolder` TEXT NOT NULL, " +
                "`tanggal` INTEGER NOT NULL, " +
                "`ukuranMb` INTEGER NOT NULL, " +
                "`resolusi` TEXT NOT NULL, " +
                "`pemutar` TEXT NOT NULL, " +
                "PRIMARY KEY(`nomor`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `abyss_meta` (" +
                "`id` INTEGER NOT NULL, " +
                "`folderInduk` TEXT NOT NULL, " +
                "`terakhirBangun` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

/**
 * Lencana SUB menempelkan keadaan subtitle ke baris episode yang sudah ada, dan
 * menyimpan kapan pemeriksaan terakhirnya berjalan. Keduanya kolom tambahan, jadi
 * barisnya tidak perlu diunduh ulang.
 */
private val MigrasiKeSubtitle = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `episode_abyss` " +
                "ADD COLUMN `adaSubtitle` INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE `abyss_meta` " +
                "ADD COLUMN `terakhirSubtitle` INTEGER NOT NULL DEFAULT 0",
        )
    }
}

/**
 * Label episode masuk ke tabel sendiri, bukan sebagai kolom di `episode_abyss`.
 * Penyegaran abyss menulis ulang baris episode dengan `INSERT ... REPLACE`, jadi
 * label yang menempel di tabel itu akan terhapus tiap penyegaran. Ketiga tabel
 * baru ini kosong saat migrasi; isinya label, bukan hasil unduhan, jadi tidak ada
 * yang perlu diselamatkan dari versi lama.
 */
private val MigrasiKeLabel = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `label_episode` (" +
                "`nomor` INTEGER NOT NULL, " +
                "`label` TEXT NOT NULL, " +
                "PRIMARY KEY(`nomor`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `label_r` (" +
                "`id` INTEGER NOT NULL, " +
                "`nomor` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `label_tersedia` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`nama` TEXT NOT NULL)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_label_tersedia_nama` " +
                "ON `label_tersedia` (`nama`)",
        )
    }
}

/**
 * Daftar episode tidak lagi diunduh dari abyss langsung oleh aplikasi, melainkan
 * dari berkas terbitan yang isinya sudah lengkap. Kolom folder dan tabel keadaan
 * unduhan kehilangan gunanya, jadi keduanya dibuang. Isi tabel episodenya cuma
 * simpanan hasil unduhan; penyegaran berikutnya mengisinya ulang.
 */
private val MigrasiKeTerbitan = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `episode_abyss`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `episode_abyss` (" +
                "`nomor` INTEGER NOT NULL, " +
                "`tanggal` INTEGER NOT NULL, " +
                "`ukuranMb` INTEGER NOT NULL, " +
                "`resolusi` TEXT NOT NULL, " +
                "`pemutar` TEXT NOT NULL, " +
                "`adaSubtitle` INTEGER NOT NULL, " +
                "PRIMARY KEY(`nomor`))",
        )
        db.execSQL("DROP TABLE IF EXISTS `abyss_meta`")
    }
}

/**
 * Tabel `posisi_tonton` pernah dibuat di versi 8 untuk menyimpan posisi tontonan
 * milik aplikasi. Cara itu dibatalkan: riwayat lanjut-menonton kembali ke
 * pemutar abyss sendiri, jadi tabelnya dibuang.
 *
 * Versi 9 dipakai, bukan kembali ke 7, supaya pemasangan yang sempat memakai
 * basis data versi 8 tidak tertahan sebagai penurunan versi. Tabel lain,
 * termasuk label, tidak disentuh.
 */
private fun buangTabelPosisi(db: SupportSQLiteDatabase) {
    db.execSQL("DROP TABLE IF EXISTS `posisi_tonton`")
}

private val MigrasiBuangPosisiDariTujuh = object : Migration(7, 9) {
    override fun migrate(db: SupportSQLiteDatabase) = buangTabelPosisi(db)
}

private val MigrasiBuangPosisiDariDelapan = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) = buangTabelPosisi(db)
}

/**
 * Bentuk tabel klip disamakan dengan arsip SBS: nomor episode dan tanggalnya
 * boleh kosong, kolom `gambar` ditambahkan, dan kolom `populer` dibuang karena
 * urutan terpopuler dikerjakan SBS, bukan disimpan di sini.
 *
 * Isinya cuma salinan hasil unduhan, jadi tabelnya ditulis ulang, bukan
 * dipindahkan kolom demi kolom; arsipnya disegarkan begitu halaman klip dibuka
 * lagi.
 */
private val MigrasiKeKlipSbs = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `klip`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `klip` (" +
                "`id` TEXT NOT NULL, " +
                "`judul` TEXT NOT NULL, " +
                "`nomorEpisode` INTEGER, " +
                "`tanggal` INTEGER, " +
                "`detik` INTEGER NOT NULL, " +
                "`gambar` TEXT, " +
                "PRIMARY KEY(`id`))",
        )
    }
}

/**
 * Basis data versi 11 pernah dibuat percobaan sampul episode, yang akhirnya
 * dibatalkan. Kolom `sampul` di tabel episode ikut tertinggal di HP yang
 * sempat memasang percobaan itu, sedangkan aplikasi sekarang kembali ke versi
 * 10 dan menolak berkas yang lebih baru.
 *
 * Tabel episode cuma simpanan hasil unduhan abyss, jadi aman ditulis ulang
 * tanpa kolom itu, bukan dipindahkan kolom demi kolom; isinya disegarkan lagi
 * begitu halaman episode dibuka. Tabel lain, termasuk label dan riwayat tonton,
 * tidak disentuh.
 */
private val MigrasiTurunDariSampul = object : Migration(11, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `episode_abyss`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `episode_abyss` (" +
                "`nomor` INTEGER NOT NULL, " +
                "`tanggal` INTEGER NOT NULL, " +
                "`ukuranMb` INTEGER NOT NULL, " +
                "`resolusi` TEXT NOT NULL, " +
                "`pemutar` TEXT NOT NULL, " +
                "`adaSubtitle` INTEGER NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(`nomor`))",
        )
    }
}

/**
 * Membuka basis data yang dipakai bersama seluruh repositori.
 *
 * Kalau tiap repositori membuat contohnya sendiri, berkas yang sama dibuka dua
 * kali dan dua pengatur tulisnya saling menunggu. Satu contoh cukup.
 */
@Volatile
private var contohBersama: RoutDatabase? = null

internal fun basisDataBersama(konteks: Context): RoutDatabase {
    contohBersama?.let { return it }
    return synchronized(RoutDatabase::class.java) {
        contohBersama ?: buatBasisData(konteks.applicationContext).also { contohBersama = it }
    }
}

/**
 * Membuka basis data. Berkasnya baru dibuat saat query pertama dijalankan,
 * tetapi migrasinya sudah dipasang sejak awal supaya basis data yang dibuat
 * versi lama tetap bisa dibaca setelah aplikasi diperbarui.
 *
 * Sengaja tidak dibuka untuk umum: satu berkas cukup punya satu contoh, dan
 * jalan mendapatkannya adalah [basisDataBersama].
 */
private fun buatBasisData(konteks: Context): RoutDatabase =
    Room.databaseBuilder(
        konteks.applicationContext,
        RoutDatabase::class.java,
        NAMA_BASIS_DATA,
    )
        .addMigrations(
            MigrasiKeJadwal,
            MigrasiBuangEpisode,
            MigrasiKeEpisodeAbyss,
            MigrasiKeSubtitle,
            MigrasiKeLabel,
            MigrasiKeTerbitan,
            MigrasiBuangPosisiDariTujuh,
            MigrasiBuangPosisiDariDelapan,
            MigrasiKeKlipSbs,
            MigrasiTurunDariSampul,
        )
        .build()
