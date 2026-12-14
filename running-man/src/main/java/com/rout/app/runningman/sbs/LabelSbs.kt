package com.rout.app.runningman.sbs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rout.app.data.runningman.sbs.vod.EpisodeSbs
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.nomorTiga

/**
 * Tulisan penanda satu episode Arsip SBS untuk dibaca pemakai.
 *
 * Episode biasa ditulis nomornya tiga digit ("Episode 001"). Episode khusus
 * ditulis "Spesial" tanpa nomor, karena SBS memakai ulang nomor kecil untuk
 * episode khusus: nomor 1 dipakai episode 2010 dan episode khusus 2022. Kalau
 * nomornya tetap ditulis, satu nomor menunjuk dua episode yang berbeda dan
 * pencarian nomor memunculkan baris yang tidak dimaksud.
 */
@Composable
internal fun labelSbs(episode: EpisodeSbs): String =
    if (episode.spesial) {
        stringResource(R.string.rm_sbs_spesial)
    } else {
        stringResource(R.string.rm_episode, nomorTiga(episode.nomor))
    }

/** Bentuk pendek penanda episode untuk slot sempit: "001" atau "Spesial". */
@Composable
internal fun nomorSbs(episode: EpisodeSbs): String =
    if (episode.spesial) stringResource(R.string.rm_sbs_spesial) else nomorTiga(episode.nomor)

/** Nama episode untuk TalkBack di baris daftar. */
@Composable
internal fun bukaLabelSbs(episode: EpisodeSbs): String =
    if (episode.spesial) {
        stringResource(R.string.rm_sbs_buka_spesial)
    } else {
        stringResource(R.string.rm_sbs_buka_episode, nomorTiga(episode.nomor))
    }
