package com.rout.app.runningman.viu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.rout.app.data.runningman.viu.SimpananViu
import com.rout.app.data.runningman.viu.ViuRepositori
import com.rout.app.data.runningman.viu.EpisodeViu
import kotlin.coroutines.cancellation.CancellationException

/** Keadaan pembacaan daftar episode Viu. */
private sealed interface KeadaanViu {
    data object Memuat : KeadaanViu
    data class Siap(val daftar: List<EpisodeViu>) : KeadaanViu
    data object Gagal : KeadaanViu
}

/**
 * Gerbang pembacaan daftar episode Viu: keadaan memuat dan gagal berdiri dulu,
 * baru isinya.
 *
 * Tampilan memuat dan gagalnya diserahkan pemanggil, karena daftar yang sama
 * dipakai dua layar yang latarnya berbeda: halaman daftar memakai warna tema,
 * sedangkan layar menonton berlatar hitam dan teks tema tidak akan terbaca di
 * sana.
 *
 * Pembacaannya ditaruh di sini, bukan di repositori maupun di pintu masuk
 * modul, supaya beranda Running Man tidak ikut menunggu daftar Viu: halaman itu
 * baru membaca saat halamannya benar-benar dibuka.
 */
@Composable
internal fun ViuGate(
    repositori: ViuRepositori,
    modifier: Modifier = Modifier,
    tampilMemuat: @Composable (Modifier) -> Unit,
    tampilGagal: @Composable (onCobaLagi: () -> Unit, Modifier) -> Unit,
    isi: @Composable (List<EpisodeViu>) -> Unit,
) {
    // Menaikkan angka ini memaksa pembacaan diulang dari tombol coba lagi.
    var percobaan by remember { mutableIntStateOf(0) }
    val konteks = LocalContext.current

    val keadaan by produceState<KeadaanViu>(KeadaanViu.Memuat, repositori, percobaan) {
        value = KeadaanViu.Memuat
        value = try {
            KeadaanViu.Siap(repositori.muat())
        } catch (tertunda: CancellationException) {
            // Pembatalan bukan kegagalan: halamannya ditinggalkan, jadi
            // coroutine-nya harus benar-benar berhenti.
            throw tertunda
        } catch (e: Exception) {
            KeadaanViu.Gagal
        }
    }

    Box(modifier) {
        when (val sekarang = keadaan) {
            KeadaanViu.Memuat -> tampilMemuat(Modifier.fillMaxSize())
            KeadaanViu.Gagal -> tampilGagal({ percobaan++ }, Modifier.fillMaxSize())
            is KeadaanViu.Siap -> {
                // Daftar yang terlihat menandakan pemakai sudah tahu episode
                // terbarunya, jadi nomor terbesarnya dicatat di sini. Dengan
                // begitu pemeriksa latar belakang tidak menyusulkan notifikasi
                // untuk episode yang baru saja dilihat.
                LaunchedEffect(sekarang.daftar) {
                    val terbaru = sekarang.daftar.maxOfOrNull { it.nomor } ?: return@LaunchedEffect
                    if (terbaru > SimpananViu.baca(konteks)) SimpananViu.simpan(konteks, terbaru)
                }
                isi(sekarang.daftar)
            }
        }
    }
}
