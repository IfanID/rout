package com.rout.app.runningman.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rout.app.runningman.R

/**
 * Sebab kegagalan pembacaan isi, dibedakan supaya pesannya tidak menyesatkan.
 *
 * Beranda dan daftar episode membaca basis data di HP, bukan jaringan. Kegagalan
 * membuka basis data, paling sering karena aplikasi yang dipasang lebih lama
 * daripada basis data yang tertinggal, tidak boleh disamarkan sebagai masalah
 * sambungan.
 */
internal sealed interface SebabGagal {

    /** Basis data di HP lebih tinggi daripada versi yang dikenal aplikasi ini. */
    data class VersiBasisData(val dari: Int, val ke: Int) : SebabGagal

    /** Sebab lain, dengan pesan teknisnya untuk ditampilkan sebagai rincian. */
    data class Lainnya(val pesan: String) : SebabGagal
}

// Room menuliskan penandanya dalam bahasa Inggris, dan angkanya bisa dipakai
// apa adanya: "A migration from 11 to 10 was required but not found.".
private val PolaVersi = Regex("migration from (\\d+) to (\\d+)", RegexOption.IGNORE_CASE)

/** Menelusuri rantai penyebab dan mengenali penanda versi basis data Room. */
internal fun sebabGagal(salah: Throwable): SebabGagal {
    var sekarang: Throwable? = salah
    while (sekarang != null) {
        val pesan = sekarang.message
        if (pesan != null) {
            PolaVersi.find(pesan)?.let { cocok ->
                val dari = cocok.groupValues[1].toIntOrNull()
                val ke = cocok.groupValues[2].toIntOrNull()
                if (dari != null && ke != null) return SebabGagal.VersiBasisData(dari, ke)
            }
        }
        sekarang = sekarang.cause
    }
    return SebabGagal.Lainnya(
        salah.message?.trim()?.take(280) ?: salah.javaClass.simpleName,
    )
}

/** Kalimat utama untuk pemakai. [pesanUmum] dipakai kalau sebabnya bukan versi. */
@Composable
internal fun pesanGagal(sebab: SebabGagal, pesanUmum: String): String = when (sebab) {
    is SebabGagal.VersiBasisData -> stringResource(R.string.rm_gagal_basis_data)
    is SebabGagal.Lainnya -> pesanUmum
}

/** Rincian teknis pendamping, atau null kalau tidak ada yang perlu ditambah. */
@Composable
internal fun rincianGagal(sebab: SebabGagal): String? = when (sebab) {
    is SebabGagal.VersiBasisData ->
        stringResource(R.string.rm_gagal_basis_data_rinci, sebab.dari, sebab.ke)
    is SebabGagal.Lainnya -> sebab.pesan.ifBlank { null }
}
