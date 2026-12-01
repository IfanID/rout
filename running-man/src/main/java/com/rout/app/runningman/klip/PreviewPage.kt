package com.rout.app.runningman.klip

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.terurut
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.RunningManSort
import com.rout.app.runningman.ui.SampleNotice
import com.rout.app.runningman.ui.SortTabs

/** Halaman seluruh klip: rekap, pengurutan, lalu daftarnya penuh. */
@Composable
internal fun PreviewPage(
    isi: IsiRunningMan,
    urutan: RunningManSort,
    onSortChange: (RunningManSort) -> Unit,
    onBack: () -> Unit,
    onOpenClip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val daftar = isi.klip.terurut(urutan.urutan)

    RunningManPage(modifier, backToTop = true) {
        BackRow(stringResource(R.string.rm_kembali_index), onBack)
        PageTitle(stringResource(R.string.rm_klip_judul))
        PageSub(stringResource(R.string.rm_klip_sub))

        if (daftar.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            CountPill(
                iconRes = R.drawable.ic_film,
                count = daftar.size.toString(),
                suffix = stringResource(R.string.rm_klip_jumlah),
            )
            Spacer(Modifier.height(12.dp))
            SortTabs(selected = urutan, onSelect = onSortChange)
            Spacer(Modifier.height(12.dp))
            KlipList(daftar = daftar, onOpen = { onOpenClip(it.id) })
            Spacer(Modifier.height(16.dp))
            MicroLabel(stringResource(R.string.rm_klip_akhir))
        } else {
            Spacer(Modifier.height(16.dp))
            EmptyNote(stringResource(R.string.rm_klip_kosong))
        }

        SampleNotice()
    }
}
