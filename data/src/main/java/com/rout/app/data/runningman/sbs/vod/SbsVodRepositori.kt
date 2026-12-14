package com.rout.app.data.runningman.sbs.vod

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jalan layar mengambil daftar dan aliran putar arsip video asli SBS.
 *
 * Terpisah dari [com.rout.app.data.runningman.RunningManRepositori] karena
 * sumbernya lain lagi: jadwal dan arsip abyss bukan arsip VOD SBS. Kalau
 * digabung, beranda Running Man selalu ikut menunggu permintaan arsip yang
 * hanya dibutuhkan saat halaman video asli dibuka.
 */
interface SbsVodRepositori {

    /**
     * Seluruh episode arsip SBS, terurut dari nomor terbaru.
     *
     * Melempar kalau pengunduhan gagal dan tidak ada hasil sebelumnya yang bisa
     * dipakai; halaman yang memanggilnya sudah punya keadaan gagalnya sendiri.
     */
    suspend fun muat(): List<EpisodeSbs>

    /**
     * Daftar dengan penanda pratinjau di batasnya sudah diperiksa ke jawaban
     * detail.
     *
     * Penanda `free` di daftar SBS meleset beberapa baris di batas: episode yang
     * baru masuk masa berbayar masih tertulis gratis, jadi label daftarnya
     * ketinggalan. Di sini baris gratis pertama versi daftar dan beberapa baris
     * sesudahnya diperiksa satu per satu sampai ketemu baris yang benar-benar
     * gratis, lalu baris berbayar yang berturut-turut itu ikut ditandai.
     *
     * Terpisah dari [muat] supaya halaman bisa menampilkan daftarnya lebih dulu
     * dan penambalan ini menyusul: pemeriksaannya beberapa permintaan yang tidak
     * perlu ditunggu sebelum daftarnya terlihat. Kalau pemeriksaannya gagal,
     * [daftar] dikembalikan apa adanya, dan penanda detail saat episodenya
     * dibuka tetap yang menentukan.
     */
    suspend fun periksaPratinjau(daftar: List<EpisodeSbs>): List<EpisodeSbs>

    /** Aliran satu episode yang siap diserahkan ke pemutar Media3. */
    suspend fun aliran(mdaId: String): HasilAliranSbs
}

/** Paling banyak sebanyak ini baris diperiksa saat menambal batas pratinjau. */
private const val BATAS_TAMBAL = 16

/**
 * Pelaksana [SbsVodRepositori] di atas API SBS, langsung dari jaringan.
 *
 * Arsipnya diunduh ulang setiap kali halaman ini dibuka, supaya episode baru
 * ikut terlihat tanpa menunggu apa pun. Hasil terakhir ditahan di memori hanya
 * sebagai cadangan: kalau pengunduhan ulang gagal sementara daftar lama masih
 * ada, yang lama itu yang dipakai. Daftar yang agak basi lebih berguna daripada
 * layar gagal padahal isinya baru saja ditampilkan.
 *
 * Daftarnya sengaja tidak disimpan ke disk: yang dibutuhkan cuma dibaca ulang
 * dari jaringan, dan menuliskannya menambah berkas yang harus dijaga tanpa
 * mengubah apa pun yang dilihat pemakai.
 */
internal class SbsVodJaringan : SbsVodRepositori {

    private var tersimpan: List<EpisodeSbs>? = null

    override suspend fun muat(): List<EpisodeSbs> = withContext(Dispatchers.IO) {
        val dariJaringan = unduh()
        if (dariJaringan == null) {
            return@withContext tersimpan ?: throw IOException("Arsip SBS tidak bisa diunduh")
        }
        tersimpan = dariJaringan
        dariJaringan
    }

    override suspend fun aliran(mdaId: String): HasilAliranSbs {
        if (mdaId.isBlank()) return HasilAliranSbs.Gagal
        return SumberSbs.sumber(mdaId)
    }

    override suspend fun periksaPratinjau(daftar: List<EpisodeSbs>): List<EpisodeSbs> {
        val bebasAwal = daftar.indexOfFirst { it.gratis }
        if (bebasAwal <= 0) return daftar

        // Baris diperiksa berurutan dari baris gratis pertama versi daftar,
        // sampai ketemu baris yang memang gratis. Berhenti juga kalau
        // jawabannya tidak terbaca atau batas pemeriksaannya tercapai: yang
        // sudah diperiksa tetap ditandai, yang belum biarlah seperti daftar.
        var diperiksa = 0
        while (diperiksa < BATAS_TAMBAL && bebasAwal + diperiksa < daftar.size) {
            val berbayar = SumberSbs.pratinjau(daftar[bebasAwal + diperiksa].mdaId)
            if (berbayar != true) break
            diperiksa++
        }
        return ResolverSbs.tambalBatasPratinjau(daftar, diperiksa)
    }

    /**
     * Seluruh arsip dalam satu permintaan, atau null kalau permintaannya gagal.
     *
     * Hasil kosong juga dianggap gagal: arsip Running Man yang benar tidak pernah
     * kosong, dan bentuk jawaban yang berubah lebih baik jatuh ke salinan memori
     * daripada tampil sebagai daftar kosong yang membingungkan.
     */
    private suspend fun unduh(): List<EpisodeSbs>? {
        val semua = SumberSbs.daftar() ?: return null
        if (semua.isEmpty()) return null

        // Duplikat dibuang menurut `mdaId` dengan kemunculan terakhir yang
        // menang. Urutannya dari nomor terbaru, dan tanggal terbaru memutus
        // nomor kembar: episode khusus bernomor kecil punya tanggal muda, jadi
        // ia berdampingan dengan episode asli yang bernomor sama.
        val perId = LinkedHashMap<String, EpisodeSbs>()
        for (episode in semua) perId[episode.mdaId] = episode
        return perId.values.sortedWith(
            compareByDescending<EpisodeSbs> { it.nomor }.thenByDescending { it.tanggal },
        )
    }
}

/** Perakitan di satu tempat, jadi pemanggil tidak perlu tahu kelas isinya. */
fun buatSbsVodRepositori(): SbsVodRepositori = SbsVodJaringan()
