package com.rout.app.runningman.episode.pemutar

/**
 * Keadaan terjemahan otomatis satu episode, dilihat dari sisi kendali pemutar.
 *
 * Terjemahan di sini bukan track resmi sumbernya: berkasnya disiapkan Rout
 * sendiri di perangkat, lalu dipasang sebagai track tambahan selama sumbernya
 * belum menyediakan subtitle bahasa tujuan. [StatusTerjemahan.RESMI] dipakai
 * sumber yang sudah punya subtitle bahasa tujuan, jadi bagian terjemahan justru
 * disembunyikan.
 */
enum class StatusTerjemahan {
    /** Belum disiapkan, atau belum pernah dicoba. */
    BELUM,

    /** Berkasnya sedang disiapkan di pekerjaan latar. */
    MENYIAPKAN,

    /** Berkasnya sudah siap dipakai. */
    SIAP,

    /** Penyiapan menyerah setelah beberapa percobaan. */
    GAGAL,

    /** Butuh sesi akun sumbernya, misalnya episode berbayar. */
    PERLU_MASUK,

    /** Sumbernya sudah punya subtitle resmi, jadi terjemahan tidak perlu. */
    RESMI,
}

/**
 * Progres penyiapan terjemahan satu episode.
 *
 * Yang dihitung adalah cue yang sudah selesai diterjemahkan, bukan byte: mesin
 * penerjemahnya bekerja per baris teks, jadi cue adalah langkah terbesar yang
 * bisa dilaporkan dengan jujur. [total] nol berarti jumlah cue-nya belum
 * diketahui, misalnya saat model bahasanya masih diunduh.
 */
data class ProgresTerjemahan(
    val selesai: Int,
    val total: Int,
) {
    /** Persentase 0..100; nol selama jumlah cue-nya belum diketahui. */
    val persen: Int get() = if (total <= 0) 0 else (selesai * 100 / total).coerceIn(0, 100)
}

/**
 * Bagian terjemahan di panel subtitle: status yang berlaku dan cara meminta
 * penyiapannya.
 *
 * Nilainya null untuk sumber yang tidak punya fitur ini, misalnya arsip biasa,
 * sehingga bar terjemahannya tidak pernah muncul di sana.
 */
data class TerjemahanPemutar(
    val status: StatusTerjemahan,
    val onSiapkan: () -> Unit,
    /** Progres terjemahan, terisi selama statusnya [StatusTerjemahan.MENYIAPKAN]. */
    val progres: ProgresTerjemahan? = null,
)
