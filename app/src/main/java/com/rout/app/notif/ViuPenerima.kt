package com.rout.app.notif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Penerima siaran pemeriksaan Viu.
 *
 * Dua siaran datang ke sini. Pertama, alarm jadwal pemeriksaan: daftar Viu
 * diperiksa lalu pemeriksaan berikutnya dijadwalkan. Kedua, siaran sistem
 * bahwa HP baru menyala: jadwal pantau dipasang ulang dari jam tayang yang
 * tersimpan, karena alarmnya hilang selama HP mati.
 */
class ViuPenerima : BroadcastReceiver() {

    override fun onReceive(konteks: Context, niat: Intent) {
        when (niat.action) {
            PengingatViu.AKSI -> periksa(konteks)
            Intent.ACTION_BOOT_COMPLETED -> PengingatViu.pasangUlang(konteks)
        }
    }

    private fun periksa(konteks: Context) {
        // Penerima siaran harus selesai cepat, sedangkan unduhan daftar Viu
        // butuh jaringan. Karena itu hasilnya ditahan dulu lewat goAsync(),
        // lalu coroutine di latar yang menyelesaikannya.
        val hasil = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ketemu = PemeriksaViu.periksa(konteks)
                PengingatViu.selesaiPeriksa(konteks, ketemu)
            } finally {
                hasil.finish()
            }
        }
    }
}
