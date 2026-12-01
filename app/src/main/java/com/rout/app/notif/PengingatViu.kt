package com.rout.app.notif

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rout.app.data.runningman.RunningManRepositori
import kotlin.coroutines.cancellation.CancellationException

/** Jendela pantau: 36 jam sejak jam tayang SBS. */
private const val JENDELA_MS = 36L * 60 * 60 * 1000

/** Jarak antar pemeriksaan di dalam jendela. */
private const val JARAK_PERIKSA_MS = 6L * 60 * 60 * 1000

/** Satu minggu, untuk memajukan jendela ke tayang berikutnya. */
private const val SATU_MINGGU_MS = 7L * 24 * 60 * 60 * 1000

/** Titik periksa terakhir di dalam jendela: jam ke-36. */
private const val TITIK_MAKS = 6

// Simpanan jam tayang jendela. Alarm tidak bertahan melewati HP yang dimatikan,
// jadi jendelanya disimpan supaya bisa dipasang ulang saat HP menyala lagi.
private const val SIMPANAN = "pengingat_viu"
private const val KUNCI_TAYANG = "tayang"

/**
 * Penjadwal pemeriksaan episode baru Running Man di Viu.
 *
 * Viu mengunggah episode baru beberapa jam sampai sehari setelah tayang di
 * Korea, jadi pemeriksaannya tidak perlu jalan sepanjang minggu. Jendelanya
 * dibuka mulai jam tayang SBS selama [JENDELA_MS], dan di dalamnya daftar Viu
 * diperiksa tiap [JARAK_PERIKSA_MS]. Begitu episodenya ketemu, jendela minggu
 * ini ditutup dan jendela berikutnya menunggu tayang selanjutnya.
 *
 * Titik periksa selalu jatuh pada kelipatan jarak dari jam tayang, bukan dari
 * pemeriksaan terakhir. Dengan begitu membuka aplikasi berkali-kali di tengah
 * jendela tidak mempercepat pemeriksaannya.
 *
 * Alarmnya sengaja alarm tidak-tepat: ketepatan jamnya tidak penting di sini,
 * dan dengan begitu izin alarm tepat waktu tidak dibutuhkan.
 */
internal object PengingatViu {

    /** Aksi siaran yang dikirim alarm. */
    const val AKSI = "com.rout.app.action.PERIKSA_VIU"

    /**
     * Memasang jendela pantau dari jadwal tayang terbaru. Jadwalnya disegarkan
     * dari SBS lebih dulu; beranda yang membaca jadwal tersimpan tidak ikut
     * menunggu karena penyegarannya berjalan di belakang.
     */
    suspend fun pastikan(konteks: Context, repositori: RunningManRepositori) {
        val waktuTayang = try {
            waktuTayangJadwal(repositori.segarkanJadwal())
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            // Jadwal tidak terbaca: jadwal yang sudah tersimpan tetap dipakai.
            null
        }

        if (waktuTayang != null) tetapkan(konteks, waktuTayang) else pasangUlang(konteks)
    }

    /**
     * Memasang ulang jadwal pantau dari simpanan. Dipakai setelah HP menyala,
     * karena alarmnya tidak berbunyi sama sekali selama HP mati.
     */
    fun pasangUlang(konteks: Context) {
        val tayang = bacaTayang(konteks) ?: return
        jadwalkanBerikut(konteks, tayang)
    }

    /**
     * Menyimpan jadwal pantau setelah pemeriksaan berbunyi. [ketemu] true
     * berarti episodenya sudah muncul, jadi jendela minggu ini ditutup dan
     * jendela berikutnya menunggu tayang selanjutnya.
     */
    fun selesaiPeriksa(konteks: Context, ketemu: Boolean) {
        val tayang = bacaTayang(konteks) ?: return
        jadwalkanBerikut(konteks, if (ketemu) tayang + SATU_MINGGU_MS else tayang)
    }

    /**
     * Menetapkan jam tayang jendela pantau. Jendela minggu ini yang masih
     * terbuka dipertahankan walau jadwal SBS sudah maju ke tayang berikutnya;
     * tanpa itu, episode yang belum ketemu bisa terlewat begitu SBS menaikkan
     * jadwalnya.
     */
    private fun tetapkan(konteks: Context, waktuTayangBaru: Long) {
        val sekarang = System.currentTimeMillis()
        val tersimpan = bacaTayang(konteks)
        val tayang = if (tersimpan != null && sekarang < tersimpan + JENDELA_MS) {
            tersimpan
        } else {
            waktuTayangBaru
        }

        jadwalkanBerikut(konteks, tayang)
    }

    /**
     * Memasang alarm untuk titik periksa berikutnya, memajukan jendela per
     * minggu selama seluruh titik di jendelanya sudah lewat.
     */
    private fun jadwalkanBerikut(konteks: Context, tayang: Long) {
        val sekarang = System.currentTimeMillis()
        var jendela = tayang
        var periksa = titikBerikut(jendela, sekarang)
        while (periksa == 0L) {
            jendela += SATU_MINGGU_MS
            periksa = titikBerikut(jendela, sekarang)
        }

        simpan(konteks, jendela)
        pasang(konteks, periksa)
    }

    /**
     * Titik periksa pertama pada kelipatan [JARAK_PERIKSA_MS] dari [tayang] yang
     * belum lewat, atau 0 kalau seluruh titik di jendelanya sudah lewat.
     */
    private fun titikBerikut(tayang: Long, sekarang: Long): Long {
        for (ke in 0..TITIK_MAKS) {
            val titik = tayang + ke * JARAK_PERIKSA_MS
            if (titik > sekarang) return titik
        }
        return 0L
    }

    private fun pasang(konteks: Context, waktu: Long) {
        pengelola(konteks).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, niat(konteks))
    }

    private fun niat(konteks: Context): PendingIntent =
        PendingIntent.getBroadcast(
            konteks,
            0,
            Intent(konteks, ViuPenerima::class.java).setAction(AKSI),
            // Satu niat tetap: alarm yang baru menimpa yang lama, bukan
            // meninggalkan pemeriksaan lama yang masih hidup.
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun simpan(konteks: Context, tayang: Long) {
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
            .edit()
            .putLong(KUNCI_TAYANG, tayang)
            .apply()
    }

    private fun bacaTayang(konteks: Context): Long? =
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
            .getLong(KUNCI_TAYANG, 0L)
            .takeIf { it > 0L }

    private fun pengelola(konteks: Context): AlarmManager =
        konteks.getSystemService(AlarmManager::class.java)
}
