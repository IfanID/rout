package com.rout.app.runningman.klip

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.MediaPlaceholder
import com.rout.app.runningman.ui.MetaItem
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SampleNotice
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.bukaTautan
import com.rout.app.runningman.ui.durasi
import com.rout.app.runningman.ui.tanggalPendek

// Jumlah klip lain di kaki halaman. Cukup untuk mengajak menjelajah tanpa
// mengubah halaman satu klip menjadi daftar arsip kedua.
private const val JumlahKlipLain = 5

/** Halaman satu klip: keterangan, pemutar, pembuka SBS, dan klip lain. */
@Composable
internal fun ClipPage(
    isi: IsiRunningMan,
    id: String,
    onBack: () -> Unit,
    onOpenClip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val klip = isi.klip.firstOrNull { it.id == id }

    RunningManPage(modifier) {
        BackRow(stringResource(R.string.rm_kembali_preview), onBack)

        if (klip == null) {
            PageTitle(stringResource(R.string.rm_klip_judul))
            Spacer(Modifier.height(16.dp))
            EmptyNote(stringResource(R.string.rm_klip_kosong))
            SampleNotice()
            return@RunningManPage
        }

        PageTitle(klip.judul)

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MetaItem(R.drawable.ic_tv, stringResource(R.string.rm_episode, klip.nomorEpisode))
            Spacer(Modifier.width(20.dp))
            MetaItem(R.drawable.ic_clock, durasi(klip.detik))
        }
        Spacer(Modifier.height(8.dp))
        MetaItem(R.drawable.ic_calendar, tanggalPendek(klip.tanggal))

        Spacer(Modifier.height(24.dp))
        // Klip belum bisa diputar di dalam Rout. Kotak 16:9 menyebut keadaannya
        // apa adanya, bukan menampilkan gambar yang seolah sedang memutar.
        MediaPlaceholder(
            label = stringResource(R.string.rm_tonton_pemutar),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
        )

        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            text = stringResource(R.string.rm_buka_sbs),
            onClick = { bukaTautan(context, isi.acara.tautanProgram) },
            iconRes = R.drawable.ic_external_link,
            iconAtEnd = true,
        )

        val lain = isi.klip
            .filter { it.id != klip.id }
            .sortedByDescending { it.tanggal }
            .take(JumlahKlipLain)

        if (lain.isNotEmpty()) {
            SectionHeading(stringResource(R.string.rm_klip_lain))
            KlipList(daftar = lain, onOpen = { onOpenClip(it.id) })
        }

        SampleNotice()
    }
}
