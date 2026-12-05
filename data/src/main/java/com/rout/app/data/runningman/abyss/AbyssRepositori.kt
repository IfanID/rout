package com.rout.app.data.runningman.abyss

import android.content.Context
import com.rout.app.data.basisdata.basisDataBersama
import com.rout.app.data.runningman.lokal.RunningManDao
import com.rout.app.data.runningman.lokal.keEntity
import com.rout.app.data.runningman.lokal.keModel
import com.rout.app.data.runningman.model.Episode
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Jalan layar mengambil daftar episode Running Man.
 *
 * Sumbernya berkas terbitan, bukan abyss langsung: kunci abyss hanya dipegang
 * penerbit di server, jadi APK yang disebar tidak memuat rahasia apa pun.
 *
 * Dua fungsi sengaja dipisah. [tersimpan] hanya membaca HP, jadi halamannya bisa
 * tampil seketika; [segarkan] yang menyentuh jaringan berjalan di belakangnya.
 * Kalau keduanya digabung, halaman yang sudah punya simpanan pun menunggu
 * unduhan hanya untuk memastikan isinya baru.
 */
interface AbyssRepositori {

    /** Isi yang sudah tersimpan di HP, terurut dari nomor terbaru. */
    suspend fun tersimpan(): List<Episode>

    /** Menyegarkan simpanan dari jaringan, lalu mengembalikan seluruh isinya. */
    suspend fun segarkan(): List<Episode>

    /**
     * Aliran satu episode yang siap diserahkan ke pemutar Media3, atau null
     * kalau halamannya tidak terbaca dan pemutarnya harus kembali ke abyss.
     */
    suspend fun aliran(pemutar: String): AliranAbyss?
}

/**
 * Repositori daftar episode dari berkas terbitan, dengan simpanan di basis data.
 *
 * Hasil unduhan disimpan di tabel, bukan cuma ditahan di memori: tahanan memori
 * hilang begitu proses aplikasi mati, dan setiap aplikasi dibuka ulang pemakai
 * menunggu unduhan lagi. Simpanan itu sekaligus jadi cadangan: kalau penyegaran
 * gagal, daftar lama tetap tampil.
 *
 * Berkas terbitan selalu memuat seluruh daftar, jadi simpanannya diganti utuh.
 * Baris yang tidak ada lagi di berkas ikut dibuang supaya episode yang ditarik
 * dari abyss tidak tertinggal di HP.
 *
 * Kedua fungsinya aman dipanggil dari coroutine mana pun: unduhan dan query
 * Room-nya berjalan sendiri di `Dispatchers.IO`.
 */
internal class AbyssLokal(
    private val dao: RunningManDao,
) : AbyssRepositori {

    // Alamat /sora/ yang dibentuk resolver sudah memuat token, jadi hasilnya
    // ditahan selama aplikasi hidup supaya berpindah episode bolak-balik tidak
    // membongkar halamannya berulang kali.
    private val tumpukanAliran = ConcurrentHashMap<String, AliranAbyss>()

    override suspend fun tersimpan(): List<Episode> = dao.episodeAbyss().map { it.keModel() }

    override suspend fun segarkan(): List<Episode> = withContext(Dispatchers.IO) {
        val episode = SumberTerbitan.ambil()
            ?: throw IOException("Daftar episode terbitan tidak bisa diunduh")

        // Menghapus semua saat daftarnya kosong tidak bisa lewat penyaringan
        // nomor: daftar kosong berarti episodenya memang habis, bukan tak ada
        // yang perlu dibuang.
        if (episode.isEmpty()) {
            dao.hapusEpisodeAbyss()
        } else {
            dao.simpanEpisodeAbyss(episode.map { it.keEntity() })
            dao.hapusEpisodeAbyssTanpa(episode.map { it.nomor })
        }

        dao.episodeAbyss().map { it.keModel() }
    }

    override suspend fun aliran(pemutar: String): AliranAbyss? {
        if (pemutar.isBlank()) return null
        tumpukanAliran[pemutar]?.let { return it }
        return withContext(Dispatchers.IO) {
            ResolverAbyss.ambil(pemutar)?.also { tumpukanAliran[pemutar] = it }
        }
    }
}

/**
 * Perakitan di satu tempat, tanpa kunci: yang diunduh berkas terbitan yang
 * memang terbuka, jadi tidak ada rahasia yang perlu diserahkan pemanggil.
 */
fun buatAbyssRepositori(konteks: Context): AbyssRepositori =
    AbyssLokal(basisDataBersama(konteks).runningManDao())
