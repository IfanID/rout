package com.rout.app.notif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rout.app.data.runningman.model.Jadwal
import java.time.ZoneId

/** Zona acara. Jam dan tanggal tayang SBS memakai waktu Korea. */
private val ZonaAcara: ZoneId = ZoneId.of("Asia/Seoul")

/**
 * Satu minggu dalam milidetik. Seoul tidak memakai daylight saving, jadi
 * menambah tujuh hari ke waktu mutlak selalu jatuh di jam tayang yang sama.
 */
private const val SATU_MINGGU_MS = 7L * 24 * 60 * 60 * 1000

// Simpanan waktu pengingat. Alarm tidak bertahan melewati HP yang dimatikan,
// jadi waktunya disimpan supaya bisa dipasang ulang saat HP menyala lagi.
private const val SIMPANAN = "pengingat_tayang"
private const val KUNCI_WAKTU = "waktu"
private const val KUNCI_NOMOR = "nomor"

/**
 * Pengingat tayang Running Man.
 *
 * Satu alarm dipasang untuk jam tayang episode berikutnya. Saat alarmnya
 * berbunyi, penerimanya menampilkan kartu notifikasi lalu memasang alarm minggu
 * depan, sehingga tanggal berikutnya tidak perlu dihitung dari jaringan lagi.
 *
 * Alasan satu alarm yang dimajukan sendiri, bukan alarm berulang milik sistem:
 * alarm berulang menembak jaraknya tetap, sedangkan jam tayangnya bisa bergeser
 * saat jadwal SBS berubah. Dengan cara ini, membuka aplikasi selalu menimpa
 * waktunya dengan jadwal terbaru.
 */
internal object PengingatTayang {

    /** Aksi siaran yang dikirim alarm. */
    const val AKSI = "com.rout.app.action.PENGINGAT_TAYANG"

    /** Nomor episode yang dibawa alarmnya, dipakai jadi judul kartu notifikasi. */
    const val EKSTRA_NOMOR = "nomor"

    /** Waktu tayang alarmnya sendiri, dipakai menghitung tanggal berikutnya. */
    const val EKSTRA_WAKTU = "waktu"

    /**
     * Apakah alarm tepat waktu diizinkan. Di Android 13 ke atas izin ini tidak
     * diberikan otomatis, dan pemakainya harus menyalakannya di pengaturan
     * "Alarm & pengingat" milik Android.
     */
    fun bolehTepat(konteks: Context): Boolean =
        pengelola(konteks).canScheduleExactAlarms()

    /**
     * Pengingat yang sedang terpasang: waktu berapa alarmnya berbunyi dan
     * episode nomor berapa. Null kalau belum ada yang pernah dipasang.
     */
    fun terpasang(konteks: Context): PengingatTerpasang? = baca(konteks)

    /**
     * Memasang pengingat dari jadwal terbaru. Waktu yang lama ditimpa, karena
     * yang dipakai selalu satu tanggal tayang yang paling baru dibaca.
     */
    fun jadwalkan(konteks: Context, jadwal: Jadwal) {
        val waktu = waktuTayangJadwal(jadwal)
        simpan(konteks, waktu, jadwal.nomor)
        pasang(konteks, waktu, jadwal.nomor)
    }

    /**
     * Memasang ulang pengingat dari waktu yang tersimpan. Dipakai setelah HP
     * menyala dan setelah izin alarm tepat waktu baru diberikan.
     *
     * Waktu yang tersimpan bisa sudah lewat kalau HP-nya lama mati, karena
     * alarmnya tidak berbunyi sama sekali. Kalau begitu tanggalnya dimajukan per
     * minggu sampai melewati sekarang, dan nomor episodenya ikut naik.
     */
    fun pasangUlang(konteks: Context) {
        val simpanan = baca(konteks) ?: return
        val sekarang = System.currentTimeMillis()

        var waktu = simpanan.waktu
        var nomor = simpanan.nomor
        while (waktu <= sekarang) {
            waktu += SATU_MINGGU_MS
            nomor++
        }

        if (waktu != simpanan.waktu) simpan(konteks, waktu, nomor)
        pasang(konteks, waktu, nomor)
    }

