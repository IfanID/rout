package com.rout.app.runningman.episode

import com.rout.app.data.runningman.abyss.AliranAbyss
import com.rout.app.player.MutuMedia
import com.rout.app.player.SumberMedia
import com.rout.app.player.SubtitleMedia

/** Pemetaan aliran abyss jadi bahan pemutar bersama. */
fun AliranAbyss.keSumberMedia(): SumberMedia = SumberMedia(
    // Abyss mengirim satu berkas MP4 per mutu, bukan aliran bersegmen, jadi
    // ukuran berkasnya ikut diserahkan: pemutar memakainya untuk mengenali
    // bahwa sumber ini tidak punya playlist dan tidak ikut disimpan ke disk.
    mutu = mutu.map { MutuMedia(label = it.label, url = it.url, ukuran = it.ukuran) },
    referer = referer,
    subtitle = subtitle.map { SubtitleMedia(bahasa = it.bahasa, url = it.url) },
)
