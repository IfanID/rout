package com.rout.app.player

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MimeTypes

/** Jenis berkas subtitle yang bisa dipasang dari berkas pilihan pemakai. */
private val JENIS_SUBTITLE = mapOf(
    "vtt" to MimeTypes.TEXT_VTT,
    "srt" to MimeTypes.APPLICATION_SUBRIP,
    "ssa" to MimeTypes.TEXT_SSA,
    "ass" to MimeTypes.TEXT_SSA,
)

/**
 * Jenis berkas dari namanya, atau null kalau bukan bentuk subtitle yang didukung.
 *
 * Ekstensinya dibaca dari nama, bukan dari MIME yang dilaporkan penyedia berkas:
 * banyak pengelola berkas melaporkan `.srt` sebagai `application/octet-stream`
 * atau `text/plain`, padahal isinya teks SubRip.
 */
internal fun jenisSubtitle(nama: String): String? {
    val ekstensi = nama.substringAfterLast('.', "").lowercase()
    return JENIS_SUBTITLE[ekstensi]
}

/** Satu berkas subtitle pilihan pemakai: nama tampilannya dan jenis berkasnya. */
data class BerkasSubtitle(
    val nama: String,
    val jenis: String,
)

/** Membaca nama tampilan dan jenis berkas dari berkas yang dipilih pemakai. */
object PilihBerkasSubtitle {

    /** Null kalau berkasnya tidak punya nama atau bukan bentuk subtitle yang didukung. */
    fun dari(resolver: ContentResolver, uri: Uri): BerkasSubtitle? {
        val nama = namaTampilan(resolver, uri) ?: uri.lastPathSegment ?: return null
        val jenis = jenisSubtitle(nama) ?: return null
        return BerkasSubtitle(nama, jenis)
    }

    private fun namaTampilan(resolver: ContentResolver, uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { kursor ->
            if (!kursor.moveToFirst()) return@use null
            val kolom = kursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (kolom < 0) null else kursor.getString(kolom)
        }
}
