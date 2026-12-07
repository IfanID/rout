package com.rout.app.runningman.episode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rout.app.data.runningman.abyss.AbyssRepositori
import com.rout.app.data.runningman.model.Episode
import com.rout.app.runningman.ui.SebabGagal
import com.rout.app.runningman.ui.sebabGagal
import kotlin.coroutines.cancellation.CancellationException

/** Keadaan pembacaan daftar episode abyss. */
private sealed interface KeadaanAbyss {
    data object Memuat : KeadaanAbyss
    data class Siap(val daftar: List<Episode>) : KeadaanAbyss
    data class Gagal(val sebab: SebabGagal) : KeadaanAbyss
}

/**
 * Gerbang pembacaan daftar episode abyss: keadaan memuat dan gagal berdiri
 * dulu, baru isinya.
 *
 * Pembacaannya ditaruh di sini, bukan di repositori maupun di pintu masuk
 * modul, supaya beranda Running Man tidak ikut menunggu daftar abyss: halaman
 * yang memakainya baru membaca saat halamannya benar-benar dibuka.
 *
 * Isi yang sudah tersimpan ditampilkan lebih dulu, lalu penyegaran jaringannya
 * menyusul di belakang. Skeletonnya karena itu hanya muncul saat simpanannya
 * masih kosong, yaitu pada pembukaan pertama setelah pemasangan.
 *
 * Tampilan memuat dan gagalnya diserahkan pemanggil karena dua halaman memakai
 * daftar yang sama dengan bentuk yang berbeda: halaman daftar episode dan
 * halaman menonton.
 */
@Composable
internal fun AbyssGate(
    repositori: AbyssRepositori,
    modifier: Modifier = Modifier,
    tampilMemuat: @Composable (Modifier) -> Unit,
    tampilGagal: @Composable (sebab: SebabGagal, onCobaLagi: () -> Unit, Modifier) -> Unit,
    isi: @Composable (List<Episode>) -> Unit,
) {
    // Menaikkan angka ini memaksa pembacaan diulang dari tombol coba lagi.
    var percobaan by remember { mutableIntStateOf(0) }

    val keadaan by produceState<KeadaanAbyss>(KeadaanAbyss.Memuat, repositori, percobaan) {
        value = KeadaanAbyss.Memuat

        val awal = try {
            repositori.tersimpan()
        } catch (tertunda: CancellationException) {
            // Pembatalan bukan kegagalan: halamannya ditinggalkan, jadi
            // coroutine-nya harus benar-benar berhenti.
            throw tertunda
        } catch (e: Exception) {
            // Simpanan yang tidak terbaca diperlakukan seperti belum ada: yang
            // penting penyegaran jaringannya tetap dicoba.
            emptyList()
        }
        if (awal.isNotEmpty()) value = KeadaanAbyss.Siap(awal)

        value = try {
            KeadaanAbyss.Siap(repositori.segarkan())
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            // Daftar lama lebih berguna daripada layar gagal; layar gagal hanya
            // untuk saat belum ada isi apa pun yang bisa ditampilkan.
            if (awal.isNotEmpty()) KeadaanAbyss.Siap(awal) else KeadaanAbyss.Gagal(sebabGagal(e))
        }
    }

    Box(modifier) {
        when (val sekarang = keadaan) {
            KeadaanAbyss.Memuat -> tampilMemuat(Modifier.fillMaxSize())
            is KeadaanAbyss.Gagal -> tampilGagal(sekarang.sebab, { percobaan++ }, Modifier.fillMaxSize())
            is KeadaanAbyss.Siap -> isi(sekarang.daftar)
        }
    }
}
