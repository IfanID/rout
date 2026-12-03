package com.rout.app.notif

import android.content.Context
import com.rout.app.aktivitas.JenisAktivitas
import com.rout.app.aktivitas.RiwayatAktivitas
import com.rout.app.data.runningman.viu.SimpananViu
import com.rout.app.data.runningman.viu.buatViuRepositori
import kotlin.coroutines.cancellation.CancellationException

/**
 * Pemeriksa episode baru Running Man di Viu.
 *
 * Jalannya cuma satu: ambil daftar Viu, lihat nomor terbesar, lalu bandingkan
 * dengan nomor yang sudah tercatat di perangkat. Kalau lebih besar, berarti ada
 * episode baru, dan kartunya ditampilkan.
 *
 * Pemeriksaan pertama sengaja tidak menampilkan apa pun: nomor terbesar yang
 * ditemukan saat itu hanya dicatat. Tanpa aturan ini, episode yang sudah ada
 * sebelum fiturnya pernah jalan (termasuk yang sudah ditonton pemakai) akan
 * dilaporkan sebagai baru.
 */
internal object PemeriksaViu {

    /**
     * Memeriksa daftar Viu sekali.
     *
     * @return true kalau ada episode baru yang ditemukan, sehingga pemanggilnya
     *   tahu jendela pantau minggu ini boleh ditutup.
     */
    suspend fun periksa(konteks: Context): Boolean {
        val daftar = try {
            buatViuRepositori().muat()
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            // Jaringan gagal: bukan tanda ada episode baru, jadi jendela pantau
            // tetap dibuka untuk percobaan berikutnya.
            return false
        }

        val terbaru = daftar.maxOfOrNull { it.nomor } ?: return false
        val tercatat = SimpananViu.baca(konteks)

        // Belum ada catatan: ini pemeriksaan pertama, jadi nomornya dicatat
        // tanpa notifikasi supaya episode lama tidak disebut baru.
        if (tercatat == 0) {
            SimpananViu.simpan(konteks, terbaru)
            return false
        }
        if (terbaru <= tercatat) return false

        SimpananViu.simpan(konteks, terbaru)
        if (NotifikasiViu.bolehTampil(konteks)) {
            NotifikasiViu.tampilkan(konteks, terbaru)
            RiwayatAktivitas.catat(konteks, JenisAktivitas.VIU, terbaru)
        }
        return true
    }
}
