package com.rout.app.runningman.sbs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.data.runningman.sbs.vod.SbsVodRepositori
import kotlin.coroutines.cancellation.CancellationException

/** Keadaan pembacaan arsip VOD SBS. */
private sealed interface KeadaanSbs {
    data object Memuat : KeadaanSbs
    data class Siap(val daftar: List<EpisodeSbs>) : KeadaanSbs
    data object Gagal : KeadaanSbs
}

/**
 * Gerbang pembacaan arsip VOD SBS: keadaan memuat dan gagal berdiri dulu, baru
 * isinya.
 *
 * Sama seperti gerbang Viu: pembacaannya ditaruh di sini, bukan di repositori
 * maupun di pintu masuk modul, supaya beranda Running Man tidak ikut menunggu
 * unduhan arsip yang panjang. Arsip SBS baru dibaca saat halaman ini benar-benar
 * dibuka.
 */
@Composable
internal fun SbsGate(
    repositori: SbsVodRepositori,
    modifier: Modifier = Modifier,
    tampilMemuat: @Composable (Modifier) -> Unit,
    tampilGagal: @Composable (onCobaLagi: () -> Unit, Modifier) -> Unit,
    isi: @Composable (List<EpisodeSbs>) -> Unit,
) {
    // Menaikkan angka ini memaksa pembacaan diulang dari tombol coba lagi.
    var percobaan by remember { mutableIntStateOf(0) }

    val keadaan by produceState<KeadaanSbs>(KeadaanSbs.Memuat, repositori, percobaan) {
        value = KeadaanSbs.Memuat
        val daftar = try {
            repositori.muat()
        } catch (tertunda: CancellationException) {
            // Pembatalan bukan kegagalan: halamannya ditinggalkan, jadi
            // coroutine-nya harus benar-benar berhenti.
            throw tertunda
        } catch (e: Exception) {
            null
        }

        if (daftar == null) {
            value = KeadaanSbs.Gagal
        } else {
            // Daftarnya tampil lebih dulu dengan penanda versi daftar, lalu
            // penanda di batas pratinjau menyusul setelah diperiksa ke jawaban
            // detail. Daftar panjang ini tidak perlu ikut menunggu beberapa
            // permintaan yang cuma menggeser beberapa baris labelnya.
            value = KeadaanSbs.Siap(daftar)
            val akurat = try {
                repositori.periksaPratinjau(daftar)
            } catch (tertunda: CancellationException) {
                throw tertunda
            } catch (e: Exception) {
                daftar
            }
            value = KeadaanSbs.Siap(akurat)
        }
    }

    Box(modifier) {
        when (val sekarang = keadaan) {
            KeadaanSbs.Memuat -> tampilMemuat(Modifier.fillMaxSize())
            KeadaanSbs.Gagal -> tampilGagal({ percobaan++ }, Modifier.fillMaxSize())
            is KeadaanSbs.Siap -> isi(sekarang.daftar)
        }
    }
}
