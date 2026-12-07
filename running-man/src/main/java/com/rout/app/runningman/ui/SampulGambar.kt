package com.rout.app.runningman.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.model.Anggota
import com.rout.app.runningman.R
import com.rout.app.runningman.episode.EpisodeThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

// Cache memori sederhana, tanpa pustaka gambar: yang perlu disimpan cuma satu
// gambar per baris yang sedang terlihat. Ukurannya dikecilkan saat dibaca, jadi
// batas 8 MB ini tidak akan penuh walau seluruh daftar pernah digulir.
private val SampulCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

/**
 * Sampul episode dari jaringan, dengan [referer] yang diminta pemilik gambarnya.
 *
 * Selama gambarnya belum turun atau gagal, yang tampil kotak bernomor yang sama
 * dengan daftar episode Running Man, jadi barisnya tidak pernah kosong dan
 * tingginya tidak berubah saat gambar selesai dimuat.
 *
 * [tampilNomor] diteruskan ke kotak pengganti; dimatikan kalau pemanggil sudah
 * menampilkan nomornya sendiri. [tandaR] diteruskan juga, dan mengganti ikon
 * putarnya dengan mark play berhuruf R.
 *
 * [cadanganPemutar] diisi alamat pemutar abyss. Kalau [alamat] kosong atau gagal
 * turun, satu bingkai diambil dari videonya sendiri sebelum jatuh ke kotak
 * pengganti. Viu membiarkannya kosong, jadi jalur bingkai video tidak dipakai.
 */
@Composable
internal fun SampulJaringan(
    nomor: Int,
    alamat: String,
    referer: String,
    modifier: Modifier = Modifier,
    tampilNomor: Boolean = true,
    tandaR: Boolean = false,
    cadanganPemutar: String? = null,
) {
    val konteks = LocalContext.current
    val gambar by produceState<Bitmap?>(null, alamat, referer, cadanganPemutar) {
        value = muatSampul(alamat, referer)
            ?: cadanganPemutar?.let { muatBingkaiVideo(konteks, it) }
    }

    val isi = gambar
    if (isi == null) {
        EpisodeThumb(nomor, modifier, tampilNomor, tandaR)
        return
    }

    val colors = MaterialTheme.colorScheme

    Image(
        bitmap = isi.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .width(SampulLebar)
            .aspectRatio(16f / 9f)
            .clip(SampulBentuk)
            .background(colors.surfaceContainerHigh)
            .border(1.dp, colors.outlineVariant, SampulBentuk),
    )
}

/**
 * Foto anggota bulat, dimuat dari jaringan menurut [Anggota.foto].
 *
 * Selama gambarnya belum turun atau gagal, yang tampil mark huruf pertama
 * nama, jadi barisnya tidak pernah kosong dan tingginya tidak berubah.
 * Potongannya dibias ke atas seperti `object-position: center 25%` di
 * halaman web, supaya wajah tidak terpotong di dagu.
 */
@Composable
internal fun FotoAnggota(anggota: Anggota, modifier: Modifier = Modifier, ukuran: Dp = 56.dp) {
    val lokal = fotoLokal(anggota.kunci)
    if (lokal != null) {
        Image(
            painter = painterResource(lokal),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(ukuran)
                .clip(CircleShape),
        )
        return
    }

    val alamat = anggota.foto ?: ""
    val gambar by produceState<Bitmap?>(null, alamat) {
        value = muatSampul(alamat, "")
    }

    val isi = gambar
    if (isi == null) {
        PhotoMark(initial = anggota.latin.take(1), size = ukuran, modifier = modifier)
        return
    }

    Image(
        bitmap = isi.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0f, -0.5f),
        modifier = modifier
            .size(ukuran)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

/**
 * Dua anggota yang fotonya cuma ada di repo rout-web dan tidak punya alamat
 * publik, jadi berkasnya ikut dibundel. Sisanya null dan dimuat dari jaringan.
 */
private fun fotoLokal(kunci: String): Int? = when (kunci) {
    "gary" -> R.drawable.gary
    "songjoongki" -> R.drawable.song_joong_ki
    else -> null
}

/** Satu sampul dari jaringan, atau null kalau gagal di tahap mana pun. */
internal suspend fun muatSampul(alamat: String, referer: String): Bitmap? =
    withContext(Dispatchers.IO) {
        if (alamat.isBlank()) return@withContext null
        SampulCache.get(alamat)?.let { return@withContext it }

        try {
            val sambungan = URL(alamat).openConnection() as HttpURLConnection
            try {
                sambungan.connectTimeout = 10_000
                sambungan.readTimeout = 15_000
                // Viu dan abyss memutuskan berdasarkan perujuk pemanggilnya;
                // tanpa header ini gambarnya ditolak.
                sambungan.setRequestProperty("Referer", referer)
                sambungan.setRequestProperty("User-Agent", UaSampul)
                if (sambungan.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

                val bytes = sambungan.inputStream.use { it.readBytes() }
                val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, ukuran)

                ukuran.inSampleSize = sampel(ukuran.outWidth, ukuran.outHeight)
                ukuran.inJustDecodeBounds = false
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, ukuran)
                    ?.also { SampulCache.put(alamat, it) }
            } finally {
                sambungan.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

/** Menurunkan resolusi: sampul aslinya jauh lebih besar dari kotak 96 dp. */
private fun sampel(lebar: Int, tinggi: Int): Int {
    var ambil = 1
    while (lebar / ambil > 480 || tinggi / ambil > 480) ambil *= 2
    return ambil
}

private const val UaSampul =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
