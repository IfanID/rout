package com.rout.app.data.runningman.sbs.vod

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Klien jaringan arsip VOD SBS: daftar seluruh episode dan aliran putar satu
 * episode.
 *
 * Daftar yang gagal dikembalikan sebagai null, bukan dilempar, supaya
 * pemanggilnya bisa membedakan "tidak bisa diunduh" dari "memang tidak ada".
 */
internal object SumberSbs {

    private const val BATAS_TUNGGU_MS = 15_000

    /** Seluruh episode arsip, atau null kalau permintaannya gagal. */
    suspend fun daftar(): List<EpisodeSbs>? = withContext(Dispatchers.IO) {
        val teks = ambil(SbsVod.alamatDaftar()) ?: return@withContext null
        ResolverSbs.bacaDaftar(teks)
    }

    /**
     * Apakah satu episode cuma pratinjau menurut jawaban detailnya, atau null
     * kalau jawabannya tidak terbaca.
     *
     * Dipakai memeriksa batas penanda daftar, jadi cuma satu permintaan: seluruh
     * mutunya tidak perlu diunduh untuk membaca penanda ini.
     */
    suspend fun pratinjau(mdaId: String): Boolean? = withContext(Dispatchers.IO) {
        val teks = ambil(SbsVod.alamatPutar(mdaId, SbsVod.RSCUSE_720)) ?: return@withContext null
        ResolverSbs.bacaPratinjau(teks)
    }

    /**
     * Aliran putar satu episode beserta seluruh mutu yang diminta.
     *
     * Tiap mutu butuh permintaannya sendiri; permintaan-permintaan itu dijalankan
     * bersamaan supaya menambah satu pilihan tidak menambah waktu tunggu.
     */
    suspend fun sumber(mdaId: String): HasilAliranSbs = withContext(Dispatchers.IO) {
        coroutineScope {
            val hasil = SbsVod.MUTU.map { rscuse -> async { satuMutu(mdaId, rscuse) } }.awaitAll()
            ResolverSbs.gabungMutu(hasil)
        }
    }

    /**
     * Satu jawaban mutu; kegagalan jaringan jadi [HasilAliranSbs.Gagal], kecuali
     * pembatalan: tugas yang dibatalkan harus benar-benar berhenti.
     */
    private suspend fun satuMutu(mdaId: String, rscuse: String): HasilAliranSbs =
        try {
            val teks = ambil(SbsVod.alamatPutar(mdaId, rscuse))
            if (teks == null) HasilAliranSbs.Gagal else ResolverSbs.bacaSumber(teks)
        } catch (tertunda: CancellationException) {
            throw tertunda
        } catch (e: Exception) {
            HasilAliranSbs.Gagal
        }

    /** Isi jawaban, atau null kalau permintaannya tidak berhasil. */
    private fun ambil(alamat: String): String? {
        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = BATAS_TUNGGU_MS
                sambungan.readTimeout = BATAS_TUNGGU_MS
                sambungan.requestMethod = "GET"
                sambungan.setRequestProperty("User-Agent", SbsVod.AGEN_PENGGUNA)
                sambungan.setRequestProperty("Accept", "application/json")
                if (sambungan.responseCode != HttpURLConnection.HTTP_OK) return null
                sambungan.inputStream.bufferedReader().use { it.readText() }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}
