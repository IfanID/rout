package com.rout.app.runningman.viu

import com.rout.app.data.runningman.viu.AliranViu
import com.rout.app.player.MutuMedia
import com.rout.app.player.SubtitleMedia
import com.rout.app.player.SumberMedia

/**
 * Pemetaan aliran Viu jadi bahan pemutar bersama.
 *
 * [terjemahan] diisi track hasil terjemahan EN ke ID saat Viu belum punya
 * subtitle Indo resmi. Isinya disisipkan paling akhir supaya muncul di bawah
 * pada panel "Bahasa subtitle", dan tidak ditandai bawaan supaya tidak
 * menggantikan pilihan pemakai.
 */
fun AliranViu.keSumberMedia(terjemahan: SubtitleMedia? = null): SumberMedia = SumberMedia(
    mutu = mutu.map { MutuMedia(label = it.label, url = it.url) },
    referer = referer,
    subtitle = listOfNotNull(terjemahan),
    // Subtitle Viu menempel di HLS dan bahasa Inggris yang bertanda default;
    // Indonesia dipilih lebih dulu supaya penonton di sini tidak perlu menggantinya.
    bahasaSubtitleUtama = "id",
)
