package com.rout.app.notif

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rout.app.data.runningman.viu.SimpananViu
import com.rout.app.runningman.viu.jadwalkanTerjemahanViu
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
                if (ketemu) {
                    // Episode baru sudah tercatat di SimpananViu oleh pemeriksa.
                    // Terjemahan disiapkan di pekerjaan latar: daftar subtitle
                    // Viu baru dibaca di sana, dan episodenya bisa saja unggul
                    // sebelum subtitle Indo-nya ikut terbit.
                    val nomor = SimpananViu.baca(konteks)
                    if (nomor > 0) jadwalkanTerjemahanViu(konteks, nomor)
                }
                PengingatViu.selesaiPeriksa(konteks, ketemu)
            } finally {
                hasil.finish()
            }
        }
    }
}
