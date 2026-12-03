package com.rout.app.notif

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rout.app.aktivitas.JenisAktivitas
import com.rout.app.aktivitas.RiwayatAktivitas

/**
 * Penerima siaran pengingat tayang.
 *
 * Dua hal yang datang ke sini. Pertama, alarm yang berbunyi di jam tayang:
 * notifikasinya ditampilkan lalu pengingat minggu depan dipasang. Kedua, siaran
 * sistem yang berarti alarmnya perlu dipasang ulang, yaitu HP yang baru menyala
 * dan izin alarm tepat waktu yang baru diberikan.
 *
 * HP yang baru menyala tidak lagi punya alarm yang hidup, jadi pengingatnya
 * dipasang kembali dari waktu yang tersimpan. Tanpa ini, pengingatnya cuma
 * berbunyi sampai HP dimatikan sekali.
 */
class PengingatPenerima : BroadcastReceiver() {

    override fun onReceive(konteks: Context, niat: Intent) {
        when (niat.action) {
            PengingatTayang.AKSI -> tayang(konteks, niat)

            Intent.ACTION_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> PengingatTayang.pasangUlang(konteks)
        }
    }

    private fun tayang(konteks: Context, niat: Intent) {
        val nomor = niat.getIntExtra(PengingatTayang.EKSTRA_NOMOR, 0)
        val waktu = niat.getLongExtra(PengingatTayang.EKSTRA_WAKTU, 0L)

        // Kalau notifikasi dimatikan pemakainya di pengaturan HP, alarmnya tetap
        // dimajukan supaya pengingat minggu depan tidak ikut hilang.
        if (NotifikasiPengingat.bolehTampil(konteks)) {
            NotifikasiPengingat.tampilkan(konteks, nomor)
            // Riwayat mencatat peristiwa yang benar-benar tampil di layar,
            // bukan yang sekadar dijadwalkan.
            if (nomor > 0) RiwayatAktivitas.catat(konteks, JenisAktivitas.TAYANG, nomor)
        }

        if (waktu > 0L) PengingatTayang.majukan(konteks, waktu, nomor)
    }
}
