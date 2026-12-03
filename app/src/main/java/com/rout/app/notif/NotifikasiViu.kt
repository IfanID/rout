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
 * Kartu notifikasi episode baru Running Man di Viu.
 *
 * Kanalnya berdiri sendiri, terpisah dari kanal pengingat tayang, supaya
 * pemakai bisa mematikan salah satunya saja: pengingat tayang berbunyi di jam
 * tayang SBS, sedangkan kartu ini menyusul begitu episodenya muncul di Viu.
 */
internal object NotifikasiViu {

    private const val KANAL = "episode_baru_viu"

    // Nomor kartu tetap, dan berbeda dari kartu pengingat tayang, supaya kedua
    // pemberitahuan itu tidak saling menimpa di panel notifikasi.
    private const val NOMOR_KARTU = 2

    /** Apakah notifikasi Rout boleh tampil di perangkat ini. */
    fun bolehTampil(konteks: Context): Boolean =
        pengelola(konteks).areNotificationsEnabled()

    /** Menampilkan kartu episode baru untuk nomor episode terbaru di Viu. */
    fun tampilkan(konteks: Context, nomorEpisode: Int) {
        val manajer = pengelola(konteks)
        manajer.createNotificationChannel(kanal(konteks))

        // Menekan kartunya membuka MainActivity dengan penanda khusus, supaya
        // aplikasi langsung berpindah ke halaman Episode by.viu, bukan sekadar
        // membuka slot yang terakhir tampil.
        val buka = PendingIntent.getActivity(
            konteks,
            0,
            Intent(konteks, MainActivity::class.java).setAction(MainActivity.AKSI_BUKA_VIU),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val isi = konteks.getString(R.string.notif_viu_isi)
        val kartu = Notification.Builder(konteks, KANAL)
            .setSmallIcon(R.drawable.ic_crosshair_r)
            .setContentTitle(konteks.getString(R.string.notif_viu_judul, nomorEpisode))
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
            konteks.getString(R.string.notif_viu_kanal_nama),
            // Menengah: kartunya tampil dan berbunyi di panel notifikasi, tetapi
            // tidak menyergap layar seperti pengingat tayang yang waktunya
            // memang ditunggu.
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = konteks.getString(R.string.notif_viu_kanal_ket)
        }
}
