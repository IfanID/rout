package com.rout.app.runningman.viu

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.rout.app.data.runningman.viu.SimpananViu
import com.rout.app.data.runningman.viu.buatViuRepositori
import com.rout.app.runningman.episode.pemutar.StatusTerjemahan
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

private const val KUNCI_NOMOR_EPISODE = "nomor_episode"

private const val AWALAN_KERJA_TERJEMAHAN = "viu_terjemahan"

private const val NAMA_KERJA_MODEL = "viu_model_terjemahan"

private const val PERCOBAAN_MAKS = 3

/**
 * Menjadwalkan penyiapan terjemahan satu episode.
 *
 * Dipanggil dari beberapa tempat: begitu pemeriksa episode baru menemukan
 * nomor baru, dan begitu sesi Viu berhasil masuk (episode berbayar hanya
 * terbuka dengan token akun). Pekerjaan yang sama tidak diantre dua kali.
 */
fun jadwalkanTerjemahanViu(konteks: Context, nomor: Int) {
    if (nomor <= 0) return
    val permintaan = OneTimeWorkRequestBuilder<PenyiapTerjemahanViu>()
        .setInputData(workDataOf(KUNCI_NOMOR_EPISODE to nomor))
        .setConstraints(
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
        )
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(konteks)
        .enqueueUniqueWork("$AWALAN_KERJA_TERJEMAHAN-$nomor", ExistingWorkPolicy.KEEP, permintaan)
}

/**
 * Menyiapkan model terjemahan lebih awal, tanpa menunggu episode baru.
 *
 * Dibatasi jaringan tak terukur supaya unduhan sekitar 30 MB tidak memakan
 * kuota seluler. Kalau pekerjaan terjemahan berjalan sebelum modelnya siap,
 * pekerjaan itu sendiri yang mengunduh modelnya, jadi tetap jalan walau
 * penyiapan awal ini tertunda.
 *
 * [paksa] dipakai saat pemakai menekan tombol Siapkan di Pengaturan: permintaan
 * eksplisit itu dijalankan walau sedang di jaringan seluler, jadi tidak menggantung
 * tanpa kabar. Penyiapan otomatis saat aplikasi dibuka tetap menunggu Wi-Fi.
 */
fun siapkanModelTerjemahanViu(konteks: Context, paksa: Boolean = false) {
    // Permintaan eksplisit ditandai berjalan lebih dulu, supaya baris Pengaturan
    // langsung menunjukkan penanda putar, bukan diam sampai pekerjaannya mulai.
    if (paksa) ModelTerjemahanViu.catat(konteks, StatusModelTerjemahan.MENYIAPKAN)

    val permintaan = OneTimeWorkRequestBuilder<SiapkanModelTerjemahan>()
        .setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(if (paksa) NetworkType.CONNECTED else NetworkType.UNMETERED)
                .build(),
        )
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(konteks)
        .enqueueUniqueWork(NAMA_KERJA_MODEL, ExistingWorkPolicy.REPLACE, permintaan)
}

/**
 * Membuang model yang sudah terunduh lalu mengunduhnya lagi.
 *
 * Dipakai tombol "Unduh ulang" di Pengaturan. Model yang masih ada membuat
 * permintaan unduh dianggap selesai seketika, jadi modelnya dibuang lebih dulu
 * supaya pengunduhannya benar-benar terjadi.
 */
suspend fun unduhUlangModelTerjemahanViu(konteks: Context) {
    ModelTerjemahanViu.hapus(konteks)
    siapkanModelTerjemahanViu(konteks, paksa = true)
}

/**
 * Menjadwalkan terjemahan episode terbaru yang sudah tercatat, kalau hasilnya
 * belum ada.
 *
 * Dipanggil saat aplikasi dibuka: episode yang muncul sebelum fitur ini pernah
 * jalan tidak pernah lewat pemeriksa episode baru, jadi terjemahannya tidak
 * disiapkan. Hasil yang sudah ada tidak dijadwalkan ulang, dan pekerjaan yang
 * sama tidak diantre dua kali.
 */
fun jadwalkanTerjemahanViuTerakhir(konteks: Context) {
    // Keadaan yang tersimpan dimuat dulu supaya penanda dan panel terjemahan
    // langsung tahu hasil yang sudah ada, sebelum pekerjaannya jalan.
    TerjemahanViu.muat(konteks)
    val nomor = SimpananViu.baca(konteks)
    if (nomor <= 0) return
    if (TerjemahanViu.ada(konteks, nomor)) return
    jadwalkanTerjemahanViu(konteks, nomor)
}

