package com.rout.app.runningman.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.data.runningman.klip.KlipRepositori
import com.rout.app.data.runningman.model.IsiRunningMan
import com.rout.app.data.runningman.model.Jadwal
import com.rout.app.data.runningman.model.Klip
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import com.rout.app.runningman.R
import com.rout.app.runningman.klip.KlipList
import com.rout.app.runningman.ui.CountPill
import com.rout.app.runningman.ui.EmptyNote
import com.rout.app.runningman.ui.IsiMemuat
import com.rout.app.runningman.ui.KerangkaSkeleton
import com.rout.app.runningman.ui.MetaItem
import com.rout.app.runningman.ui.MicroLabel
import com.rout.app.runningman.ui.PageSub
import com.rout.app.runningman.ui.PageTitle
import com.rout.app.runningman.ui.PillButton
import com.rout.app.runningman.ui.RunningManPage
import com.rout.app.runningman.ui.RunningManSort
import com.rout.app.runningman.ui.SectionHeading
import com.rout.app.runningman.ui.SkeletonBaris
import com.rout.app.runningman.ui.SortTabs
import com.rout.app.runningman.ui.nomorTiga
import com.rout.app.runningman.ui.tanggalPanjang

// Jam tayang disimpan dalam waktu Korea; pembanding hitung mundur memakai zona
// yang sama supaya selisihnya benar walau perangkat berada di WIB.
private val ZonaSeoul = ZoneId.of("Asia/Seoul")

// Kotak daftar klip di beranda dibatasi tiga baris lebih sedikit, supaya
// bagian live tidak terdorong jauh ke bawah.
private val TinggiKlipBeranda = 320.dp

// Berapa klip terbaru yang dimuat beranda. Lebih banyak dari yang muat di
// kotaknya, jadi menggulir kotaknya tidak langsung kehabisan isi.
private const val JumlahKlipBeranda = 20

