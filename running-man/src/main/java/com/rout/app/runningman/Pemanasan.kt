package com.rout.app.runningman

import com.rout.app.runningman.ui.durasi
import com.rout.app.runningman.ui.tanggalPanjang
import com.rout.app.runningman.ui.tanggalPendek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Menyiapkan mesin tanggal dan zona Running Man sebelum tabnya dibuka.
 *
 * Pemakaian pertama `java.time` dan nama bulan Bahasa Indonesia memuat kelas
 * yang belum pernah dipakai, data lokalitas, dan data zona waktu sekaligus, dan
 * di HP pemuatan itu memakan ratusan milidetik. Kalau pemakaian pertamanya
 * jatuh saat tab Running Man ditekan, ongkos itu memotong frame animasi
 * perpindahan tabnya.
 *
 * Pemanggilnya menjalankan ini di luar thread utama, jadi tidak ada frame yang
 * menunggu. Hasilnya memang tidak dipakai; yang perlu cuma kelas dan datanya
 * sudah siap lebih dulu, jadi tanggal contohnya bebas.
 */
fun panaskanRunningMan() {
    val contoh = LocalDate.of(2026, 1, 1)
    tanggalPanjang(contoh)
    tanggalPendek(contoh)
    durasi(0)

    val zonaSeoul = ZoneId.of("Asia/Seoul")
    val tayang = ZonedDateTime.of(contoh, LocalTime.NOON, zonaSeoul)
    Duration.between(ZonedDateTime.now(zonaSeoul), tayang)
}
