package com.rout.app.data.runningman.abyss

import com.rout.app.data.runningman.model.Episode
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Satu folder episode di abyss: nomornya dan id foldernya. */
internal data class FolderEpisode(val nomor: Int, val id: String)

/** Hasil membuka satu folder episode. */
internal sealed interface IsiFolder {

    /** Ada berkas yang siap diputar. */
    data class Siap(val episode: Episode) : IsiFolder

    /**
     * Folder ada, tetapi belum ada berkas yang siap diputar. Alur pemiliknya
     * memang begitu: foldernya dibuat dulu, videonya diunggah belakangan.
     * Folder seperti ini dicoba lagi di penyegaran berikutnya.
     */
    data object Kosong : IsiFolder

    /** Permintaannya gagal. Folder ini juga dicoba lagi nanti. */
    data object Gagal : IsiFolder
}

/**
 * Klien jaringan daftar episode Running Man di abyss.to.
 *
 * Alamat, nama parameter, dan arti tiap kolomnya disalin dari cara halaman web
 * Rout memanggil API yang sama, bukan tebakan. Empat hal yang tidak terbaca dari
 * kodenya sendiri:
 *
 * 1. Dua folder bernama mirip berdiri di root: "Running Man" dan "Running Man
 *    Thailand". Pencarian yang longgar akan mengambil yang Thai, jadi namanya
 *    dicocokkan persis.
 *
 * 2. Nomor episode ada di nama folder, bukan di nama berkas, dan `createdAt`
 *    bukan urutannya. Nomor folder yang dipakai.
 *
 * 3. Berkas yang belum `ready` masih diproses abyss. Pemutarnya menolak yang
 *    seperti itu, jadi hanya berkas `ready` yang diambil.
 *
 * 4. Satu folder berarti satu permintaan, jadi seluruh arsip berarti puluhan
 *    permintaan. Repositori yang menyimpan hasilnya dan hanya membuka folder
 *    yang belum dikenal; fungsi di sini hanya menyediakan bagian-bagiannya.
 *
 * Seluruh fungsi di berkas ini menghalangi (blocking) karena memakai
 * `HttpURLConnection`. Pemanggilnya wajib sudah berada di `Dispatchers.IO`.
 */
internal object SumberAbyss {

    private const val ENDPOINT = "https://api.abyss.to"

    /** Alamat halaman pemutar. Id berkasnya ditempel di belakangnya. */
    private const val PEMUTAR = "https://player.abyssplayer.com"

    /** Nama folder induk, dalam bentuk yang sudah dinormalkan. */
    private const val NAMA_INDUK = "running man"

    /** Batas item per halaman. Seratus adalah batas abyss. */
    private const val PER_HALAMAN = 100

    private const val BATAS_TUNGGU_MS = 12_000

    private val PolaNomor = Regex("episode\\s*(\\d+)", RegexOption.IGNORE_CASE)
    private val PolaSekat = Regex("\\s+")

    /** Akhiran berkas yang pasti video, dipakai menyaring isi folder episode. */
    private val AkhiranVideo = listOf(".mp4", ".mkv", ".m4v", ".mov", ".webm", ".ts")

    /** Folder induk "Running Man" di root, atau null kalau tidak ketemu. */
    fun cariInduk(kunci: String): String? {
        val isi = panggil(
            "/v1/folders/list",
            mapOf("key" to kunci, "maxResults" to "$PER_HALAMAN"),
        ) ?: return null

        val items = isi.optJSONArray("items") ?: return null
        for (i in 0 until items.length()) {
            val satu = items.optJSONObject(i) ?: continue
            if (normalisasi(satu.optString("name")) != NAMA_INDUK) continue
            return satu.optString("id").takeIf { it.isNotBlank() }
        }
        return null
    }

    /**
     * Folder episode di bawah folder induk, mengikuti `pageToken` sampai habis.
     * Null berarti daftarnya gagal diambil, dan itu berbeda dari daftar kosong:
     * yang gagal tidak boleh dipakai untuk membuang episode yang sudah tersimpan.
     */
    fun daftarFolder(kunci: String, induk: String): List<FolderEpisode>? {
        val hasil = mutableListOf<FolderEpisode>()
        var token: String? = null

        do {
            val param = mutableMapOf(
                "key" to kunci,
                "folderId" to induk,
                "maxResults" to "$PER_HALAMAN",
            )
            token?.let { param["pageToken"] = it }

            val isi = panggil("/v1/folders/list", param) ?: return null
            val items = isi.optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val satu = items.optJSONObject(i) ?: continue
                    val id = satu.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val nomor = keNomor(satu.optString("name")) ?: continue
                    hasil += FolderEpisode(nomor, id)
                }
            }

