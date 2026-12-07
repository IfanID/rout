package com.rout.app.runningman.viu

import android.content.Context
import android.net.Uri
import com.rout.app.data.runningman.viu.SubtitleViu
import com.rout.app.runningman.R
import com.rout.app.runningman.episode.pemutar.ProgresTerjemahan
import com.rout.app.runningman.episode.pemutar.StatusTerjemahan
import com.rout.app.runningman.episode.pemutar.SubtitleMedia
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Penyimpanan hasil terjemahan subtitle Viu beserta keadaannya.
 *
 * Berkasnya ditaruh di penyimpanan privat aplikasi (`filesDir/terjemahan`),
 * bukan di cache, supaya tidak ikut dibersihkan Android selama subtitle Indo
 * resmi belum terbit. Satu berkas per episode, dan berkas yang sudah ada
 * dipakai ulang sampai Viu menerbitkan subtitle Indo-nya sendiri.
 *
 * Keadaannya disimpan terpisah di SharedPreferences karena ukurannya kecil,
 * sedangkan berkasnya besar. Salinannya juga ditahan di memori lewat [alir]
 * supaya layar ikut berubah begitu pekerjaan latar memperbaruinya, tanpa perlu
 * membuka ulang episode.
 */
internal object TerjemahanViu {

    /** Kode bahasa track resmi yang dicari Viu. */
    const val KODE_INDO = "id"

    /** Kode bahasa sumber terjemahan. */
    const val KODE_INGGRIS = "en"

    private const val FOLDER = "terjemahan"

    private const val PREF = "terjemahan_viu"

    private const val AWALAN_STATUS = "status-"

    private val _alir = MutableStateFlow<Map<Int, StatusTerjemahan>>(emptyMap())

    /** Keadaan terakhir tiap episode, ikut berubah saat pekerjaan latar jalan. */
    val alir: StateFlow<Map<Int, StatusTerjemahan>> = _alir.asStateFlow()

    private val _progres = MutableStateFlow<Map<Int, ProgresTerjemahan>>(emptyMap())

    /**
     * Progres terjemahan yang sedang berjalan.
     *
     * Hanya ada di memori, tidak ditulis ke disk: satu episode selesai dalam
     * hitungan menit, dan progres yang tersisa dari proses yang mati tidak
     * berguna bagi pemakainya.
     */
    val progres: StateFlow<Map<Int, ProgresTerjemahan>> = _progres.asStateFlow()

    private fun prefs(konteks: Context) = konteks.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun berkas(konteks: Context, nomor: Int): File =
        File(File(konteks.filesDir, FOLDER), "viu-$nomor.vtt")

    fun ada(konteks: Context, nomor: Int): Boolean = berkas(konteks, nomor).isFile

    /**
     * Keadaan satu episode.
     *
     * Nilainya dibaca dari salinan di memori kalau ada, dan baru jatuh ke
     * penyimpanan saat aplikasinya baru dibuka. Pembacaannya juga menyalin
     * nilainya ke memori supaya tidak bolak-balik membaca berkas setelan.
     */
    fun status(konteks: Context, nomor: Int): StatusTerjemahan {
        _alir.value[nomor]?.let { return it }
        val nama = prefs(konteks).getString("$AWALAN_STATUS$nomor", null)
            ?: return StatusTerjemahan.BELUM
        val nilai = runCatching { StatusTerjemahan.valueOf(nama) }
            .getOrDefault(StatusTerjemahan.BELUM)
        _alir.value = _alir.value + (nomor to nilai)
        return nilai
    }

    /** Menyimpan keadaan satu episode; dipanggil pekerjaan latar. */
    fun simpanStatus(konteks: Context, nomor: Int, baru: StatusTerjemahan) {
        prefs(konteks).edit().putString("$AWALAN_STATUS$nomor", baru.name).apply()
        _alir.value = _alir.value + (nomor to baru)
        // Progres hanya berarti selama penyiapannya berjalan; begitu keadaannya
        // pindah, angkanya dibuang supaya tidak tersisa di layar.
        if (baru != StatusTerjemahan.MENYIAPKAN) hapusProgres(nomor)
    }

