package com.rout.app.data.runningman.sbs.acara

import com.rout.app.data.runningman.model.Anggota

/**
 * Keterangan tetap tentang acara: hal-hal yang tidak bergerak mingguan dan
 * tidak perlu diunduh.
 *
 * Jadwal, episode, dan klip tidak ada di sini karena isinya bergerak dan
 * sumbernya jaringan. Yang tinggal di sini adalah identitas acara, tautan
 * keluarnya, dan daftar anggotanya.
 */
internal object KeteranganAcara {

    /** Tahun acara mulai mengudara. */
    const val SEJAK = "2010"

    /** Jaringan penyiarnya. */
    const val JARINGAN = "SBS"

    /**
     * Id video tayangan langsung. Diganti kalau siarannya berpindah; parameter
     * bagikan pada tautannya tidak disimpan karena pemutar hanya butuh id-nya.
     */
    const val ID_LIVE = "d8OvbUAxaec"

    const val TAUTAN_LIVE = "https://www.youtube.com/live/$ID_LIVE"

    /** Halaman acara di jaringan penyiarnya, tempat episode dan klipnya berada. */
    const val TAUTAN_PROGRAM = "https://m.programs.sbs.co.kr/enter/runningman/main"

    val anggota: List<Anggota> = listOf(
        Anggota(
            kunci = "jaesuk",
            latin = "Yoo Jae-suk",
            hangul = "유재석",
            aktif = true,
            keluar = null,
            karier = listOf(
                "1991 · Debut sebagai komedian",
                "2007 · Memulai acara varietas mingguan",
                "2010 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "jongkook",
            latin = "Kim Jong-kook",
            hangul = "김종국",
            aktif = true,
            keluar = null,
            karier = listOf(
                "1995 · Debut sebagai penyanyi",
                "2010 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "haha",
            latin = "Haha",
            hangul = "하하",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2001 · Debut sebagai penyanyi",
                "2010 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "jihyo",
            latin = "Song Ji-hyo",
            hangul = "송지효",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2001 · Debut sebagai model",
                "2010 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "sukjin",
            latin = "Ji Suk-jin",
            hangul = "지석진",
            aktif = true,
            keluar = null,
            karier = listOf(
                "1992 · Debut sebagai komedian",
                "2010 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "sechan",
            latin = "Yang Se-chan",
            hangul = "양세찬",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2005 · Debut sebagai komedian",
                "2017 - Sekarang · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "kwangsoo",
            latin = "Lee Kwang-soo",
            hangul = "이광수",
            aktif = false,
            keluar = "2021-06-13",
            karier = listOf(
                "2007 · Debut sebagai model",
                "2010 - 2021 · Anggota tetap",
            ),
        ),
        Anggota(
            kunci = "somin",
            latin = "Jeon So-min",
            hangul = "전소민",
            aktif = false,
            keluar = "2023-11-05",
            karier = listOf(
                "2013 · Debut sebagai aktris",
                "2017 - 2023 · Anggota tetap",
            ),
        ),
    )
}