            token = if (isi.isNull("pageToken")) {
                null
            } else {
                isi.optString("pageToken").takeIf { it.isNotBlank() }
            }
        } while (token != null)

        return hasil
    }

    /**
     * Satu episode dari isi foldernya. Kalau ada beberapa berkas, yang paling
     * baru unggahannya yang dipakai, jadi video yang diunggah ulang menang tanpa
     * disentuh. Berkas berakhiran video didahulukan supaya subtitle yang ikut
     * diunggah ke folder yang sama tidak terpilih sebagai episodenya.
     */
    fun isiFolder(kunci: String, folder: FolderEpisode): IsiFolder {
        val isi = panggil(
            "/v1/resources",
            mapOf(
                "key" to kunci,
                "folderId" to folder.id,
                "type" to "files",
                "maxResults" to "$PER_HALAMAN",
            ),
        ) ?: return IsiFolder.Gagal

        val items = isi.optJSONArray("items") ?: return IsiFolder.Kosong

        val siap = mutableListOf<Pair<JSONObject, String>>()
        for (i in 0 until items.length()) {
            val satu = items.optJSONObject(i) ?: continue
            if (satu.optBoolean("isDir", false)) continue
            if (satu.optString("status") != "ready") continue
            if (satu.optString("id").isBlank()) continue
            siap += satu to satu.optString("updatedAt")
        }
        if (siap.isEmpty()) return IsiFolder.Kosong

        // Berkas subtitle atau berkas lain di folder episode pernah bisa terpilih
        // sebagai videonya, karena yang dipakai hanya waktu ubah terbaru. Kalau
        // ada kandidat berakhiran video, hanya kandidat itu yang dihitung; kalau
        // tidak ada satu pun, kembali ke seluruh kandidat supaya episode yang
        // namanya tidak biasa tidak ikut hilang.
        val video = siap.filter { namaVideo(it.first.optString("name")) }
        val kandidat = video.ifEmpty { siap }

        var terpilih: JSONObject? = null
        var diubahTerpilih = ""
        for ((satu, diubah) in kandidat) {
            if (terpilih == null || diubah > diubahTerpilih) {
                terpilih = satu
                diubahTerpilih = diubah
            }
        }

        val berkas = terpilih ?: return IsiFolder.Kosong
        val idBerkas = berkas.optString("id")

        return IsiFolder.Siap(
            Episode(
                nomor = folder.nomor,
                tanggal = keTanggal(diubahTerpilih),
                ukuranMb = (berkas.optLong("size", 0L) / 1_000_000L).toInt(),
                resolusi = keResolusi(berkas.optJSONArray("resolutions")),
                pemutar = "$PEMUTAR/$idBerkas",
                adaSubtitle = adaSubtitle(kunci, idBerkas) == true,
            ),
        )
    }

    /**
     * Apakah berkas video punya subtitle yang menempel. Null berarti
     * pemeriksaannya gagal, dan pemanggilnya membiarkan nilai yang sudah ada.
     */
    fun adaSubtitle(kunci: String, idBerkas: String): Boolean? {
        if (idBerkas.isBlank()) return null
        val isi = panggil(
            "/v1/subtitles/$idBerkas/list",
            mapOf("key" to kunci),
        ) ?: return null
        return (isi.optJSONArray("items")?.length() ?: 0) > 0
    }

    /** Nama berkas yang berakhiran salah satu ekstensi video. */
    private fun namaVideo(nama: String): Boolean {
        val kecil = nama.trim().lowercase()
        return AkhiranVideo.any { kecil.endsWith(it) }
    }

    /** Nomor episode dari nama folder, atau null kalau bukan pola episode. */
    private fun keNomor(nama: String): Int? =
        PolaNomor.find(nama)?.groupValues?.get(1)?.toIntOrNull()

    /** Huruf besar-kecil dan spasi berlipat tidak berpengaruh saat mencocokkan. */
    private fun normalisasi(nama: String): String =
        PolaSekat.replace(nama.trim().lowercase(), " ")

    /**
     * Mutu yang benar-benar ada, apa adanya. Sengaja tidak disaring ke daftar
     * tetap: abyss pernah mengirim label di luar dokumentasinya, dan saringan
     * seperti itu akan diam-diam membuang mutu yang sebenarnya bisa diputar.
     */
    private fun keResolusi(daftar: JSONArray?): List<String> {
        if (daftar == null) return emptyList()

        val hasil = mutableListOf<String>()
        for (i in 0 until daftar.length()) {
            val satu = daftar.optString(i)
            if (satu.isNotBlank()) hasil += satu
        }
        return hasil
    }

    /** Waktu unggah berbentuk ISO dari abyss, dijadikan tanggal setempat. */
    private fun keTanggal(iso: String): LocalDate {
        return try {
            Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    private fun panggil(jalur: String, param: Map<String, String>): JSONObject? {
        val query = param.entries.joinToString("&") { (kunci, nilai) ->
            "$kunci=" + URLEncoder.encode(nilai, Charsets.UTF_8.name())
        }
        val teks = ambilTeks("$ENDPOINT$jalur?$query") ?: return null

        return try {
            JSONObject(teks)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Satu permintaan GET.
     *
     * Sambungannya sengaja tidak diputus setelah berhasil dibaca. Puluhan folder
     * dibuka bergiliran, dan membiarkan koneksinya masuk kolam berarti jabat
     * tangan TLS-nya tidak diulang tiap permintaan. Yang gagal tetap diputus
     * karena isinya memang tidak dibaca sampai habis.
     */
    private fun ambilTeks(alamat: String): String? {
        return try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            sambungan.connectTimeout = BATAS_TUNGGU_MS
            sambungan.readTimeout = BATAS_TUNGGU_MS
            sambungan.requestMethod = "GET"
            sambungan.setRequestProperty("Accept", "application/json")
            sambungan.setRequestProperty("User-Agent", "Rout/0.0.1")
            if (sambungan.responseCode != HttpURLConnection.HTTP_OK) {
                sambungan.disconnect()
                null
            } else {
                sambungan.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (e: Exception) {
            // Semua kegagalan jaringan diperlakukan sama: tidak ada jawaban yang
            // bisa dipakai, dan pemanggilnya akan mencoba lagi nanti.
            null
        }
    }
}
