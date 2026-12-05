package com.rout.app.data.runningman.viu

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Klien jaringan daftar episode Viu.
 *
 * Alamat dan parameternya bukan tebakan: itu yang dipakai halaman Viu sendiri.
 * Prefix `/api/` di depan `mobile` adalah bagian yang mudah terlewat; tanpa
 * itu semua permintaan menjawab 404.
 *
 * Satu musim diambil per permintaan, dan musim yang gagal dilewati. Lebih baik
 * menampilkan dua musim daripada layar kosong karena satu permintaan gagal.
 * Kalau seluruhnya gagal, hasilnya null, supaya pemanggilnya bisa membedakan
 * "tidak bisa diunduh" dari "memang tidak ada episode".
 */
internal object SumberViu {

    private const val ENDPOINT = "https://api-gateway-global.viu.com/api/mobile"

    /** Halaman episode, untuk menyusun tautan yang dibuka pemutar. */
    private const val HALAMAN = "https://www.viu.com/ott/id/id/vod"

    private const val BATAS_TUNGGU_MS = 12_000

    /** Satu musim: id serinya di Viu dan nama yang dipakai di tautan episodenya. */
    private data class Musim(val tahun: Int, val seri: String, val nama: String)

    /** Urutannya bebas; hasil akhirnya tetap diurutkan dari nomor terbaru. */
    private val MUSIM = listOf(
        Musim(2024, "72839", "Running-Man-2024"),
        Musim(2025, "85365", "Running-Man-2025"),
        Musim(2026, "97518", "Running-Man-2026"),
    )

    /**
     * Seluruh episode dari ketiga musim, terurut dari nomor terbaru, atau null
     * kalau tidak satu pun musim berhasil diambil.
     */
    suspend fun ambilSemua(): List<EpisodeViu>? = withContext(Dispatchers.IO) {
        val hasil = mutableListOf<EpisodeViu>()
        var berhasil = 0

        for (musim in MUSIM) {
            val satu = ambilMusim(musim) ?: continue
            berhasil++
            hasil += satu
        }

        if (berhasil == 0) null else hasil.sortedByDescending { it.nomor }
    }

    /** Isi satu musim, atau null kalau permintaan atau bentuk jawabannya gagal. */
    private fun ambilMusim(musim: Musim): List<EpisodeViu>? {
        val alamat = "$ENDPOINT?r=/vod/product-list&os_flag_id=1" +
            "&series_id=${musim.seri}&size=-1&sort=desc"
        val teks = ambilTeks(alamat) ?: return null
        return baca(teks, musim)
    }

    /** Isi jawaban, atau null kalau permintaannya gagal di tahap mana pun. */
    private fun ambilTeks(alamat: String): String? {
        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = BATAS_TUNGGU_MS
                sambungan.readTimeout = BATAS_TUNGGU_MS
                sambungan.requestMethod = "GET"
                sambungan.setRequestProperty("Accept", "application/json")
                // Halaman Viu sendiri mengirim perujuk ini; tanpa itu sebagian
                // permintaan ditolak.
                sambungan.setRequestProperty("Referer", "https://www.viu.com/")
                sambungan.setRequestProperty("User-Agent", "Rout/0.0.1")
                if (sambungan.responseCode != HttpURLConnection.HTTP_OK) return null
                sambungan.inputStream.bufferedReader().use { it.readText() }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Bentuk jawaban yang dipetik: `data.product_list[]`. */
    private fun baca(teks: String, musim: Musim): List<EpisodeViu>? {
        val daftar = try {
            JSONObject(teks).optJSONObject("data")?.optJSONArray("product_list")
        } catch (e: Exception) {
            null
        } ?: return null

        val hasil = mutableListOf<EpisodeViu>()
        for (i in 0 until daftar.length()) {
            val satu = daftar.optJSONObject(i) ?: continue

            // Nomor dan id produk dua-duanya wajib: tanpa nomor barisnya tidak
            // bisa dibedakan, dan tanpa id produk tautannya tidak terbentuk.
            val nomor = satu.optString("number").toIntOrNull() ?: continue
            val produk = satu.optString("product_id").takeIf { it.isNotBlank() } ?: continue
            val tanggal = keTanggal(satu.optString("schedule_start_time").toLongOrNull() ?: 0L)

            hasil += EpisodeViu(
                nomor = nomor,
                judul = satu.optString("synopsis"),
                tahun = tanggal?.year ?: musim.tahun,
                tanggal = tanggal,
                tautan = "$HALAMAN/$produk/${musim.nama}",
                ccsProductId = satu.optString("ccs_product_id"),
                sampul = satu.optString("cover_image_url"),
                durasiDetik = satu.optString("time_duration").toIntOrNull() ?: 0,
                // Viu menandai episode berbayar lewat `user_level`; hanya 2 yang
                // berarti perlu akun, sisanya 0 alias gratis.
                premium = satu.optString("user_level").toIntOrNull() == 2,
            )
        }
        return hasil
    }

    /**
     * Detik tayang jadi tanggal UTC, supaya tanggalnya tidak bergeser satu hari
     * di perangkat yang zonanya bukan UTC.
     */
    private fun keTanggal(detik: Long): LocalDate? {
        if (detik <= 0L) return null
        return Instant.ofEpochSecond(detik).atZone(ZoneOffset.UTC).toLocalDate()
    }
}
