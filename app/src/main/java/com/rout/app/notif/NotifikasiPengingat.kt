package com.rout.app.notif

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rout.app.MainActivity
import com.rout.app.R

/**
 * Kartu notifikasi pengingat tayang.
 *
 * Kanalnya dibuat sistem sekali dan setelah itu namanya serta tingkat
 * gangguannya tidak bisa diubah lagi. Karena itu kanalnya dinamai khusus
 * pengingat tayang, bukan nama umum, supaya pemberitahuan lain bisa punya
 * kanalnya sendiri nanti tanpa ikut memakai kanal ini.
 */
internal object NotifikasiPengingat {

    private const val KANAL = "pengingat_tayang"

    // Nomor kartu tetap: pengingat baru menimpa kartu yang sama di panel
    // notifikasi, bukan menumpuk jadi beberapa kartu.
    private const val NOMOR_KARTU = 1

    /**
     * Apakah notifikasi Rout boleh tampil di perangkat ini. Di Android 13 ke
     * atas jawabannya sudah ikut mempertimbangkan izin `POST_NOTIFICATIONS`.
     */
    fun bolehTampil(konteks: Context): Boolean =
        pengelola(konteks).areNotificationsEnabled()

    /** Menampilkan kartu pengingat untuk satu episode yang sedang tayang. */
    fun tampilkan(konteks: Context, nomorEpisode: Int) {
        val manajer = pengelola(konteks)
        manajer.createNotificationChannel(kanal(konteks))

        // Menekan kartunya membuka aplikasi lewat niat yang sama dengan ikon
        // peluncur, jadi tidak ada halaman tambahan yang perlu dibuat cuma
        // untuk ini.
        val buka = PendingIntent.getActivity(
            konteks,
            0,
            Intent(konteks, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val isi = konteks.getString(R.string.notif_tayang_isi)
        val kartu = Notification.Builder(konteks, KANAL)
            .setSmallIcon(R.drawable.ic_crosshair_r)
            .setContentTitle(konteks.getString(R.string.notif_tayang_judul, nomorEpisode))
            .setContentText(isi)
            .setStyle(Notification.BigTextStyle().bigText(isi))
            .setContentIntent(buka)
            .setAutoCancel(true)
            .build()

        manajer.notify(NOMOR_KARTU, kartu)
    }

    private fun pengelola(konteks: Context): NotificationManager =
        konteks.getSystemService(NotificationManager::class.java)

    private fun kanal(konteks: Context): NotificationChannel =
        NotificationChannel(
            KANAL,
            konteks.getString(R.string.notif_kanal_nama),
            // Tinggi supaya kartunya muncul sekilas di layar saat tayang, bukan
            // cuma mengendap diam di panel notifikasi.
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = konteks.getString(R.string.notif_kanal_ket)
        }
}
