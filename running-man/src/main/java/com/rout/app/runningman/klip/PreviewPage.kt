package com.rout.app.runningman.klip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.data.runningman.model.Klip
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManListPage
import com.rout.app.runningman.ui.RunningManSort
import com.rout.app.runningman.ui.SortTabs

/** Ukuran satu halaman arsip, sama dengan halaman klip di web. */
private const val UkuranHalaman = 100

/**
 * Halaman seluruh klip: rekap, pengurutan, lalu daftarnya penuh.
 *
 * Daftarnya dimuat bertahap saat digulir, jadi halaman ini memakai
 * [RunningManListPage] dengan `LazyColumn` alih-alih kerangka halaman biasa.
 * Angka satu halaman disamakan dengan web supaya perpindahan halaman terasa
 * sama di kedua tempat.
 */
@Composable
internal fun PreviewPage(
    repositori: KlipRepositori,
    urutan: RunningManSort,
    onSortChange: (RunningManSort) -> Unit,
    onBack: () -> Unit,
    onOpenClip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // Ganti urutan berarti daftarnya diulang dari awal, bukan ditambahkan ke
    // urutan yang baru. Karena itu keadaannya diingat menurut urutannya.
    var daftar by remember(urutan) { mutableStateOf(emptyList<Klip>()) }
    var memuat by remember(urutan) { mutableStateOf(true) }
    var adaLagi by remember(urutan) { mutableStateOf(true) }
    var halaman by remember(urutan) { mutableIntStateOf(0) }

    LaunchedEffect(urutan, halaman) {
        // Halaman pertama dipakai setelah urutannya berganti, jadi gulirnya
        // dikembalikan ke atas sebelum isinya diganti.
        if (halaman == 0) listState.scrollToItem(0)

        memuat = true
        val hasil = repositori.muat(urutan.urutan, halaman * UkuranHalaman, UkuranHalaman)
        daftar = if (halaman == 0) hasil else daftar + hasil
        // Halaman yang tidak penuh menandakan arsipnya sudah habis.
        adaLagi = hasil.size == UkuranHalaman
        memuat = false
    }

    RunningManListPage(
        state = listState,
        modifier = modifier,
        backToTop = daftar.isNotEmpty(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "kepala") {
            Column {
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
                }
                Spacer(Modifier.height(12.dp))
                SortTabs(selected = urutan, onSelect = onSortChange)
                Spacer(Modifier.height(4.dp))
            }
        }

        if (daftar.isEmpty() && !memuat) {
            item(key = "kosong") { EmptyNote(stringResource(R.string.rm_klip_kosong)) }
        }

        items(daftar, key = { it.id }) { klip ->
            BarisKlip(klip = klip, onClick = { onOpenClip(klip.id) })
        }

        item(key = "kaki") {
            KakiKlip(
                adaKlip = daftar.isNotEmpty(),
                memuat = memuat,
                adaLagi = adaLagi,
                onMuatLagi = { halaman++ },
            )
        }
    }
}

/**
 * Kaki daftar: pemicu pemuatan berikutnya sekaligus penandanya.
 *
 * Pemicunya diletakkan di sini, bukan di pengintai gulir terpisah, supaya hanya
 * berjalan saat kaki ini benar-benar masuk layar. Setelah baris baru bertambah,
 * kakinya terdorong keluar layar dan picunya berhenti; menggulir sampai ujung
 * lagi yang menyalakannya kembali. Ketika arsipnya sudah habis, yang tampil
 * kalimat akhir, bukan pemicu.
 */
@Composable
private fun KakiKlip(
    adaKlip: Boolean,
    memuat: Boolean,
    adaLagi: Boolean,
    onMuatLagi: () -> Unit,
) {
    if (!adaKlip) return

    if (!adaLagi) {
        Spacer(Modifier.height(16.dp))
        // Diumumkan pembaca layar saat berubah, sama seperti status pemuatan di
        // halaman web: keadaan daftar yang berubah perlu terdengar, bukan cuma
        // terlihat.
        MicroLabel(
            text = stringResource(R.string.rm_klip_akhir),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        return
    }

    if (!memuat) LaunchedEffect(Unit) { onMuatLagi() }
    Spacer(Modifier.height(16.dp))
    MicroLabel(
        text = stringResource(R.string.rm_klip_memuat_lagi),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
