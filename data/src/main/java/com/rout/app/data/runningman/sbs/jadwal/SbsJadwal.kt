package com.rout.app.data.runningman.sbs.jadwal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/** Pasangan nomor dan tanggal tayang episode terakhir, apa adanya dari SBS. */
internal data class TerakhirTayang(val nomor: Int, val tanggal: LocalDate)

/**
 * Klien jaringan jadwal tayang SBS: episode terakhir yang sudah bisa ditonton
 * ulang.
 *
 * Yang dibaca menu 다시보기 (vod), bukan daftar klip. Daftar klip menerbitkan
 * cuplikan sebelum episodenya tayang, jadi di sana episode yang belum tayang
 * sudah muncul dan jawabannya akan menggeser jadwal lebih cepat dari
 * seharusnya. Menu vod memuat episode penuh, dan bedanya bisa dilihat dari
 * `playtime`-nya yang panjang, sekitar 100 menit, bukan di bawah satu menit.
 *
 * `55286` adalah id menu 다시보기 acara ini, dan `vod` di tengah alamat itu
 * yang membedakannya dari `clip`.
 */
internal object SbsJadwal {

    private const val ALAMAT =
        "https://static.apis.sbs.co.kr/program-api/3.0/main/contents/runningman/vod/55286" +
            "?platform=pc&limit=1"

    private const val BATAS_TUNGGU_MS = 8_000

    /** SBS memakai bentuk `2026.11.22`; setelah titiknya diganti jadi tanda hubung. */
    private val BentukTanggal = Regex("""\d{4}-\d{2}-\d{2}""")

    /**
     * Episode terakhir yang sudah tayang, atau null kalau SBS tidak bisa
     * dihubungi atau jawabannya tidak terbaca.
     *
     * Gagal dikembalikan sebagai null, bukan dilempar. Pemanggilnya sudah
     * memegang jadwal terakhir yang tersimpan, jadi berita buruk di sini tidak
     * perlu sampai ke layar.
     */
    suspend fun ambilTerakhir(): TerakhirTayang? = withContext(Dispatchers.IO) {
        val teks = ambilTeks() ?: return@withContext null
        baca(teks)
    }

    /**
     * Isi jawaban SBS, atau null kalau permintaannya gagal. Semua kegagalan
     * jaringan, dari alamat yang tidak terbentuk sampai sambungan yang putus di
     * tengah, diperlakukan sama: tidak ada jawaban yang bisa dipakai.
     */
    private fun ambilTeks(): String? {
        return try {
            val sambungan = URL(ALAMAT).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = BATAS_TUNGGU_MS
                sambungan.readTimeout = BATAS_TUNGGU_MS
                sambungan.requestMethod = "GET"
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

    /** Bentuk jawaban yang dipetik: `list[0].content.contentnumber` dan `broaddate`. */
    private fun baca(teks: String): TerakhirTayang? {
        val satu = try {
            JSONObject(teks).optJSONArray("list")?.optJSONObject(0)
        } catch (e: Exception) {
            null
        } ?: return null

        val nomor = satu.optJSONObject("content")?.optInt("contentnumber", 0) ?: 0
        val tanggal = keTanggal(satu.optString("broaddate"))

        // Dua-duanya wajib: nomor tanpa tanggal tidak bisa dihitung tanggal
        // berikutnya, dan tanggal tanpa nomor tidak berguna. Setengah jawaban
        // lebih buruk daripada jadwal cadangan yang utuh.
        if (nomor <= 0 || tanggal == null) return null
        return TerakhirTayang(nomor, tanggal)
    }

    /** `2026.11.22` jadi `2026-11-22`, atau null kalau bentuknya di luar dugaan. */
    private fun keTanggal(nilai: String): LocalDate? {
        val bersih = nilai.replace('.', '-').take(10)
        if (!BentukTanggal.matches(bersih)) return null
        return try {
            LocalDate.parse(bersih)
        } catch (e: Exception) {
            null
        }
    }
}
