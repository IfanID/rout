package com.rout.app.runningman.klip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.data.runningman.model.Klip
import com.rout.app.runningman.R
import com.rout.app.runningman.ui.BackRow
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.MetaItem
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.SecondaryButton
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.bukaTautan
import com.rout.app.runningman.ui.durasi
import com.rout.app.runningman.ui.nomorTiga
import com.rout.app.runningman.ui.tanggalPendek

// Jumlah klip lain di kaki halaman. Cukup untuk mengajak menjelajah tanpa
// mengubah halaman satu klip menjadi daftar arsip kedua.
private const val JumlahKlipLain = 5

private val BentukPemutar = RoundedCornerShape(12.dp)

/** Halaman satu klip: pemutar, keterangan, pembuka SBS, dan klip lain. */
@Composable
internal fun ClipPage(
    repositori: KlipRepositori,
    id: String,
    onBack: () -> Unit,
    onOpenClip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Klipnya dibaca dari simpanan menurut id, bukan dititipkan dari daftar:
    // daftarnya bisa datang dari urutan mana pun, dan simpanan tetap ada walau
    // halaman ini dibuka lagi setelah proses aplikasi mati.
    var selesaiMembaca by remember(id) { mutableStateOf(false) }
    val klip by produceState<Klip?>(initialValue = null, repositori, id) {
        value = repositori.klip(id)
        selesaiMembaca = true
    }

    // Klip lain diambil dari yang terbaru, cukup beberapa baris sebagai
    // lanjutan membaca. Satu baris cadangan ditambahkan supaya klip yang sedang
    // dibuka bisa disingkirkan tanpa mengurangi jumlahnya.
    val lain by produceState(initialValue = emptyList<Klip>(), repositori, id) {
        value = repositori.tersimpan(JumlahKlipLain + 1)
            .filter { it.id != id }
            .take(JumlahKlipLain)
    }

    RunningManPage(
        modifier = modifier,
        tetap = {
            BackRow(stringResource(R.string.rm_kembali_preview), onBack)

            // Judul cadangan dipakai selama klipnya belum selesai dibaca. Idnya
            // sudah ada, jadi pemutarnya tetap bisa disiapkan lebih dulu.
            PageTitle(klip?.judul ?: stringResource(R.string.rm_klip_judul))

            val satu = klip
            if (satu != null) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Nomornya tidak selalu ada: klip lama dari 2010 belum punya
                    // nomor episode di SBS, jadi barisnya ditampilkan tanpa
                    // bagian itu.
                    satu.nomorEpisode?.let { nomor ->
                        MetaItem(R.drawable.ic_tv, stringResource(R.string.rm_episode, nomorTiga(nomor)))
                        Spacer(Modifier.width(20.dp))
                    }
                    MetaItem(R.drawable.ic_clock, durasi(satu.detik))
                }
                satu.tanggal?.let { tanggal ->
                    Spacer(Modifier.height(8.dp))
                    MetaItem(R.drawable.ic_calendar, tanggalPendek(tanggal))
                }
            }

            Spacer(Modifier.height(24.dp))
            // Pemutar duduk di bagian tetap, di luar area bergulir: bar kemajuan
            // pemutar SBS memakai `touch-action: none`, dan larangan itu tidak
            // dihormati gulir Compose, sehingga geseran bar bisa direbut gulir
            // halaman. Alasannya sama dengan pemutar abyss di halaman menonton.
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val rasio = 16f / 9f
                val tinggi = minOf(maxWidth / rasio, maxHeight)
                // Bentuknya dipisah dari pemutarnya: sudut membulat Compose
                // dipasang lewat lapisan gambar, dan lapisan itu membuat video
                // WebView tidak tergambar di Android (suaranya jalan, gambarnya
                // hitam). Jadi yang membulat cuma latarnya, pemutarnya dibiarkan
                // polos di atasnya.
                Box(
                    modifier = Modifier
                        .width(tinggi * rasio)
                        .height(tinggi),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(BentukPemutar)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    )
                    KlipPlayer(
                        repositori = repositori,
                        id = id,
                        poster = klip?.gambar,
                        judul = klip?.judul ?: stringResource(R.string.rm_klip_judul),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        },
    ) {
        val satu = klip
        if (satu == null) {
            EmptyNote(
                stringResource(
                    if (selesaiMembaca) R.string.rm_klip_tak_ada else R.string.rm_klip_memuat,
                ),
            )
        } else {
            SecondaryButton(
                text = stringResource(R.string.rm_buka_sbs),
                onClick = { bukaTautan(context, TautanKlip.halaman(id)) },
                iconRes = R.drawable.ic_external_link,
                iconAtEnd = true,
            )

            if (lain.isNotEmpty()) {
                SectionHeading(stringResource(R.string.rm_klip_lain))
                KlipList(daftar = lain, onOpen = { onOpenClip(it.id) })
            }
        }
    }
}
