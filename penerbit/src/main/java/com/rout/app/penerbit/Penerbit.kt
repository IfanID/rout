package com.rout.app.penerbit

import com.rout.app.data.runningman.abyss.IsiFolder
import com.rout.app.data.runningman.abyss.SumberAbyss
import com.rout.app.data.runningman.model.Episode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import kotlin.system.exitProcess

/**
 * Penerbit episodes.json untuk aplikasi Rout.
 *
 * Alat ini memegang kunci abyss dan jalan di JVM, jadi APK yang disebar tidak
 * perlu memuat kunci sama sekali. Keluarannya satu berkas JSON berisi seluruh
 * episode Running Man yang siap diputar, dan aplikasi tinggal mengunduhnya.
 *
 * Kuncinya dibaca dari environment `ABYSS_API_KEY`. Tujuan berkasnya diambil
 * dari argumen pertama, default `episodes.json` di direktori kerja.
 */
fun main(args: Array<String>) {
    val kunci = System.getenv("ABYSS_API_KEY")?.trim().orEmpty()
    if (kunci.isEmpty()) {
        System.err.println("ABYSS_API_KEY belum diisi")
        exitProcess(1)
    }

    val tujuan = File(args.firstOrNull() ?: "episodes.json")

    val induk = SumberAbyss.cariInduk(kunci)
    if (induk == null) {
        System.err.println("Folder Running Man tidak ada di akun abyss")
        exitProcess(2)
    }

    val folder = SumberAbyss.daftarFolder(kunci, induk)
    if (folder == null) {
        System.err.println("Daftar folder abyss tidak bisa diunduh")
        exitProcess(3)
    }

    // Folder kosong atau yang gagal dibuka dilewati tanpa membatalkan seluruh
    // penerbitan: satu folder bermasalah bukan alasan berkasnya jadi kosong.
    // Episode itu akan ikut lagi pada penerbitan berikutnya.
    val episode = mutableListOf<Episode>()
    var gagal = 0
    for (satu in folder.sortedBy { it.nomor }) {
        when (val isi = SumberAbyss.isiFolder(kunci, satu)) {
            is IsiFolder.Siap -> episode += isi.episode
            IsiFolder.Kosong -> Unit
            IsiFolder.Gagal -> {
                gagal++
                System.err.println("Folder episode ${satu.nomor} gagal dibuka")
            }
        }
    }

    tujuan.parentFile?.mkdirs()
    tujuan.writeText(susun(episode))

    println("Ditulis ${episode.size} episode ke ${tujuan.absolutePath} (gagal: $gagal)")
}

/** Bentuk keluarannya: satu objek berisi waktu terbit dan larik episode. */
private fun susun(episode: List<Episode>): String {
    val larik = JSONArray()
    for (e in episode.sortedBy { it.nomor }) {
        larik.put(
            JSONObject()
                .put("nomor", e.nomor)
                .put("tanggal", e.tanggal.toString())
                .put("ukuranMb", e.ukuranMb)
                .put("resolusi", JSONArray(e.resolusi))
                .put("pemutar", e.pemutar)
                .put("adaSubtitle", e.adaSubtitle),
        )
    }

    return JSONObject()
        .put("dibuat", Instant.now().toString())
        .put("episode", larik)
        .toString(2)
}
