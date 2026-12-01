package com.rout.app.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rout.app.R

/** Huruf mark untuk opsi Running Man. Mark huruf bukan teks yang
 *  diterjemahkan; ia identitas acaranya, sama dengan yang dipakai navbar. */
internal const val RunningManLetter = "R"

/**
 * Satu pilihan isi slot tengah navbar. Mark-nya salah satu dari [icon]
 * (drawable) atau [letter]; keduanya tidak pernah terisi bersamaan.
 */
internal data class SlotOption(
    val id: String,
    @StringRes val label: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int? = null,
    val letter: String? = null,
)

internal val slotOptions: List<SlotOption> = listOf(
    SlotOption(
        id = "running-man",
        label = R.string.slot_running_man,
        description = R.string.slot_ket_running_man,
        letter = RunningManLetter,
    ),
    SlotOption(
        id = "favorit",
        label = R.string.slot_favorit,
        description = R.string.slot_ket_favorit,
        icon = R.drawable.ic_star,
    ),
    SlotOption(
        id = "tersimpan",
        label = R.string.slot_tersimpan,
        description = R.string.slot_ket_tersimpan,
        icon = R.drawable.ic_bookmark,
    ),
    SlotOption(
        id = "aktivitas",
        label = R.string.slot_aktivitas,
        description = R.string.slot_ket_aktivitas,
        icon = R.drawable.ic_activity,
    ),
)

/** Pilihan bawaan: mark huruf R, sama dengan slot tengah navbar. */
internal val defaultSlotId: String = slotOptions.first().id

/**
 * Satu bahasa di pemilih bahasa. Nama ditulis dalam bahasanya sendiri,
 * jadi bukan teks yang diterjemahkan; hanya [code] yang tampil di pemicu.
 */
internal data class LanguageOption(
    val code: String,
    @StringRes val name: Int,
)

internal val languageOptions: List<LanguageOption> = listOf(
    LanguageOption("en", R.string.bahasa_en),
    LanguageOption("id", R.string.bahasa_id),
    LanguageOption("ko", R.string.bahasa_ko),
)

/** Bahasa bawaan aplikasi: Indonesia. */
internal const val defaultLanguageCode: String = "id"