/**
 * Pekerjaan penyiap terjemahan satu episode.
 *
 * Alurnya mengikuti keadaan Viu, bukan urutan tetap: daftar subtitle dibaca
 * lebih dulu, dan keputusan berhenti diambil paling awal. Kalau Viu sudah
 * punya subtitle Indo resmi, hasil terjemahan yang tersimpan justru dibuang,
 * karena permintaan pemakainya adalah track resmi.
 */
class PenyiapTerjemahanViu(
    konteks: Context,
    parameter: WorkerParameters,
) : CoroutineWorker(konteks, parameter) {

    override suspend fun doWork(): Result {
        val nomor = inputData.getInt(KUNCI_NOMOR_EPISODE, 0)
        if (nomor <= 0) return Result.success()

        val repositori = buatViuRepositori()
        val daftar = try {
            repositori.muat()
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            // Daftar tidak bisa diunduh: bukan keadaan yang pasti, jadi dicoba
            // lagi daripada menyerah.
            return ulangAtauGagal(nomor)
        }
        val episode = daftar.firstOrNull { it.nomor == nomor } ?: return Result.success()

        // Episode berbayar menuntut sesi akun. Tanpa sesi, tidak ada yang bisa
        // dikerjakan sekarang; penjadwalan ulangnya dipasang setelah masuk.
        if (episode.premium && SesiViu.tokenAktif() == null) {
            TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.PERLU_MASUK)
            return Result.success()
        }

        val aliran = repositori.aliran(episode.ccsProductId, SesiViu.tokenAktif())
            ?: return ulangAtauGagal(nomor)
        val subtitle = aliran.subtitle ?: return ulangAtauGagal(nomor)

        // Subtitle Indo resmi sudah ada: terjemahannya justru dibuang.
        if (subtitle.any { it.bahasa == TerjemahanViu.KODE_INDO }) {
            TerjemahanViu.sinkron(applicationContext, nomor, subtitle)
            return Result.success()
        }

        // Terjemahan yang sudah ada dipakai ulang; episode Viu tidak diganti
        // subtitle-nya dalam selang satu episode.
        if (TerjemahanViu.ada(applicationContext, nomor)) {
            TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.SIAP)
            return Result.success()
        }

        val inggris = subtitle.firstOrNull { it.bahasa == TerjemahanViu.KODE_INGGRIS }
            ?: run {
                // Tanpa track Inggris tidak ada yang bisa diterjemahkan.
                TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.BELUM)
                return Result.success()
            }

        TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.MENYIAPKAN)

        val vtt = repositori.subtitleVtt(inggris.url) ?: return ulangAtauGagal(nomor)

        val penerjemah = PenerjemahMl.buat() ?: return ulangAtauGagal(nomor)
        return try {
            // Persentasenya baru berarti setelah jumlah cue-nya diketahui; baris
            // ini mencatat tiap perubahan persen saja, bukan tiap cue, supaya
            // pekerjaan latar tidak mengirim ratusan pembaruan ke layar.
            val aturan = PembacaAturanTerjemahan.muat(applicationContext)
            var persenTerakhir = -1
            val hasil = VttTerjemahan.keIndonesia(vtt, aturan, penerjemah::terjemah) { selesai, total ->
                val persen = if (total <= 0) 0 else selesai * 100 / total
                if (persen != persenTerakhir) {
                    persenTerakhir = persen
                    TerjemahanViu.simpanProgres(nomor, selesai, total)
                }
            }
            TerjemahanViu.simpan(applicationContext, nomor, hasil)
            TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.SIAP)
            Result.success()
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            ulangAtauGagal(nomor)
        } finally {
            penerjemah.tutup()
        }
    }

    private fun ulangAtauGagal(nomor: Int): Result {
        if (runAttemptCount >= PERCOBAAN_MAKS) {
            TerjemahanViu.simpanStatus(applicationContext, nomor, StatusTerjemahan.GAGAL)
            return Result.failure()
        }
        return Result.retry()
    }
}

/** Pekerjaan penyiap model terjemahan, terpisah dari penerjemahan episode. */
class SiapkanModelTerjemahan(
    konteks: Context,
    parameter: WorkerParameters,
) : CoroutineWorker(konteks, parameter) {

    override suspend fun doWork(): Result {
        ModelTerjemahanViu.catat(applicationContext, StatusModelTerjemahan.MENYIAPKAN)
        return if (PenerjemahMl.siapkan()) {
            ModelTerjemahanViu.catat(applicationContext, StatusModelTerjemahan.TERUNDUH)
            Result.success()
        } else if (runAttemptCount >= PERCOBAAN_MAKS) {
            ModelTerjemahanViu.catat(applicationContext, StatusModelTerjemahan.GAGAL)
            Result.failure()
        } else {
            Result.retry()
        }
    }
}
