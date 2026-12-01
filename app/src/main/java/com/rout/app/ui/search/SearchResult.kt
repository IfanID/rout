package com.rout.app.ui.search

import androidx.compose.ui.unit.dp

/** Jenis hasil. Urutan deklarasi dipakai sebagai urutan kelompok. */
enum class ResultType {
    PAGE,
    MEMBER,
    EPISODE,
    CLIP,
}

/** Satu hasil pencarian yang siap ditampilkan. */
data class SearchResult(
    val type: ResultType,
    val id: String,
    val title: String,
    val description: String,
    /** Angka besar di kiri baris, misalnya nomor episode. */
    val badge: String? = null,
)

/** Satu kelompok hasil. [results] sudah dipotong, [total] belum. */
data class ResultGroup(
    val type: ResultType,
    val results: List<SearchResult>,
    val total: Int,
)

/** Satu potongan teks, ditandai kalau cocok dengan kueri. */
data class HighlightPart(
    val text: String,
    val match: Boolean,
)

/** Batas tampil per kelompok. Total kecocokan tetap dihitung penuh. */
internal val groupLimit: Map<ResultType, Int> = mapOf(
    ResultType.PAGE to 5,
    ResultType.MEMBER to 8,
    ResultType.EPISODE to 10,
    ResultType.CLIP to 20,
)

/** Berapa baris yang ditambah tiap kali "Muat lebih banyak" ditekan. */
internal const val GROUP_PAGE_STEP = 8

/** Lebar layar tempat tata letak berpindah ke bentuk lebar. */
internal val WideLayoutBreakpoint = 768.dp

/** Kueri yang terlalu pendek untuk dicari.
 *
 *  Satu huruf Latin hampir selalu menghasilkan terlalu banyak yang tidak
 *  berhubungan. Satu angka tetap berguna karena nomor episode, dan satu suku
 *  kata Hangul membawa informasi jauh lebih banyak daripada satu huruf Latin. */
internal fun isTooShort(query: String): Boolean {
    if (query.isEmpty()) return false
    if (query.length >= 2) return false
    if (query.any { it.isDigit() }) return false
    if (query.any { it.code in 0x3131..0xD7A3 }) return false
    return true
}

/** Memecah [text] jadi potongan yang cocok dengan [query] dan yang tidak.
 *
 *  Pencocokan mengabaikan besar-kecil huruf, tetapi teks yang dikembalikan
 *  tetap berbentuk aslinya supaya huruf besar dan tanda baca tidak berubah. */
internal fun splitHighlights(text: String, query: String): List<HighlightPart> {
    val needle = query.trim()
    if (needle.isEmpty() || text.isEmpty()) return listOf(HighlightPart(text, false))

    val parts = mutableListOf<HighlightPart>()
    var from = 0

    while (true) {
        val at = text.indexOf(needle, from, ignoreCase = true)
        if (at < 0) break

        if (at > from) parts += HighlightPart(text.substring(from, at), false)
        parts += HighlightPart(text.substring(at, at + needle.length), true)
        from = at + needle.length
    }

    if (parts.isEmpty()) return listOf(HighlightPart(text, false))
    if (from < text.length) parts += HighlightPart(text.substring(from), false)

    return parts
}
