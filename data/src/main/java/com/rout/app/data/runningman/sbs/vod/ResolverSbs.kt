package com.rout.app.data.runningman.sbs.vod

import java.time.LocalDate
import org.json.JSONObject

/**
 * Pembaca jawaban JSON SBS.
 *
 * Fungsi murni tanpa jaringan, jadi bentuk jawaban yang aneh bisa diuji di
 * komputer tanpa menyentuh server SBS. Yang tidak dikenali dilewati, bukan
 * dilempar: satu baris rusak tidak boleh menggagalkan seluruh daftar.
 */
internal object ResolverSbs {

    private val BentukTanggal = Regex("""\d{4}-\d{2}-\d{2}""")

    /** Penanda episode khusus di jawaban SBS. */
    private const val DIVISI_SPESIAL = "스페셜"

    /** Isi `list` dari jawaban daftar seluruh arsip. */
    fun bacaDaftar(teks: String): List<EpisodeSbs> {
        val items = try {
            JSONObject(teks).optJSONArray("list")
        } catch (e: Exception) {
            null
        } ?: return emptyList()

        val hasil = ArrayList<EpisodeSbs>(items.length())
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            bacaEpisode(item)?.let(hasil::add)
        }
        return hasil
    }

    /**
     * Satu baris SBS jadi [EpisodeSbs].
     *
     * Baris tanpa `mediaid` atau tanpa nomor episode dilewati: tanpa id tidak ada
     * yang bisa diputar, dan nomor nol terbaca sebagai episode yang memang
     * bernomor nol.
     */
    private fun bacaEpisode(item: JSONObject): EpisodeSbs? {
        val mdaId = item.optString("mediaid")
        val isi = item.optJSONObject("content") ?: return null
        val nomor = isi.optInt("contentnumber", 0)
        if (mdaId.isEmpty() || nomor <= 0) return null

        return EpisodeSbs(
            mdaId = mdaId,
            nomor = nomor,
            judul = isi.optString("contenttitle").trim(),
            tanggal = keTanggal(item.optString("broaddate")),
            gambar = item.optJSONObject("thumb")?.optString("large").orEmpty(),
            spesial = isi.optString("division") == DIVISI_SPESIAL,
            gratis = item.optBoolean("free", true),
        )
    }

    /**
     * Penanda pratinjau dari jawaban detail satu episode, atau null kalau
     * jawabannya tidak bisa dibaca.
     *
     * Sama dengan penanda yang dipakai [bacaSumber]: episode yang tidak gratis
     * cuma dilayani sebagai cuplikan satu menit. Terpisah dari [bacaSumber]
     * karena pemeriksaan batas daftar cuma butuh penanda ini, bukan seluruh
     * daftar mutunya.
     */
    fun bacaPratinjau(teks: String): Boolean? {
        val info = try {
            JSONObject(teks).optJSONObject("vod")?.optJSONObject("info")
        } catch (e: Exception) {
            null
        } ?: return null
        return info.optBoolean("free", true) == false
    }

    /**
     * Daftar dengan penanda pratinjau di batasnya ditambal.
     *
     * Penanda `free` di daftar SBS meleset beberapa baris di batas: episode yang
     * baru masuk masa berbayar masih tertulis gratis. [diperiksa] adalah jumlah
     * baris gratis pertama versi daftar yang sudah ditanyakan ke jawaban detail
     * dan ternyata berbayar; baris-baris itu ikut ditandai, supaya labelnya tidak
     * ketinggalan dari episode yang sebenarnya cuma pratinjau.
     *
     * Baris yang sudah ditandai berbayar oleh daftarnya dilaporkan apa adanya,
     * dan baris setelah [diperiksa] tetap seperti daftar: melesetnya bisa saja
     * ada di bagian lain arsip juga, dan itu tidak bisa ditambal dengan memeriksa
     * beberapa baris di batas. Jawaban detail saat episodenya dibuka tetap yang
     * menentukan.
     */
    fun tambalBatasPratinjau(daftar: List<EpisodeSbs>, diperiksa: Int): List<EpisodeSbs> {
        if (diperiksa <= 0) return daftar

        val bebasAwal = daftar.indexOfFirst { it.gratis }
        // Batasnya cuma bisa ditambal kalau daftarnya menandai berbayar di ujung
        // yang lebih baru. Kalau baris pertama sudah tertulis gratis, tidak ada
        // ujung berbayar yang bisa dilebarkan.
        if (bebasAwal <= 0) return daftar

        val hasil = daftar.toMutableList()
        val akhir = (bebasAwal + diperiksa).coerceAtMost(daftar.size)
        for (i in bebasAwal until akhir) hasil[i] = hasil[i].copy(gratis = false)
        return hasil
    }

    /** Aliran putar satu mutu dari jawaban detail satu episode. */
    fun bacaSumber(teks: String): HasilAliranSbs {
        // Jawaban yang tidak terbaca bukan penolakan SBS: pemanggilnya harus
        // bisa membedakan "SBS tidak melayani episode ini" dari "jawabannya
        // rusak", karena yang pertama tidak membaik dengan mencoba lagi.
        val vod = try {
            JSONObject(teks).optJSONObject("vod")
        } catch (e: Exception) {
            null
        } ?: return HasilAliranSbs.Gagal

        val info = vod.optJSONObject("info")
        val melayani = info?.optString("service_yn") == "Y"
        val sumber = vod.optJSONObject("source")?.optJSONObject("mediasource")
        val url = sumber?.optString("mediaurl").orEmpty()
        if (!melayani || url.isEmpty()) return HasilAliranSbs.TakTersedia

        val label = sumber?.optString("quality").orEmpty().trim().ifEmpty { "Video" }
        return HasilAliranSbs.Siap(
            mutu = listOf(MutuSbs(label = label, url = url)),
            referer = RefererSbs,
            // Episode yang tidak gratis cuma dilayani sebagai cuplikan satu
            // menit, dan `free` di jawaban detail inilah penanda yang akurat.
            pratinjau = info?.optBoolean("free", true) == false,
        )
    }

    /**
     * Menggabungkan hasil beberapa jawaban mutu menjadi satu hasil.
     *
     * Mutu yang labelnya sama dibuang, sebab episode lama yang tidak punya 720p
     * menjawab 480p untuk kedua permintaan, dan episode yang baru tayang
     * menjawab 1080p untuk kedua permintaan. Kalau ada satu mutu yang siap,
     * hasilnya siap; kalau tidak ada yang siap tetapi ada yang menolak, hasilnya
     * tak tersedia; selain itu gagal. Penanda pratinjau ikut dibawa dari salah
     * satu jawaban yang siap, sebab dua permintaan mutu menyentuh episode yang
     * sama.
     */
    fun gabungMutu(hasil: List<HasilAliranSbs>): HasilAliranSbs {
        val siap = hasil.filterIsInstance<HasilAliranSbs.Siap>()
        val mutu = siap.flatMap { it.mutu }.distinctBy { it.label }
        return when {
            mutu.isNotEmpty() -> HasilAliranSbs.Siap(
                mutu = mutu,
                referer = RefererSbs,
                pratinjau = siap.any { it.pratinjau },
            )
            hasil.any { it is HasilAliranSbs.TakTersedia } -> HasilAliranSbs.TakTersedia
            else -> HasilAliranSbs.Gagal
        }
    }

    /**
     * Tanggal tayang dari cap waktu SBS, mis. `2015-12-27T18:10:00.000Z`.
     *
     * Yang dipakai cuma bagian tanggalnya; jamnya ditulis dengan akhiran `Z`
     * padahal isinya waktu setempat, jadi jamnya tidak bisa dipercaya. Bentuk
     * lain dianggap tidak ada, bukan dipaksa jadi tanggal.
     */
    private fun keTanggal(nilai: String): LocalDate? {
        val bersih = nilai.take(10)
        if (!BentukTanggal.matches(bersih)) return null
        return try {
            LocalDate.parse(bersih)
        } catch (e: Exception) {
            null
        }
    }
}
