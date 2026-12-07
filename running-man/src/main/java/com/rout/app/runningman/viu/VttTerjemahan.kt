package com.rout.app.runningman.viu

/**
 * Penyusun berkas WebVTT hasil terjemahan.
 *
 * Yang diterjemahkan hanya baris teks cue. Nomor cue, penanda waktu, dan
 * pengaturan cue dibiarkan apa adanya, sebab menggeser satu tanda saja sudah
 * cukup membuat subtitle tidak sinkron dengan gambarnya.
 *
 * Hasil mentah dari [terjemah] langsung dilewatkan
 * [PascapemrosesanTerjemahan.rapikan] supaya bunyinya seperti orang Indonesia
 * ngomong, bukan bahasa buku.
 *
 * Bentuk yang dikenali adalah WebVTT biasa: cue dipisah baris kosong, dan
 * penanda waktu cue adalah baris yang memuat `-->`. Blok lain seperti `NOTE`
 * dan `STYLE` diteruskan utuh supaya tidak ada yang hilang.
 */
internal object VttTerjemahan {

    private val PEMISAH_BLOK = Regex("\r?\n\r?\n")
    private val PEMISAH_BARIS = Regex("\r?\n")

    /**
     * VTT yang seluruh teks cue-nya sudah lewat [terjemah].
     *
     * [terjemah] dibuat sebagai parameter supaya penyusunannya bisa diuji tanpa
     * ML Kit, dan supaya pemanggil yang menentukan mesin terjemahannya.
     * [aturan] adalah kamus pasca-pemrosesan yang diterapkan ke tiap baris hasil.
     *
     * [onProgres] dipanggil setelah tiap cue selesai, membawa jumlah cue yang
     * sudah selesai beserta jumlah seluruhnya. Jumlahnya dihitung lebih dulu
     * dengan sekali telusur, supaya pemanggilnya bisa melaporkan persentase
     * sejak langkah pertama, bukan menebak di tengah jalan.
     */
    suspend fun keIndonesia(
        vtt: String,
        aturan: AturanTerjemahan,
        terjemah: suspend (String) -> String,
        onProgres: (selesai: Int, total: Int) -> Unit = { _, _ -> },
    ): String {
        val bersih = vtt.replace("\uFEFF", "").trimStart('\n', '\r')
        val blok = bersih.split(PEMISAH_BLOK)
        val hasil = mutableListOf<String>()
        val total = blok.count { satu ->
            satu.split(PEMISAH_BARIS).any { it.contains("-->") }
        }
        var selesai = 0

        for (satu in blok) {
            val baris = satu.split(PEMISAH_BARIS)
            val letakWaktu = baris.indexOfFirst { it.contains("-->") }
            if (letakWaktu < 0) {
                // WEBVTT, NOTE, atau STYLE: tidak ada yang perlu diterjemahkan.
                hasil += satu.trimEnd()
                continue
            }
            val kepala = baris.take(letakWaktu + 1)
            val teks = baris.drop(letakWaktu + 1).map { asli ->
                if (asli.isBlank()) asli else PascapemrosesanTerjemahan.rapikan(terjemah(asli), aturan)
            }
            hasil += (kepala + teks).joinToString("\n")
            selesai++
            onProgres(selesai, total)
        }

        return hasil.joinToString("\n\n") + "\n"
    }
}