    /** Mencatat progres terjemahan satu episode, dalam satuan cue. */
    fun simpanProgres(nomor: Int, selesai: Int, total: Int) {
        _progres.value = _progres.value + (nomor to ProgresTerjemahan(selesai, total))
    }

    /** Membuang progres satu episode; aman dipanggil walau belum ada catatannya. */
    fun hapusProgres(nomor: Int) {
        if (nomor in _progres.value) _progres.value = _progres.value - nomor
    }

    /** Memuat seluruh keadaan yang tersimpan, sekali saat aplikasi dibuka. */
    fun muat(konteks: Context) {
        val peta = _alir.value.toMutableMap()
        for ((kunci, nilai) in prefs(konteks).all) {
            if (!kunci.startsWith(AWALAN_STATUS)) continue
            val nomor = kunci.removePrefix(AWALAN_STATUS).toIntOrNull() ?: continue
            val nama = nilai as? String ?: continue
            val status = runCatching { StatusTerjemahan.valueOf(nama) }.getOrNull() ?: continue
            peta[nomor] = status
        }
        _alir.value = peta
    }

    /**
     * Menyimpan hasil terjemahan satu episode.
     *
     * Penulisannya lewat berkas sementara supaya berkas yang sedang dipakai
     * pemutar tidak pernah terbaca separuh kalau pekerjaan ini terganggu.
     */
    @Throws(IOException::class)
    fun simpan(konteks: Context, nomor: Int, isi: String) {
        val tujuan = berkas(konteks, nomor)
        tujuan.parentFile?.mkdirs()
        val sementara = File(tujuan.parentFile, "${tujuan.name}.tmp")
        sementara.writeText(isi)
        if (!sementara.renameTo(tujuan)) {
            tujuan.writeText(isi)
            sementara.delete()
        }
    }

    fun hapus(konteks: Context, nomor: Int) {
        berkas(konteks, nomor).delete()
    }

    /**
     * Track terjemahan yang layak dipasang di pemutar, atau null.
     *
     * Syaratnya tiga: daftar subtitle sudah terbaca, Viu belum punya subtitle
     * Indo resmi, dan berkas terjemahannya ada. Kalau daftarnya belum terbaca
     * (null), tidak ada keputusan yang diambil, supaya track otomatis tidak
     * tampil bersebelahan dengan subtitle resmi yang mungkin sudah ada.
     */
    fun track(
        konteks: Context,
        nomor: Int,
        subtitle: List<SubtitleViu>?,
    ): SubtitleMedia? {
        if (subtitle == null || subtitle.any { it.bahasa == KODE_INDO }) return null
        val berkas = berkas(konteks, nomor)
        if (!berkas.isFile) return null
        return SubtitleMedia(
            bahasa = konteks.getString(R.string.rm_viu_subtitle_otomatis),
            url = Uri.fromFile(berkas).toString(),
            bawaan = false,
            bahasaKode = KODE_INDO,
        )
    }

    /**
     * Menyesuaikan keadaan dengan daftar subtitle segar dari Viu.
     *
     * Dipanggil setiap daftar subtitle dibaca. Begitu subtitle Indo resmi
     * muncul, hasil terjemahan dibuang dan keadaannya ditandai [StatusTerjemahan.RESMI],
     * jadi bagian terjemahan di panel dan penandanya ikut disembunyikan.
     */
    fun sinkron(konteks: Context, nomor: Int, subtitle: List<SubtitleViu>?) {
        if (subtitle == null) return
        if (subtitle.any { it.bahasa == KODE_INDO }) {
            hapus(konteks, nomor)
            simpanStatus(konteks, nomor, StatusTerjemahan.RESMI)
        } else if (status(konteks, nomor) == StatusTerjemahan.RESMI) {
            // Subtitle resminya tidak ada lagi: keadaan lama dibuang supaya
            // bagian terjemahannya bisa muncul kembali.
            simpanStatus(konteks, nomor, StatusTerjemahan.BELUM)
        }
    }
}
