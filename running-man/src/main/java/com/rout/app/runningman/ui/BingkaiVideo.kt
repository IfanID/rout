package com.rout.app.runningman.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import com.rout.app.data.runningman.abyss.ResolverAbyss
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Sebagian berkas abyss tidak punya poster, jadi Rout mengambil sendiri satu
// bingkai dari videonya. Batas titik acak: bagian pembuka dan penutup sengaja
// dilewati supaya yang tertangkap bukan intro atau kredit.
private const val PersenAwal = 3.0
private const val PersenAkhir = 95.0

// Kalau frame acak pertama kebetulan gelap atau cuma kartu teks, dicoba lagi
// beberapa titik lain sebelum menyerah.
private const val MaksPercobaan = 3

private const val LebarBingkai = 640
private const val MutuJpeg = 85

private const val NamaFolder = "bingkai_episode"

private const val UaBingkai =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"

// Cache memori: bingkai yang sedang terlihat saja yang perlu ditahan. Sisanya
// sudah tersimpan permanen di berkas, jadi batas ini tidak akan penuh.
private val BingkaiCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

// Satu pengambilan berjalan sekaligus: hanya episode tanpa poster yang memakai
// jalur ini, jadi menahan yang lain tidak membuat daftar menunggu lama.
private val KunciBingkai = Mutex()

/**
 * Bingkai satu episode abyss, diambil dari videonya sendiri.
 *
 * Dipakai sebagai cadangan saat poster abyss tidak ada: halaman pemutarnya
 * dibongkar lewat [ResolverAbyss], satu titik acak antara [PersenAwal] dan
 * [PersenAkhir] durasi diambil dengan `MediaMetadataRetriever`, lalu hasilnya
 * diperkecil dan disimpan permanen di `filesDir`. Selama berkasnya ada,
 * videonya tidak disentuh lagi.
 *
 * Fungsi ini menghalangi saat membongkar aliran dan membaca frame, jadi seluruh
 * badannya berjalan di `Dispatchers.IO`. Null berarti bingkai tidak bisa dibuat,
 * dan pemanggilnya kembali ke mark R. Viu tidak memakai jalur ini.
 */
internal suspend fun muatBingkaiVideo(konteks: Context, pemutar: String): Bitmap? =
    withContext(Dispatchers.IO) {
        val slug = slugBingkai(pemutar)
        if (slug.isEmpty()) return@withContext null

        BingkaiCache.get(slug)?.let { return@withContext it }

        KunciBingkai.withLock {
            BingkaiCache.get(slug)?.let { return@withLock it }

            bacaBingkai(konteks, slug)?.let {
                BingkaiCache.put(slug, it)
                return@withLock it
            }

            buatBingkai(konteks, pemutar, slug)?.also { BingkaiCache.put(slug, it) }
        }
    }

/** Id berkas dari alamat pemutar, dibersihkan supaya aman jadi nama berkas. */
private fun slugBingkai(pemutar: String): String =
    pemutar.substringBefore('#').trimEnd('/').substringAfterLast('/')
        .replace(Regex("[^A-Za-z0-9_-]"), "_")

private fun berkasBingkai(konteks: Context, slug: String): File =
    File(File(konteks.filesDir, NamaFolder), "$slug.jpg")

/** Bingkai yang sudah tersimpan, atau null kalau belum ada atau rusak. */
private fun bacaBingkai(konteks: Context, slug: String): Bitmap? {
    val berkas = berkasBingkai(konteks, slug)
    if (!berkas.isFile || berkas.length() == 0L) return null
    return BitmapFactory.decodeFile(berkas.absolutePath)
}

private fun buatBingkai(konteks: Context, pemutar: String, slug: String): Bitmap? {
    val aliran = ResolverAbyss.ambil(pemutar) ?: return null
    // Mutu terkecil dipilih supaya mengambil frame tidak menyeret berkas besar.
    val mutu = aliran.mutu.firstOrNull() ?: return null

    val pembaca = MediaMetadataRetriever()
    return try {
        pembaca.setDataSource(
            mutu.url,
            mapOf("Referer" to aliran.referer, "User-Agent" to UaBingkai),
        )
        val durasiMs = pembaca
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?: 0L

        val frame = frameTerbaik(pembaca, durasiMs) ?: return null
        val kecil = perkecil(frame)
        simpanBingkai(konteks, slug, kecil)
        kecil
    } catch (e: Exception) {
        null
    } finally {
        runCatching { pembaca.release() }
    }
}

/**
 * Satu frame di dalam rentang acak, diulang kalau hasilnya terlalu gelap atau
 * datar. Kalau semua percobaan begitu, frame terakhir tetap dipakai daripada
 * tidak punya gambar sama sekali.
 */
private fun frameTerbaik(pembaca: MediaMetadataRetriever, durasiMs: Long): Bitmap? {
    var terakhir: Bitmap? = null
    repeat(MaksPercobaan) {
        val waktuUs = waktuAcak(durasiMs) * 1000
        val frame = pembaca.getFrameAtTime(waktuUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: pembaca.getFrameAtTime(waktuUs, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: return@repeat
        terakhir = frame
        if (!terlaluDatar(frame)) return frame
    }
    return terakhir
}

/** Titik acak dalam rentang, atau 5 menit kalau durasinya tidak terbaca. */
private fun waktuAcak(durasiMs: Long): Long {
    if (durasiMs <= 0L) return 300_000L
    return (durasiMs * Random.nextDouble(PersenAwal, PersenAkhir) / 100.0).toLong()
}

/**
 * Benar kalau frame nyaris tak bervariasi: hitam, putih, atau kartu teks.
 *
 * Sampelnya jarang, cukup untuk menilai; yang dicari bukan ketepatan, cuma
 * membedakan gambar biasa dari bidang rata.
 */
private fun terlaluDatar(gambar: Bitmap): Boolean {
    val langkahX = maxOf(1, gambar.width / 24)
    val langkahY = maxOf(1, gambar.height / 14)

    var jumlah = 0L
    var total = 0L
    var totalKuadrat = 0L
    var x = 0
    while (x < gambar.width) {
        var y = 0
        while (y < gambar.height) {
            val piksel = gambar.getPixel(x, y)
            val terang = ((piksel shr 16 and 0xFF) * 299 +
                (piksel shr 8 and 0xFF) * 587 +
                (piksel and 0xFF) * 114) / 1000
            jumlah++
            total += terang
            totalKuadrat += terang.toLong() * terang
            y += langkahY
        }
        x += langkahX
    }

    if (jumlah == 0L) return true
    val rata = total.toDouble() / jumlah
    val ragam = totalKuadrat.toDouble() / jumlah - rata * rata
    return rata < 18.0 || rata > 237.0 || ragam < 12.0
}

/** Perkecil ke lebar [LebarBingkai]; gambar yang sudah kecil tidak diperbesar. */
private fun perkecil(gambar: Bitmap): Bitmap {
    if (gambar.width <= LebarBingkai) return gambar
    val tinggi = (gambar.height.toLong() * LebarBingkai / gambar.width).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(gambar, LebarBingkai, tinggi, true)
}

private fun simpanBingkai(konteks: Context, slug: String, gambar: Bitmap) {
    runCatching {
        val berkas = berkasBingkai(konteks, slug)
        berkas.parentFile?.mkdirs()
        FileOutputStream(berkas).use {
            gambar.compress(Bitmap.CompressFormat.JPEG, MutuJpeg, it)
        }
    }
}
