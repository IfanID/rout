package com.rout.app.runningman.viu

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Penerjemah ML Kit Inggris ke Indonesia yang berjalan di perangkat sendiri.
 *
 * Model bahasanya bukan bagian dari APK: ML Kit mengunduhnya sekali (sekitar
 * 30 MB) lalu menerjemahkan tanpa jaringan. Karena itu modelnya disiapkan
 * lebih dulu lewat [siapkan], supaya episode yang baru muncul tidak menunggu
 * unduhan di tengah pekerjaan.
 *
 * Satu penerjemah melayani satu episode: [Translator] menahan model di memori,
 * jadi ia dibuka saat pekerjaan mulai dan ditutup setelah berkas VTT selesai.
 */
internal class PenerjemahMl private constructor(private val translator: Translator) {

    /** Terjemahan satu baris teks. */
    suspend fun terjemah(teks: String): String = translator.translate(teks).tunggu()

    fun tutup() {
        runCatching { translator.close() }
    }

    companion object {

        private val opsi = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.INDONESIAN)
            .build()

        /**
         * Penerjemah siap pakai dengan model terunduh, atau null kalau
         * penyiapannya gagal (jaringan putus atau Play services tidak ada).
         */
        suspend fun buat(): PenerjemahMl? {
            val translator = Translation.getClient(opsi)
            return try {
                translator.downloadModelIfNeeded().tunggu()
                PenerjemahMl(translator)
            } catch (e: Exception) {
                runCatching { translator.close() }
                null
            }
        }

        /** Memastikan model terunduh tanpa menahan penerjemahnya. */
        suspend fun siapkan(): Boolean {
            val translator = Translation.getClient(opsi)
            return try {
                translator.downloadModelIfNeeded().tunggu()
                true
            } catch (e: Exception) {
                false
            } finally {
                runCatching { translator.close() }
            }
        }
    }
}

/**
 * Menunggu [Task] Play services sebagai coroutine, tanpa menambah dependensi
 * `kotlinx-coroutines-play-services` yang hanya dipakai satu tempat.
 */
private suspend fun <T> Task<T>.tunggu(): T = suspendCancellableCoroutine { lanjut ->
    addOnSuccessListener { hasil -> lanjut.resume(hasil) }
    addOnFailureListener { galat -> lanjut.resumeWithException(galat) }
    addOnCanceledListener { lanjut.cancel() }
}

/** Keadaan model terjemahan yang ditampilkan di layar Pengaturan. */
enum class StatusModelTerjemahan {
    /** Belum diunduh, dan belum pernah dicoba. */
    BELUM,

    /** Sedang diantre atau sedang diunduh oleh pekerjaan latar. */
    MENYIAPKAN,

    /** Kedua model sudah terunduh dan siap dipakai tanpa jaringan. */
    TERUNDUH,

    /** Unduhannya menyerah setelah beberapa percobaan. */
    GAGAL,
}

/**
 * Keadaan model terjemahan ML Kit, dipakai baris Pengaturan.
 *
 * Modelnya bukan bagian dari APK: ML Kit mengunduhnya sekali (sekitar 30 MB)
 * dari Play services, lalu menerjemahkan tanpa jaringan. Play services tidak
 * memberi progres persen, jadi [StatusModelTerjemahan.MENYIAPKAN] hanya berarti
 * pekerjaan penyiapannya sedang berjalan.
 */
object ModelTerjemahanViu {

    private const val PREF = "model_terjemahan_viu"

    private const val KUNCI = "status"

    private val _status = MutableStateFlow(StatusModelTerjemahan.BELUM)

    /** Keadaan terakhir, ikut berubah saat pekerjaan latar memperbaruinya. */
    val status: StateFlow<StatusModelTerjemahan> = _status.asStateFlow()

    /**
     * Menanyakan langsung ke Play services apakah kedua model sudah terunduh.
     *
     * Kalau ternyata sudah, keadaannya dinaikkan jadi terunduh tanpa menunggu
     * pekerjaan latar. Kalau belum, yang dipakai keadaan yang tersimpan, supaya
     * pekerjaan yang sedang jalan atau yang pernah gagal tidak tertimpa.
     */
    suspend fun periksa(konteks: Context): StatusModelTerjemahan {
        val hasil = try {
            if (sudahTerunduh()) StatusModelTerjemahan.TERUNDUH else baca(konteks)
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            // Play services tidak menjawab: yang dipakai keadaan tersimpan,
            // supaya baris Pengaturan tetap menampilkan sesuatu yang masuk akal.
            baca(konteks)
        }
        catat(konteks, hasil)
        return hasil
    }

    internal fun catat(konteks: Context, baru: StatusModelTerjemahan) {
        prefs(konteks).edit().putString(KUNCI, baru.name).apply()
        _status.value = baru
    }

    /**
     * Membuang kedua model terunduh yang ada di perangkat.
     *
     * Dipakai tombol "Hapus" dan "Unduh ulang" di Pengaturan. Model yang masih
     * ada membuat permintaan unduh dianggap selesai seketika, jadi membuangnya
     * juga menjadi langkah pertama pengunduhan ulang.
     */
    suspend fun hapus(konteks: Context): Boolean {
        val pengelola = RemoteModelManager.getInstance()
        val model = listOf(
            TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build(),
            TranslateRemoteModel.Builder(TranslateLanguage.INDONESIAN).build(),
        )
        var berhasil = true
        for (satu in model) {
            try {
                pengelola.deleteDownloadedModel(satu).tunggu()
            } catch (tertunda: CancellationException) {
                throw tertunda
            } catch (e: Exception) {
                berhasil = false
            }
        }
        catat(konteks, if (berhasil) StatusModelTerjemahan.BELUM else StatusModelTerjemahan.GAGAL)
        return berhasil
    }

    private fun baca(konteks: Context): StatusModelTerjemahan {
        val nama = prefs(konteks).getString(KUNCI, null) ?: return StatusModelTerjemahan.BELUM
        val nilai = runCatching { StatusModelTerjemahan.valueOf(nama) }
            .getOrDefault(StatusModelTerjemahan.BELUM)
        _status.value = nilai
        return nilai
    }

    private fun prefs(konteks: Context) = konteks.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private suspend fun sudahTerunduh(): Boolean {
        val pengelola = RemoteModelManager.getInstance()
        val inggris = TranslateRemoteModel.Builder(TranslateLanguage.ENGLISH).build()
        val indonesia = TranslateRemoteModel.Builder(TranslateLanguage.INDONESIAN).build()
        return pengelola.isModelDownloaded(inggris).tunggu() &&
            pengelola.isModelDownloaded(indonesia).tunggu()
    }
}
