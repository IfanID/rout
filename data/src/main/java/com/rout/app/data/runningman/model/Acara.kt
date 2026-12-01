package com.rout.app.data.runningman.model

/**
 * Keterangan tetap tentang acara, bukan isi salah satu halamannya: asal
 * jaringan, tahun mulai, jumlah episode, dan tautan keluarnya.
 */
data class Acara(
    val sejak: String,
    val jaringan: String,
    val episodeTercetak: Int,
    val idLive: String,
    val tautanLive: String,
    val tautanProgram: String,
)
