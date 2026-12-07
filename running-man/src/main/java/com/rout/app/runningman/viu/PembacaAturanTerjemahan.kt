package com.rout.app.runningman.viu

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Pembaca kamus pasca-pemrosesan dari berkas SQLite yang ikut dikirim bersama APK.
 *
 * Datanya sengaja tidak ditulis di kode supaya bisa membesar dan disunting lewat
 * alat SQLite biasa. Berkasnya disalin sekali ke folder aplikasi lalu dibuka
 * hanya-baca; salinan dibuat ulang kalau ukuran asetnya berubah, jadi mengganti
 * kamus cukup dengan mengganti `pascapemrosesan.db` di assets.
 *
 * Hasilnya ditahan di memori supaya kamus dibaca sekali saja, bukan tiap episode.
 */
internal object PembacaAturanTerjemahan {

    private const val NAMA_ASET = "pascapemrosesan.db"

    private const val JARAK_PARTIKEL_BAWAAN = 10

    @Volatile
    private var tersimpan: AturanTerjemahan? = null

    /**
     * Seluruh aturan, atau [AturanTerjemahan.KOSONG] kalau berkasnya tidak bisa
     * dibaca. Kamus yang rusak tidak boleh menggagalkan terjemahan; subtitle
     * tetap disusun walau tanpa perapian.
     */
    fun muat(konteks: Context): AturanTerjemahan {
        tersimpan?.let { return it }
        return synchronized(this) {
            tersimpan ?: runCatching { baca(konteks) }
                .getOrDefault(AturanTerjemahan.KOSONG)
                .also { tersimpan = it }
        }
    }

    private fun baca(konteks: Context): AturanTerjemahan {
        val berkas = salinAset(konteks)
        val db = SQLiteDatabase.openDatabase(
            berkas.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
        return db.use { bacaTabel(it) }
    }

    private fun bacaTabel(db: SQLiteDatabase): AturanTerjemahan {
        val kelompok = mapOf(
            "istilah" to mutableListOf<GantiTerjemahan>(),
            "sapaan" to mutableListOf(),
            "ragam" to mutableListOf(),
            "nama" to mutableListOf(),
            "lindungi" to mutableListOf(),
        )
        db.rawQuery("SELECT kelompok, cocok, ganti, regex FROM ganti ORDER BY id", null)
            .use { kursor ->
                val iKelompok = kursor.getColumnIndexOrThrow("kelompok")
                val iCocok = kursor.getColumnIndexOrThrow("cocok")
                val iGanti = kursor.getColumnIndexOrThrow("ganti")
                val iRegex = kursor.getColumnIndexOrThrow("regex")
                while (kursor.moveToNext()) {
                    val tujuan = kelompok[kursor.getString(iKelompok)] ?: continue
                    val cocok = kursor.getString(iCocok)
                    val ganti = kursor.getString(iGanti)
                    tujuan += if (kursor.getInt(iRegex) == 1) {
                        GantiTerjemahan.pola(cocok, ganti)
                    } else {
                        GantiTerjemahan.frasa(cocok, ganti)
                    }
                }
            }
        return AturanTerjemahan(
            istilah = kelompok.getValue("istilah"),
            sapaan = kelompok.getValue("sapaan"),
            ragam = kelompok.getValue("ragam"),
            nama = kelompok.getValue("nama"),
            lindungi = kelompok.getValue("lindungi"),
            partikel = bacaPartikel(db),
            partikelJarak = bacaJarakPartikel(db),
        )
    }

    /**
     * Jarak kemunculan partikel, dibaca dari tabel `meta`. Kalau barisnya tidak
     * ada atau nilainya bukan angka, dipakai [JARAK_PARTIKEL_BAWAAN].
     */
    private fun bacaJarakPartikel(db: SQLiteDatabase): Int {
        db.rawQuery("SELECT nilai FROM meta WHERE kunci = 'partikel_jarak'", null).use { kursor ->
            return if (kursor.moveToFirst()) {
                kursor.getString(0).toIntOrNull() ?: JARAK_PARTIKEL_BAWAAN
            } else {
                JARAK_PARTIKEL_BAWAAN
            }
        }
    }

    /**
     * Partikel daerah, dikembangkan sesuai bobotnya supaya pemilihan acak
     * berbobot cukup dengan indeks biasa. Urutan id dipertahankan agar hasil
     * pemilihan dapat diulang.
     */
    private fun bacaPartikel(db: SQLiteDatabase): List<String> {
        val hasil = mutableListOf<String>()
        db.rawQuery("SELECT teks, bobot FROM partikel ORDER BY id", null).use { kursor ->
            val iTeks = kursor.getColumnIndexOrThrow("teks")
            val iBobot = kursor.getColumnIndexOrThrow("bobot")
            while (kursor.moveToNext()) {
                repeat(kursor.getInt(iBobot).coerceAtLeast(0)) {
                    hasil += kursor.getString(iTeks)
                }
            }
        }
        return hasil
    }

    /**
     * Menyalin aset ke folder aplikasi bila belum ada atau ukurannya sudah
     * berbeda. Ukuran aset dibaca lewat `openFd`, yang menuntut `db` tidak
     * dimampatkan di APK; kalau ternyata tetap dimampatkan, salinannya
     * dikerjakan tanpa perbandingan ukuran.
     */
    private fun salinAset(konteks: Context): File {
        val tujuan = File(konteks.filesDir, NAMA_ASET)
        val panjangAset = runCatching {
            konteks.assets.openFd(NAMA_ASET).use { it.length }
        }.getOrNull()
        if (panjangAset != null && tujuan.exists() && tujuan.length() == panjangAset) {
            return tujuan
        }
        konteks.assets.open(NAMA_ASET).use { masuk ->
            tujuan.outputStream().use { keluar -> masuk.copyTo(keluar) }
        }
        return tujuan
    }
}
