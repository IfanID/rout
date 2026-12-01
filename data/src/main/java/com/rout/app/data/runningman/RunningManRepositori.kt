package com.rout.app.data.runningman

import android.content.Context
import com.rout.app.data.basisdata.basisDataBersama
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.Jadwal

/**
 * Satu-satunya jalan layar mengambil isi Running Man.
 *
 * Layar hanya mengenal antarmuka ini, bukan basis data maupun jaringannya.
 * Karena itu isinya bisa diganti dari contoh ke jaringan tanpa menyentuh satu
 * pun berkas layar, dan halaman Running Man serta halaman Cari membaca katalog
 * yang sama.
 *
 * Satu contoh repositori dipakai bersama seluruh aplikasi. Kalau tiap layar
 * membuat contohnya sendiri, dua layar bisa menampilkan isi yang berbeda dan
 * sumbernya diunduh berkali-kali.
 */
interface RunningManRepositori {

    /**
     * Membaca seluruh isi yang dibutuhkan halaman Running Man.
     *
     * Membaca dari basis data saja, tanpa menyentuh jaringan: jadwal tayang
     * yang tersimpan sudah cukup untuk menampilkan beranda, dan membiarkannya
     * menunggu SBS membuat halaman ini terasa lambat setiap aplikasi dibuka.
     */
    suspend fun muat(): IsiRunningMan

    /**
     * Salinan isi terakhir yang sudah dibaca, tanpa menyentuh basis data.
     * Dipakai layar sebagai nilai awal supaya kunjungan berikutnya tidak
     * menyusun kerangka lebih dulu; `null` berarti belum ada hasil pembacaan.
     */
    fun salinanTerakhir(): IsiRunningMan?

    /**
     * Mengunduh jadwal tayang terbaru dari SBS, menyimpannya, lalu mengembalikan
     * jadwal berikutnya yang sudah dihitung.
     *
     * Dipanggil di belakang oleh pemasang pengingat, yang memang butuh jam
     * tayang yang paling baru.
     */
    suspend fun segarkanJadwal(): Jadwal
}

/** Perakitan di satu tempat, jadi pemanggil tidak perlu tahu kelas isinya. */
fun buatRunningManRepositori(konteks: Context): RunningManRepositori =
    RunningManLokal(basisDataBersama(konteks).runningManDao())
