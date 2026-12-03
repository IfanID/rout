package com.rout.app.aktivitas

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Batas jumlah entri yang disimpan. Yang paling baru selalu di depan. */
private const val BATAS_MAKS = 50

// Simpanan riwayat. Dibaca dan ditulis dari proses aplikasi maupun dari
// penerima siaran saat alarm berbunyi, jadi ditulis dengan commit() supaya
// penerima siaran boleh dimatikan sistem begitu onReceive selesai.
private const val SIMPANAN = "riwayat_aktivitas"
private const val KUNCI_CATATAN = "catatan"
private const val KUNCI_URUT = "urut"

/**
 * Riwayat aktivitas Rout di perangkat ini.
 *
 * Isinya daftar peristiwa yang benar-benar tampil sebagai kartu notifikasi,
 * dibaca dari simpanan preferensi. Bedanya dengan notifikasi itu sendiri:
 * kartu notifikasi hilang begitu ditekan atau dihapus, sedangkan riwayat di
 * sini bertahan, supaya pemakai tahu ada yang terjadi saat dia tidak sedang
 * membuka aplikasi.
 *
 * Yang disimpan cuma peristiwa yang diumumkan, bukan kunjungan halaman:
 * mencatat halaman mana yang dibuka berarti membangun pelacak tanpa ada yang
 * memintanya.
 *
 * [alir] dipakai UI. Isinya dibaca ulang dari disk lewat [muat] saat aplikasi
 * dibuka, dan diperbarui langsung oleh setiap penulisan supaya layar ikut
 * bergerak tanpa menunggu [muat] berikutnya.
 */
internal object RiwayatAktivitas {

    private val _alir = MutableStateFlow<List<Aktivitas>>(emptyList())
    val alir: StateFlow<List<Aktivitas>> = _alir.asStateFlow()

    /** Membaca ulang isi simpanan ke [alir]. Dipanggil saat aplikasi dibuka. */
    fun muat(konteks: Context) {
        _alir.value = baca(konteks)
    }

    /** Mencatat satu peristiwa baru sebagai belum dibaca, di depan daftar. */
    fun catat(konteks: Context, jenis: JenisAktivitas, nomor: Int) {
        val baru = Aktivitas(
            id = urutBerikut(konteks),
            jenis = jenis,
            nomor = nomor,
            pada = System.currentTimeMillis(),
            dibaca = false,
        )
        val daftar = (listOf(baru) + baca(konteks)).take(BATAS_MAKS)
        tulis(konteks, daftar)
        _alir.value = daftar
    }

    /** Menghapus satu entri menurut [id]. Tidak melakukan apa-apa kalau id-nya
     *  sudah tidak ada, supaya pemanggilnya tidak perlu memeriksa lebih dulu. */
    fun hapus(konteks: Context, id: Long) {
        val lama = baca(konteks)
        val daftar = lama.filterNot { it.id == id }
        if (daftar.size == lama.size) return

        tulis(konteks, daftar)
        _alir.value = daftar
    }

    /**
     * Menandai seluruh entri terbaca. Dipanggil halaman riwayat yang sedang
     * dibuka, bukan panel lonceng: panel cuma menampilkan ringkasan, dan titik
     * yang hilang sebelum isinya terbaca tidak memberi kabar apa pun.
     */
    fun tandaiSemua(konteks: Context) {
        val lama = baca(konteks)
        if (lama.none { !it.dibaca }) return

        val daftar = lama.map { it.copy(dibaca = true) }
        tulis(konteks, daftar)
        _alir.value = daftar
    }

    /** Menghapus seluruh riwayat. Nomor urut sengaja tidak ikut dihapus,
     *  supaya id entri lama tidak pernah dipakai ulang. */
    fun kosongkan(konteks: Context) {
        if (baca(konteks).isEmpty()) return

        tulis(konteks, emptyList())
        _alir.value = emptyList()
    }

    /**
     * Membaca daftar dari disk. Entri yang bentuknya salah dilewati satu per
     * satu, bukan membuat seluruh daftar ditolak: satu baris rusak tidak boleh
     * menghapus puluhan baris yang sehat.
     */
    private fun baca(konteks: Context): List<Aktivitas> {
        val mentah = prefs(konteks).getString(KUNCI_CATATAN, null) ?: return emptyList()
        val larik = try {
            JSONArray(mentah)
        } catch (_: Exception) {
            return emptyList()
        }

        val hasil = ArrayList<Aktivitas>(larik.length())
        for (i in 0 until larik.length()) {
            val satu = larik.optJSONObject(i) ?: continue
            val id = satu.optLong("id", 0L)
            val jenis = JenisAktivitas.dariKunci(satu.optString("jenis"))
            val nomor = satu.optInt("nomor", 0)
            val pada = satu.optLong("pada", 0L)

            if (id <= 0L || jenis == null || nomor <= 0 || pada <= 0L) continue
            hasil += Aktivitas(
                id = id,
                jenis = jenis,
                nomor = nomor,
                pada = pada,
                dibaca = satu.optBoolean("dibaca", false),
            )
        }
        return hasil.take(BATAS_MAKS)
    }

    private fun tulis(konteks: Context, daftar: List<Aktivitas>) {
        val larik = JSONArray()
        daftar.forEach { entri ->
            larik.put(
                JSONObject()
                    .put("id", entri.id)
                    .put("jenis", entri.jenis.kunci)
                    .put("nomor", entri.nomor)
                    .put("pada", entri.pada)
                    .put("dibaca", entri.dibaca),
            )
        }
        prefs(konteks).edit().putString(KUNCI_CATATAN, larik.toString()).commit()
    }

    private fun urutBerikut(konteks: Context): Long {
        val simpanan = prefs(konteks)
        val berikut = simpanan.getLong(KUNCI_URUT, 0L) + 1L
        simpanan.edit().putLong(KUNCI_URUT, berikut).commit()
        return berikut
    }

    private fun prefs(konteks: Context): SharedPreferences =
        konteks.getSharedPreferences(SIMPANAN, Context.MODE_PRIVATE)
}
