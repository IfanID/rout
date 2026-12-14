package com.rout.app.data.runningman.sbs.vod

/**
 * Perujuk permintaan berkas dan sampul SBS.
 *
 * CDN SBS sendiri tidak menuntut perujuk tertentu, tetapi nilai yang wajar lebih
 * aman daripada header perujuk kosong. Nilainya sama dengan asal alamat putar,
 * dan pemuat sampul di modul layar memakainya juga.
 */
const val RefererSbs = "https://apis.sbs.co.kr"

/**
 * Halaman daftar VOD resmi Running Man di situs SBS.
 *
 * Dipakai sebagai jalan keluar saat aliran berkasnya tidak bisa diputar di
 * dalam Rout: pemakainya bisa menonton episode yang sama lewat halaman SBS.
 */
const val HalamanSbs = "https://programs.sbs.co.kr/enter/runningman/vod"

/**
 * Kontrak alamat dan identitas SBS yang dipakai arsip video asli.
 *
 * Semua angkanya hasil pembongkaran aplikasi resmi SBS lalu diverifikasi
 * langsung ke servernya. Kalau SBS mengubah bentuk alamatnya, berkas ini
 * satu-satunya tempat yang perlu disesuaikan.
 */
internal object SbsVod {

    /** Kode program Running Man di sistem SBS (`pgm_id`), tanpa awalan kanal. */
    const val PROGRAM = "00000330171"

    /**
     * Batas jumlah episode yang diminta sekaligus.
     *
     * Arsip Running Man sekarang sekitar 820 episode, jadi satu permintaan sudah
     * memuat seluruhnya. Angkanya dinaikkan kalau suatu saat arsipnya melewatinya;
     * yang terjadi saat itu cuma daftarnya terpotong di ujung lama.
     */
    const val BATAS_DAFTAR = 1000

    /**
     * Agen pengguna permintaan daftar dan detail. Pemutar video punya agen
     * penggunanya sendiri milik paket pemutar Rout, jadi nilai ini tidak dipakai
     * untuk aliran putar.
     */
    const val AGEN_PENGGUNA = "Rout/0.0.1"

    /**
     * Seluruh arsip Running Man dari endpoint yang dipakai aplikasi resmi SBS.
     *
     * Bentuknya beda dari endpoint `media_sub` yang dipakai sebelumnya: yang ini
     * satu permintaan untuk seluruh arsip, bukan satu permintaan per tahun, dan
     * tiap barisnya menyebut nomor episode resminya sekaligus penanda episode
     * khusus (`division`).
     */
    fun alamatDaftar(): String =
        "https://static.apis.sbs.co.kr/play-api/1.0/sbs_vodalllist" +
            "?programid=$PROGRAM&sort=new&offset=0&limit=$BATAS_DAFTAR"

    /**
     * Detail satu episode beserta aliran putarnya.
     *
     * [rscuse] memilih mutu: [RSCUSE_720] meminta 720p dan [RSCUSE_480] meminta
     * 480p. Kalau episodenya tidak punya mutu itu, SBS menjawab mutu lain yang
     * ada, jadi parameternya aman. Episode yang baru tayang menjawab 1080p
     * untuk kedua permintaan; entri gandanya dibuang saat mutunya digabung.
     */
    fun alamatPutar(mdaId: String, rscuse: String): String =
        "$RefererSbs/play-api/1.0/sbs_vodall/$mdaId?ssl=Y&platform=pcweb&rscuse=$rscuse"

    /** Kode permintaan mutu 720p, yang jadi pilihan utama pemutar. */
    const val RSCUSE_720 = "05"

    /** Kode permintaan mutu 480p, cadangan saat sambungannya lambat. */
    const val RSCUSE_480 = "02"

    /** Mutu yang diminta pemutar, urut dari yang paling tajam. */
    val MUTU = listOf(RSCUSE_720, RSCUSE_480)
}
