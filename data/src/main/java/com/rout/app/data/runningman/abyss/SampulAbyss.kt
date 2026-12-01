package com.rout.app.data.runningman.abyss

/** Host gambar yang dipakai abyss untuk poster berkas videonya. */
private const val HOST_SAMPUL = "https://img.freeimagecdn.net/image"

/**
 * Perujuk yang wajib ikut saat memuat gambar abyss. Tanpa header ini Cloudflare
 * menolak permintaannya dengan 403.
 */
const val RefererAbyss = "https://abyss.to/"

/**
 * Sampul episode abyss, diturunkan dari alamat pemutarnya.
 *
 * Abyss memberi poster berkas video dengan id yang sama seperti videonya, jadi
 * id dari alamat pemutar cukup ditempel ke alamat gambar. Alamat kosong berarti
 * id tidak terbaca, dan pemanggilnya kembali ke kotak bernomor.
 */
fun sampulAbyss(pemutar: String): String {
    val id = idBerkasAbyss(pemutar)
    return if (id.isEmpty()) "" else "$HOST_SAMPUL/$id.jpg"
}

/** Id berkas dari alamat pemutar abyss; kosong kalau bentuknya tidak cocok. */
internal fun idBerkasAbyss(pemutar: String): String =
    pemutar.substringAfterLast('/', "")