/** Beranda Running Man: jadwal tayang, pintasan, klip terbaru, dan live. */
@Composable
internal fun IndexPage(
    isi: IsiRunningMan,
    repositoriKlip: KlipRepositori,
    urutan: RunningManSort,
    onSortChange: (RunningManSort) -> Unit,
    onOpenDetail: () -> Unit,
    onOpenEpisode: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenClip: (String) -> Unit,
    onOpenViu: () -> Unit,
    onOpenSbs: () -> Unit,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Klipnya datang dari arsip SBS, jadi bagian ini punya keadaannya sendiri:
    // bagian lain beranda tetap tampil walau arsipnya belum turun atau gagal.
    val daftarKlip by produceState<List<Klip>?>(initialValue = null, repositoriKlip, urutan) {
        value = repositoriKlip.muat(urutan.urutan, offset = 0, batas = JumlahKlipBeranda)
    }

    RunningManPage(modifier) {
        PageTitle(stringResource(R.string.rm_judul))
        PageSub(stringResource(R.string.rm_sub), iconRes = R.drawable.ic_tv)

        Spacer(Modifier.height(24.dp))
        TayangCard(
            jadwal = isi.jadwal,
            pengingatAktif = pengingatAktif,
            onTogglePengingat = onTogglePengingat,
        )

        Spacer(Modifier.height(12.dp))
        CountPill(
            iconRes = R.drawable.ic_history,
            count = isi.acara.episodeTercetak.toString(),
            suffix = stringResource(R.string.rm_rekap_sudah, isi.acara.sejak),
        )

        Spacer(Modifier.height(16.dp))
        PintasanCard(
            iconRes = R.drawable.ic_book_open,
            judul = stringResource(R.string.rm_jalan_info_judul),
            keterangan = stringResource(R.string.rm_jalan_info_keterangan),
            onClick = onOpenDetail,
        )

        SectionHeading(stringResource(R.string.rm_bagian_daftar_episode))
        // Tiga sumber episode dijejajarkan sebagai pilihan yang setara, bukan
        // daftar panjang. Tingginya disamakan supaya kartu yang isinya lebih
        // pendek tidak terlihat setengah jadi di sebelah kartu yang lebih tinggi.
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KategoriCard(
                iconRes = R.drawable.ic_list_video,
                judul = stringResource(R.string.rm_jalan_arsip_judul),
                keterangan = stringResource(R.string.rm_jalan_sub_indo_keterangan),
                onClick = onOpenEpisode,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            KategoriCard(
                iconRes = R.drawable.ic_tv,
                judul = stringResource(R.string.rm_jalan_viu_judul),
                keterangan = stringResource(R.string.rm_jalan_viu_keterangan),
                onClick = onOpenViu,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            KategoriCard(
                iconRes = R.drawable.ic_film,
                judul = stringResource(R.string.rm_jalan_sbs_judul),
                keterangan = stringResource(R.string.rm_jalan_sbs_keterangan),
                onClick = onOpenSbs,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        SectionHeading(stringResource(R.string.rm_bagian_klip))
        KlipToolbar(urutan = urutan, onSortChange = onSortChange, onOpenPreview = onOpenPreview)
        Spacer(Modifier.height(12.dp))
        val klipBeranda = daftarKlip
        when {
            klipBeranda == null -> KerangkaKlipBeranda()
            klipBeranda.isEmpty() -> EmptyNote(stringResource(R.string.rm_klip_kosong))
            else -> KlipList(
                daftar = klipBeranda,
                onOpen = { onOpenClip(it.id) },
                tinggiMaks = TinggiKlipBeranda,
            )
        }

        SectionHeading(stringResource(R.string.rm_bagian_live))
        LiveSection(
            id = isi.acara.idLive,
            tautan = isi.acara.tautanLive,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Kerangka bagian daftar klip beranda selama arsip SBS masih dibaca.
 *
 * Bentuknya mengikuti baris klip sungguhan, jadi kotak daftarnya tidak berubah
 * tinggi saat isinya masuk. Bagian beranda yang lain tidak ikut jadi kerangka,
 * karena isinya sudah siap sebelum arsip klip turun.
 */
@Composable
private fun KerangkaKlipBeranda() {
    IsiMemuat(
        pesan = stringResource(R.string.rm_klip_memuat),
        kerangka = {
            KerangkaSkeleton {
                // Empat baris kerangka: tiap baris setinggi 74 dp dan jaraknya
                // 8 dp, jadi seluruhnya genap 320 dp, sama dengan tinggi kotak
                // daftar klip. Kotaknya terisi penuh, tidak menyisakan bidang
                // kosong di bawahnya.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { SkeletonBaris() }
                }
            }
        },
    )
}

/**
 * Kartu jadwal tayang berikutnya: mark "R", hitung mundur, dua jam, dan tombol
 * pengingat di kanan baris tanggal dan waktu.
 *
 * Tombol pengingatnya ada di kartu ini, bukan di layar Pengaturan, karena di
 * sinilah tanggal tayangnya ditampilkan. Satu tekanan memasang pengingat untuk
 * episode yang sedang tampil, satu tekanan lagi melepasnya.
 */
@Composable
private fun TayangCard(
    jadwal: Jadwal,
    pengingatAktif: Boolean,
    onTogglePengingat: (Jadwal) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val markShape = RoundedCornerShape(12.dp)
    val hitung = hitungMundur(jadwal)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape),
    ) {
        // Garis aksen di tepi atas menandai kartu ini sebagai tayangan yang
        // sedang dinanti. Warnanya sama dengan kartu biasa, jadi tanpa garis
        // ini ia terbaca sebagai keterangan biasa.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(colors.primary),
        )
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(markShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outline, markShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "R",
                        fontSize = 32.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        // Dua teks ini tinggi barisnya berbeda, 20,8 sp dan
                        // 18,2 sp. Kalau keduanya diratakan ke bawah, labelnya
                        // terbaca turun dari hitung mundurnya.
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Label dibiarkan membungkus dan menghitung sendiri sisa
                        // lebarnya, supaya di layar sempit ia tidak bertabrakan
                        // dengan hitung mundur di kanannya.
                        MicroLabel(
                            stringResource(R.string.rm_tayang_berikutnya),
                            Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        CountdownText(hitung)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.rm_episode, nomorTiga(jadwal.nomor)),
                        fontSize = 28.sp,
                        lineHeight = 33.6.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            // Tanggal, jam, dan lonceng pengingat duduk di satu baris; loncengnya
            // di ujung kanan, jadi tidak menambah tinggi kartu.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    MetaItem(R.drawable.ic_calendar_days, tanggalPanjang(jadwal.tanggal))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MetaItem(
                            R.drawable.ic_clock,
                            jamTayang(jadwal.jamKst - jadwal.selisihWib, jadwal.menit, stringResource(R.string.rm_wib)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = "·", fontSize = 13.sp, color = colors.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = jamTayang(jadwal.jamKst, jadwal.menit, stringResource(R.string.rm_kst)),
                            fontSize = 13.sp,
                            lineHeight = 20.8.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                PengingatBell(
                    aktif = pengingatAktif,
                    onClick = { onTogglePengingat(jadwal) },
                )
            }
        }
    }
}

// Kotak sentuh tombol pengingat: 48 dp supaya memenuhi ukuran sasaran ketuk
// minimum, walau ikonnya sendiri cuma 20 dp.
private val BellBox = 48.dp

/**
 * Tombol lonceng pengingat tayang.
 *
 * Keadaannya dibaca dari bentuk dan warna ikon: lonceng berisi berwarna aksen
 * saat pengingatnya terpasang, lonceng garis sewarna teks keterangan saat belum.
 * Bentuknya sekaligus jadi penanda keadaan, jadi tidak perlu teks tambahan.
 *
 * Perannya diminta `toggleable`, bukan `clickable`, supaya pembaca layar
 * menyebutkan keadaannya (terpasang atau belum) dan bukan cuma tindakannya.
 */
@Composable
private fun PengingatBell(
    aktif: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaksi = remember { MutableInteractionSource() }
    val fokus by interaksi.collectIsFocusedAsState()
    val bentuk = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .size(BellBox)
            .clip(bentuk)
            .toggleable(
                value = aktif,
                interactionSource = interaksi,
                indication = ripple(color = colors.primary),
                role = Role.Switch,
                onValueChange = { onClick() },
            )
            // Cincin fokus untuk keyboard dan D-pad, sama dengan lonceng header.
            .border(
                width = 2.dp,
                color = if (fokus) colors.primary else Color.Transparent,
                shape = bentuk,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (aktif) Icons.Filled.Notifications else Icons.Outlined.Notifications,
            // Namanya sebutkan tindakan berikutnya, bukan keadaannya, karena
            // keadaannya sudah diumumkan `toggleable`.
            contentDescription = stringResource(
                if (aktif) R.string.rm_pengingat_lepas else R.string.rm_pengingat_pasang,
            ),
            tint = if (aktif) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Kalimat hitung mundur: sisa waktu, sedang tayang, atau hari ini. */
@Composable
private fun CountdownText(hitung: HitungMundur) {
    if (hitung.fase == FaseHitung.TIDAK_ADA) return

    val teks = when (hitung.fase) {
        FaseHitung.SEDANG -> stringResource(R.string.rm_sedang_tayang)
        FaseHitung.HARI_INI -> stringResource(R.string.rm_tayang_hari_ini)
        FaseHitung.SISA -> {
            // Dua satuan saja, dari yang paling besar. "2 hari 5 jam" lebih
            // jelas dari "2 hari 0 jam", dan begitu sisanya tinggal sebentar
            // lagi detiknya yang paling menerangkan.
            val sisa = buildString {
                when {
                    hitung.hari > 0 -> {
                        append(stringResource(R.string.rm_durasi_hari, hitung.hari))
                        if (hitung.jam > 0) {
                            append(' ')
                            append(stringResource(R.string.rm_durasi_jam, hitung.jam))
                        }
                    }

                    hitung.jam > 0 -> {
                        append(stringResource(R.string.rm_durasi_jam, hitung.jam))
                        if (hitung.menit > 0) {
                            append(' ')
                            append(stringResource(R.string.rm_durasi_menit, hitung.menit))
                        }
                    }

                    hitung.menit > 0 -> {
                        append(stringResource(R.string.rm_durasi_menit, hitung.menit))
                        append(' ')
                        append(stringResource(R.string.rm_durasi_detik, hitung.detik))
                    }

                    else -> append(stringResource(R.string.rm_durasi_detik, hitung.detik))
                }
            }
            stringResource(R.string.rm_lagi, sisa)
        }
        FaseHitung.TIDAK_ADA -> ""
    }

    Text(
        text = teks,
        fontSize = 13.sp,
        lineHeight = 18.2.sp,
        color = MaterialTheme.colorScheme.primary,
    )
}

/**
 * Kartu pintasan selebar layar: medali ikon di kiri, judul dan keterangan di
 * tengah, panah penunjuk arah di kanan.
 *
 * Panahnya bukan hiasan: kartu ini satu-satunya pintasan berbaris penuh di
 * beranda, dan tanda itu yang membedakannya dari dua kartu kategori episode
 * yang menumpuk ke bawah.
 */
@Composable
private fun PintasanCard(
    iconRes: Int,
    judul: String,
    keterangan: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = judul,
                fontSize = 16.sp,
                lineHeight = 22.4.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = keterangan,
                fontSize = 13.sp,
                lineHeight = 18.2.sp,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(14.dp))
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Kartu kategori episode satu kolom dari deretan: satu sumber, satu area tekan.
 *
 * Dipakai berdampingan, jadi isinya menumpuk ke bawah dan tingginya direntangkan
 * pemanggil supaya kartu-kartunya rata. Semuanya sengaja berbobot sama: abyss,
 * Viu, dan SBS adalah pilihan setara, bukan sumber utama dan tambahan. Tanpa
 * panah, karena bentuk kartunya sendiri yang menandai ini pilihan.
 */
@Composable
private fun KategoriCard(
    iconRes: Int,
    judul: String,
    keterangan: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = judul,
            fontSize = 16.sp,
            lineHeight = 22.4.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = keterangan,
            fontSize = 13.sp,
            lineHeight = 18.2.sp,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Baris alat bagian klip: tab pengurutan di kiri, tautan "Lihat semua" di
 * kanan. Keduanya dikecilkan sampai muat sebaris di layar sempit, dan baru
 * kalau layarnya lebih sempit dari itu tautannya turun ke baris kedua yang rata
 * kanan, bukan dipaksa berdempetan sampai teksnya terpotong.
 */
@Composable
private fun KlipToolbar(
    urutan: RunningManSort,
    onSortChange: (RunningManSort) -> Unit,
    onOpenPreview: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sebaris = maxWidth >= 340.dp
        if (sebaris) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SortTabs(selected = urutan, onSelect = onSortChange)
                Spacer(Modifier.weight(1f))
                PillButton(
                    text = stringResource(R.string.rm_lihat_semua),
                    onClick = onOpenPreview,
                )
            }
        } else {
            Column {
                SortTabs(selected = urutan, onSelect = onSortChange)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    PillButton(
                        text = stringResource(R.string.rm_lihat_semua),
                        onClick = onOpenPreview,
                    )
                }
            }
        }
    }
}

private fun jamTayang(jam: Int, menit: Int, akhiran: String): String =
    "$jam.${menit.toString().padStart(2, '0')} $akhiran"

private enum class FaseHitung { SISA, SEDANG, HARI_INI, TIDAK_ADA }

private data class HitungMundur(
    val fase: FaseHitung,
    val hari: Long = 0,
    val jam: Long = 0,
    val menit: Long = 0,
    val detik: Long = 0,
)

/**
 * Hitung mundur ke jam tayang, diperbarui tiap detik selama halaman terbuka.
 * Detik dipakai supaya peralihan ke "Sedang tayang" jatuh tepat di jam
 * tayangnya, dan supaya sisa di bawah satu menit tetap terbaca sebagai angka,
 * bukan kalimat kosong.
 */
@Composable
private fun hitungMundur(jadwal: Jadwal): HitungMundur {
    val mulai = remember(jadwal) {
        ZonedDateTime.of(
            jadwal.tanggal,
            LocalTime.of(jadwal.jamKst, jadwal.menit),
            ZonaSeoul,
        )
    }
    val keadaan by produceState(initialValue = hitungUntuk(mulai), mulai) {
        while (true) {
            delay(1_000)
            value = hitungUntuk(mulai)
        }
    }
    return keadaan
}

private fun hitungUntuk(mulai: ZonedDateTime): HitungMundur {
    val sekarang = ZonedDateTime.now(mulai.zone)
    val sisaDetik = Duration.between(sekarang, mulai).seconds

    return when {
        // Belum waktunya, termasuk sepanjang hari tayang sebelum jam tayang.
        // Menulis "Tayang hari ini" pagi hari akan menghapus satu-satunya
        // angka yang menjawab "berapa lama lagi".
        sisaDetik > 0 -> HitungMundur(
            fase = FaseHitung.SISA,
            hari = sisaDetik / 86_400,
            jam = (sisaDetik % 86_400) / 3_600,
            menit = (sisaDetik % 3_600) / 60,
            detik = sisaDetik % 60,
        )

        // Sampai dua jam setelah jam tayang, acara dianggap sedang berjalan.
        // Episode terpanjang sekitar 101 menit, jadi dua jam menutupnya.
        sisaDetik > -7_200 -> HitungMundur(FaseHitung.SEDANG)

        // Sudah lewat dua jam tetapi harinya belum berganti: yang bisa
        // dikatakan cuma "seharusnya tayang hari ini".
        mulai.toLocalDate() == sekarang.toLocalDate() -> HitungMundur(FaseHitung.HARI_INI)

        // Hari tayangnya sudah lewat sementara jadwalnya belum diperbarui.
        // Menghitung mundur ke hari kemarin bukan hitung mundur.
        else -> HitungMundur(FaseHitung.TIDAK_ADA)
    }
}
