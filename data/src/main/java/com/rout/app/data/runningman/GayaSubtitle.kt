package com.rout.app.data.runningman

import android.content.Context
import android.content.SharedPreferences

/** Batas ketebalan tepi, sebagai pecahan dari ukuran teks. */
const val TEBAL_TEPI_MIN = 0.04f
const val TEBAL_TEPI_MAX = 0.30f

/** Ukuran teks subtitle, sebagai pecahan tinggi permukaan gambar. */
enum class UkuranSubtitle(val pecahan: Float) {
    KECIL(0.040f),
    SEDANG(0.053f),
    BESAR(0.072f),
    SANGAT_BESAR(0.092f),
}

/** Rupa huruf subtitle. [keluarga] null berarti huruf bawaan sistem. */
enum class HurufSubtitle(val keluarga: String?) {
    BAWAAN(null),
    SANS("sans-serif"),
    SERIF("serif"),
    MONO("monospace"),
}

/** Ketebalan dan kemiringan huruf subtitle. */
enum class GayaHurufSubtitle { NORMAL, TEBAL, MIRING, TEBAL_MIRING }

/** Warna huruf subtitle, dalam ARGB. Semuanya terang supaya tegas di atas video. */
enum class WarnaSubtitle(val warnaArgb: Int) {
    PUTIH(0xFFFFFFFF.toInt()),
    KUNING(0xFFFFEB3B.toInt()),
    HIJAU(0xFF69F0AE.toInt()),
    BIRU(0xFF80D8FF.toInt()),
    MERAH(0xFFFF8A80.toInt()),
}

/** Latar kotak di belakang teks subtitle, bertingkat dari bening ke pekat. */
enum class LatarSubtitle(val warnaArgb: Int) {
    TRANSPARAN(0x00000000),
    RINGAN(0x59000000),
    GELAP(0x99000000.toInt()),
    PEKAT(0xE6000000.toInt()),
}

/** Warna garis atau bayangan tepi huruf subtitle. */
enum class WarnaTepiSubtitle(val warnaArgb: Int) {
    HITAM(0xFF000000.toInt()),
    PUTIH(0xFFFFFFFF.toInt()),
}

/** Cara tepi huruf subtitle dibedakan dari gambarnya. */
enum class TepiSubtitle { TIDAK_ADA, BAYANGAN, GARIS }

/** Posisi tegak subtitle di atas tepi bawah gambar. */
enum class PosisiSubtitle { RENDAH, SEDANG, TINGGI }

/** Seluruh pilihan tampilan subtitle yang bisa diatur pemakai. */
data class GayaSubtitle(
    val ukuran: UkuranSubtitle = UkuranSubtitle.SEDANG,
    val huruf: HurufSubtitle = HurufSubtitle.BAWAAN,
    val gayaHuruf: GayaHurufSubtitle = GayaHurufSubtitle.NORMAL,
    val warna: WarnaSubtitle = WarnaSubtitle.PUTIH,
    val latar: LatarSubtitle = LatarSubtitle.GELAP,
    val tepi: TepiSubtitle = TepiSubtitle.GARIS,
    val tebalTepi: Float = 0.14f,
    val warnaTepi: WarnaTepiSubtitle = WarnaTepiSubtitle.HITAM,
    val posisi: PosisiSubtitle = PosisiSubtitle.RENDAH,
)

/**
 * Setelan tampilan subtitle yang bertahan antar pemutaran.
 *
 * Tiap pilihan disimpan sebagai nama enum. Nilai yang tidak dikenali, misalnya
 * setelah pilihan berganti nama, diabaikan lalu diganti nilai bawaan, jadi
 * setelan lama tidak pernah membuat pemutaran gagal.
 */
object SetelanSubtitle {

    private const val BERKAS = "rout_setelan_subtitle"
    private const val KUNCI_UKURAN = "ukuran"
    private const val KUNCI_HURUF = "huruf"
    private const val KUNCI_GAYA_HURUF = "gaya_huruf"
    private const val KUNCI_WARNA = "warna"
    private const val KUNCI_LATAR = "latar"
    private const val KUNCI_TEPI = "tepi"
    private const val KUNCI_TEBAL_TEPI = "tebal_tepi"
    private const val KUNCI_WARNA_TEPI = "warna_tepi"
    private const val KUNCI_POSISI = "posisi"

    fun baca(konteks: Context): GayaSubtitle {
        val prefs = prefs(konteks)
        return GayaSubtitle(
            ukuran = bacaEnum(prefs, KUNCI_UKURAN, UkuranSubtitle.entries, UkuranSubtitle.SEDANG),
            huruf = bacaEnum(prefs, KUNCI_HURUF, HurufSubtitle.entries, HurufSubtitle.BAWAAN),
            gayaHuruf = bacaEnum(
                prefs, KUNCI_GAYA_HURUF, GayaHurufSubtitle.entries, GayaHurufSubtitle.NORMAL,
            ),
            warna = bacaEnum(prefs, KUNCI_WARNA, WarnaSubtitle.entries, WarnaSubtitle.PUTIH),
            latar = bacaEnum(prefs, KUNCI_LATAR, LatarSubtitle.entries, LatarSubtitle.GELAP),
            tepi = bacaEnum(prefs, KUNCI_TEPI, TepiSubtitle.entries, TepiSubtitle.GARIS),
            tebalTepi = prefs.getFloat(KUNCI_TEBAL_TEPI, 0.14f)
                .coerceIn(TEBAL_TEPI_MIN, TEBAL_TEPI_MAX),
            warnaTepi = bacaEnum(
                prefs, KUNCI_WARNA_TEPI, WarnaTepiSubtitle.entries, WarnaTepiSubtitle.HITAM,
            ),
            posisi = bacaEnum(prefs, KUNCI_POSISI, PosisiSubtitle.entries, PosisiSubtitle.RENDAH),
        )
    }

    fun simpan(konteks: Context, gaya: GayaSubtitle) {
        prefs(konteks).edit()
            .putString(KUNCI_UKURAN, gaya.ukuran.name)
            .putString(KUNCI_HURUF, gaya.huruf.name)
            .putString(KUNCI_GAYA_HURUF, gaya.gayaHuruf.name)
            .putString(KUNCI_WARNA, gaya.warna.name)
            .putString(KUNCI_LATAR, gaya.latar.name)
            .putString(KUNCI_TEPI, gaya.tepi.name)
            .putFloat(KUNCI_TEBAL_TEPI, gaya.tebalTepi)
            .putString(KUNCI_WARNA_TEPI, gaya.warnaTepi.name)
            .putString(KUNCI_POSISI, gaya.posisi.name)
            .apply()
    }

    private fun <T : Enum<T>> bacaEnum(
        prefs: SharedPreferences,
        kunci: String,
        daftar: List<T>,
        bawaan: T,
    ): T {
        val tersimpan = prefs.getString(kunci, null) ?: return bawaan
        return daftar.firstOrNull { it.name == tersimpan } ?: bawaan
    }

    private fun prefs(konteks: Context) =
        konteks.getSharedPreferences(BERKAS, Context.MODE_PRIVATE)
}