    /**
     * Memajukan pengingat satu minggu setelah alarmnya berbunyi, memakai waktu
     * yang dibawa alarmnya sendiri. Tidak ada jaringan yang dibaca di sini:
     * tayangannya mingguan, jadi tanggal berikutnya sudah pasti.
     */
    fun majukan(konteks: Context, waktu: Long, nomor: Int) {
        val berikutnya = waktu + SATU_MINGGU_MS
        simpan(konteks, berikutnya, nomor + 1)
        pasang(konteks, berikutnya, nomor + 1)
    }

    /**
     * Melepas pengingat: alarmnya dibatalkan dan waktunya dihapus dari simpanan,
     * supaya tidak dipasang ulang lagi saat HP menyala.
     */
    fun batalkan(konteks: Context) {
        val niat = PendingIntent.getBroadcast(
            konteks,
            0,
            niatDasar(konteks),
            // Tanpa membuat niat baru kalau alarmnya memang sudah tidak ada.
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
        )
        niat?.let {
            pengelola(konteks).cancel(it)
            it.cancel()
        }

        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun pasang(konteks: Context, waktu: Long, nomor: Int) {
        val niat = niat(konteks, waktu, nomor)

        if (bolehTepat(konteks)) {
            pengelola(konteks).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, niat)
        } else {
            // Tanpa izin alarm tepat waktu, alarm ini bisa telat sampai sekitar
            // satu jam di perangkat yang sedang tidur. Telat lebih baik daripada
            // tidak berbunyi sama sekali, dan pemakainya sudah diarahkan ke
            // pengaturan izinnya lewat layar Pengaturan.
            pengelola(konteks).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, niat)
        }
    }

    private fun niat(konteks: Context, waktu: Long, nomor: Int): PendingIntent =
        PendingIntent.getBroadcast(
            konteks,
            0,
            niatDasar(konteks)
                .putExtra(EKSTRA_WAKTU, waktu)
                .putExtra(EKSTRA_NOMOR, nomor),
            // Satu niat tetap untuk semua episode: menimpa yang lama, bukan
            // meninggalkan alarm lama yang masih hidup.
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun niatDasar(konteks: Context): Intent =
        Intent(konteks, PengingatPenerima::class.java).setAction(AKSI)

    private fun simpan(konteks: Context, waktu: Long, nomor: Int) {
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
            .edit()
            .putLong(KUNCI_WAKTU, waktu)
            .putInt(KUNCI_NOMOR, nomor)
            .apply()
    }

    private fun baca(konteks: Context): PengingatTerpasang? {
        val pilihan = konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
        val waktu = pilihan.getLong(KUNCI_WAKTU, 0L)
        val nomor = pilihan.getInt(KUNCI_NOMOR, 0)

        // Keduanya wajib: waktu tanpa nomor tidak bisa diberi judul, dan nomor
        // tanpa waktu tidak bisa dijadikan alarm.
        if (waktu <= 0L || nomor <= 0) return null
        return PengingatTerpasang(waktu = waktu, nomor = nomor)
    }

    private fun pengelola(konteks: Context): AlarmManager =
        konteks.getSystemService(AlarmManager::class.java)
}

/** Waktu dan nomor episode pengingat yang sedang dipasang. */
internal data class PengingatTerpasang(val waktu: Long, val nomor: Int)

/**
 * Jam tayang jadwal, diubah jadi waktu mutlak supaya tidak ikut zona HP.
 *
 * Dipakai pengingat tayang dan jendela pantau Viu: keduanya berpatokan pada jam
 * tayang SBS yang sama, dan mengubahnya di dua tempat hanya mengundang
 * perbedaan.
 */
internal fun waktuTayangJadwal(jadwal: Jadwal): Long =
    jadwal.tanggal
        .atTime(jadwal.jamKst, jadwal.menit)
        .atZone(ZonaAcara)
        .toInstant()
        .toEpochMilli()

/**
 * Apakah jam tayang jadwal masih di depan.
 *
 * Jadwal yang jatuh di hari ini dibiarkan bertanggal hari ini walau jam
 * tayangnya sudah lewat, jadi waktunya bisa sudah lampau. Alarm dengan waktu
 * lampau langsung berbunyi, dan pemasangan otomatis saat aplikasi dibuka akan
 * mengulanginya tiap kali dibuka sampai harinya berganti. Karena itu jalur
 * otomatis cuma memasang yang waktunya masih di depan.
 */
internal fun masihDiDepan(jadwal: Jadwal): Boolean =
    waktuTayangJadwal(jadwal) > System.currentTimeMillis()
