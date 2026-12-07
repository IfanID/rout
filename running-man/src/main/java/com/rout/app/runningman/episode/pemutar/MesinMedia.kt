package com.rout.app.runningman.episode.pemutar

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.rout.app.data.runningman.GayaSubtitle
import com.rout.app.data.runningman.PosisiTontonan
import com.rout.app.data.runningman.SetelanSubtitle
import com.rout.app.runningman.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Mesin pemutar Media3 ExoPlayer untuk satu pemutaran, apa pun sumbernya.
 *
 * Berkasnya dibaca langsung dari alamat di [sumber], bukan lewat WebView. Karena
 * sebagian sumber memeriksa asal permintaannya, setiap permintaan data membawa
 * perujuk yang sama; ExoPlayer menyalin header itu saat alamatnya dialihkan,
 * jadi pengalihan domain tidak memutus pemutaran. HLS (aliran Viu) dan MP4
 * (abyss) dua-duanya dilayani pabrik sumber yang sama.
 *
 * Kelas ini memegang satu sumber kebenaran keadaan pemutaran, dan menawarkan
 * perintah yang dipakai lapisan Compose lewat [PemutarMedia]. Tidak ada bagian
 * UI yang menyentuh ExoPlayer langsung.
 */
@OptIn(UnstableApi::class)
class MesinMedia(
    private val konteks: Context,
    private var sumber: SumberMedia,
    private val judul: String,
    private val kunciPosisi: String,
) : PemutarMedia {

    override var keadaan by mutableStateOf(
        KeadaanPemutar(
            judul = judul,
            daftarMutu = sumber.mutu.map { it.label },
            mutuTerpilih = indeksMutuAwal(sumber.mutu),
            gayaSubtitle = SetelanSubtitle.baca(konteks),
            setelan = SetelanPemutarPrefs.baca(konteks),
        )
    )
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var host: ViewGroup? = null
    private var indeksMutu = indeksMutuAwal(sumber.mutu)
    private var jobPosisi: Job? = null
    private var dirilis = false
    private var pemetaanTrack: List<PemetaanTrack> = emptyList()
    private var simpanGayaJob: Job? = null
    private var simpanSetelanJob: Job? = null

    private var posisiJeda = 0L
    private var lanjutSaatKembali = false

    /** Label track terjemahan otomatis, kalau sumbernya memasang satu. */
    private val namaTerjemahan: String?
        get() = sumber.subtitle.firstOrNull { !it.bawaan }?.bahasa

    private data class PemetaanTrack(
        val id: Int,
        val grup: Tracks.Group,
        val indeks: Int,
        val tipe: Int,
    )

    // ------------------------------------------------------------- permukaan

    /** Memasang permukaan gambar ExoPlayer ke host milik Compose. */
    override fun pasangHost(baru: ViewGroup) {
        host = baru
        val view = playerView ?: (
            LayoutInflater.from(baru.context)
                .inflate(R.layout.rm_pemutar_view, baru, false) as PlayerView
            ).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                // Penggambar subtitle bawaan Media3 dimatikan: Rout menggambar
                // subtitle sendiri di Compose supaya ketebalan tepinya bisa diatur.
                subtitleView?.visibility = View.GONE
            }.also { playerView = it }

        view.player = player
        if (view.parent !== baru) {
            (view.parent as? ViewGroup)?.removeView(view)
            baru.addView(
                view,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
    }

    /**
     * Melepas referensi host tanpa memutus permukaan gambar. Compose bisa
     * membuang view saat layar disusun ulang, dan memutus permukaan di sini
     * membuat gambar tidak kembali walau suaranya masih jalan.
     */
    override fun lepasHost() {
        host = null
    }

    // ------------------------------------------------------------- pemutaran

    /** Menyiapkan pemutar dan memulai episode dari posisi terakhir. */
    override fun mulai() {
        if (dirilis) return
        if (player != null) {
            playerView?.player = player
            return
        }

        val exo = buatPlayer()
        player = exo
        playerView?.player = exo

        val mulai = if (keadaan.setelan.lanjutkanTontonan) {
            PosisiTontonan.ambil(konteks, kunciPosisi)
        } else {
            0L
        }
        keadaan = keadaan.copy(
            memuat = true,
            siap = false,
            galat = null,
            posisi = mulai,
        )
        muatMedia(mulai, putar = true)
        mulaiLacakPosisi()
    }

    private fun buatPlayer(): ExoPlayer {
        val http = DefaultHttpDataSource.Factory()
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to sumber.referer,
                    "User-Agent" to UA_CHROME,
                )
            )
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(BATAS_TUNGGU_MS)
            .setReadTimeoutMs(BATAS_TUNGGU_MS)
        val data = DefaultDataSource.Factory(konteks, http)
        val pabrikSumber = DefaultMediaSourceFactory(data)

        return ExoPlayer.Builder(konteks)
            // Fokus audio diserahkan ke ExoPlayer: ia menjeda sendiri saat
            // fokusnya direbut pemanggil lain, misalnya panggilan telepon, dan
            // melanjutkannya saat fokus kembali.
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setMediaSourceFactory(pabrikSumber)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { it.addListener(listener) }
            .also { aktif ->
                // Subtitle Viu bertanda default bahasa Inggris di HLS-nya, jadi
                // bahasa yang diminta dipilih lebih dulu. Pilihan pemakai tetap
                // menang, karena override dan "mati" ditetapkan setelah ini.
                sumber.bahasaSubtitleUtama
                    ?.takeIf { it.isNotBlank() }
                    ?.let { bahasa ->
                        aktif.trackSelectionParameters = aktif.trackSelectionParameters
                            .buildUpon()
                            .setPreferredTextLanguages(bahasa)
                            .build()
                    }
            }
    }

    private fun buatItem(mutu: MutuMedia): MediaItem {
        val sub = sumber.subtitle.map { satu ->
            val pembangun = MediaItem.SubtitleConfiguration.Builder(Uri.parse(satu.url))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLabel(satu.bahasa)
            // Track terjemahan tidak boleh bertanda bawaan: ia cuma pilihan
            // tambahan, bukan pengganti subtitle resmi Viu.
            if (satu.bawaan) pembangun.setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            satu.bahasaKode?.takeIf { it.isNotBlank() }?.let(pembangun::setLanguage)
            pembangun.build()
        }
        return MediaItem.Builder()
            .setUri(mutu.url)
            .setSubtitleConfigurations(sub)
            .build()
    }

    private fun muatMedia(mulai: Long, putar: Boolean) {
        val player = player ?: return
        val mutu = sumber.mutu.getOrNull(indeksMutu) ?: return
        player.setMediaItem(buatItem(mutu), mulai.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = putar
        player.setPlaybackSpeed(keadaan.kecepatan)
    }

    /** Mengganti mutu gambar tanpa kehilangan posisi yang sedang ditonton. */
    override fun gantiMutu(indeks: Int) {
        if (indeks !in sumber.mutu.indices || indeks == indeksMutu) return
        val player = player ?: return
        val posisi = player.currentPosition.coerceAtLeast(0L)
        indeksMutu = indeks
        keadaan = keadaan.copy(mutuTerpilih = indeks, memuat = true, galat = null)
        muatMedia(posisi, putar = player.playWhenReady)
    }

    /**
     * Mengganti daftar subtitle luar tanpa memulai ulang pemutaran.
     *
     * Dipakai saat berkas terjemahan baru selesai disiapkan di tengah
     * pemutaran: item medianya dibangun ulang dengan posisi dan keadaan putar
     * yang sama, jadi penonton tidak dilempar ke awal episode.
     */
    override fun gantiSubtitle(subtitle: List<SubtitleMedia>) {
        if (sumber.subtitle == subtitle) return
        sumber = sumber.copy(subtitle = subtitle)
        val player = player ?: return
        val posisi = player.currentPosition.coerceAtLeast(0L)
        muatMedia(posisi, putar = player.playWhenReady)
    }

    override fun putarJeda() {
        val player = player ?: return
        lanjutSaatKembali = false
        if (keadaan.habis) {
            player.seekTo(0L)
            player.play()
            keadaan = keadaan.copy(
                habis = false,
                diputar = true,
                memuat = true,
                posisi = 0L,
            )
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun jeda() {
        val player = player ?: return
        posisiJeda = player.currentPosition.coerceAtLeast(0L)
        lanjutSaatKembali = player.isPlaying
        player.pause()
        simpanPosisi()
    }

    /** Melanjutkan kalau video tadi berjalan, bukan karena dijeda pemakainya. */
    override fun lanjutSetelahKembali() {
        val player = player ?: return
        val harusLanjut = lanjutSaatKembali
        val target = posisiJeda
        lanjutSaatKembali = false
        if (!harusLanjut) return
        player.seekTo(target)
        player.play()
        keadaan = keadaan.copy(diputar = true, habis = false, posisi = target)
    }

    /** Volume sistem Running Man dalam persen, dibaca untuk gestur geser. */
    override fun volumeSistemPersen(): Int {
        val audio = konteks.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
        val maksimal = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / maksimal
    }

    /** Mengubah volume sistem Running Man, dipakai gestur geser vertikal. */
    override fun aturVolumeSistemPersen(persen: Int) {
        val audio = konteks.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maksimal = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val nilai = (persen.coerceIn(0, 100) * maksimal / 100f).roundToInt().coerceIn(0, maksimal)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, nilai, 0)
    }

    /** Mencoba memuat ulang setelah pemutaran gagal. */
    override fun cobaLagi() {
        val player = player ?: return
        keadaan = keadaan.copy(
            memuat = true,
            galat = null,
            posisi = player.currentPosition.coerceAtLeast(0L),
        )
        player.prepare()
    }

    override fun cariKe(posisi: Long) {
        val player = player ?: return
        val durasi = keadaan.durasi
        val target = posisi.coerceIn(0L, if (durasi > 0) durasi else posisi)
        player.seekTo(target)
        keadaan = keadaan.copy(posisi = target, habis = false)
    }

    override fun aturKecepatan(kecepatan: Float) {
        val aman = kecepatan.coerceIn(0.25f, 4f)
        player?.setPlaybackSpeed(aman)
        keadaan = keadaan.copy(kecepatan = aman)
    }

    override fun aturSkala(skala: SkalaPemutar) {
        playerView?.resizeMode = when (skala) {
            SkalaPemutar.IKUT_BINGKAI -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            SkalaPemutar.POTONG_PENUH -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            SkalaPemutar.RENGGANG -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            SkalaPemutar.ASLI -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
        keadaan = keadaan.copy(skala = skala)
    }

    // ------------------------------------------------------------- subtitle

    /**
     * Menyimpan pilihan tampilan subtitle pemakai.
     *
     * Perubahan tampil seketika lewat keadaan Compose; penulisannya ke
     * penyimpanan ditunda sebentar supaya menggeser slider tidak menulis
     * berulang kali dalam satu tarikan.
     */
    override fun aturGayaSubtitle(gaya: GayaSubtitle) {
        keadaan = keadaan.copy(gayaSubtitle = gaya)
        simpanGayaJob?.cancel()
        simpanGayaJob = scope.launch {
            delay(JEDA_SIMPAN_GAYA_MS)
            SetelanSubtitle.simpan(konteks, gaya)
        }
    }

    /**
     * Menyimpan seluruh setelan perilaku pemutar.
     *
     * Sama seperti gaya subtitle, perubahannya tampil seketika dan penulisannya
     * ke penyimpanan ditunda sebentar supaya menggeser slider tidak menulis
     * berulang kali dalam satu tarikan.
     */
    override fun aturSetelan(baru: SetelanPemutar) {
        keadaan = keadaan.copy(setelan = baru)
        simpanSetelanJob?.cancel()
        simpanSetelanJob = scope.launch {
            delay(JEDA_SIMPAN_GAYA_MS)
            SetelanPemutarPrefs.simpan(konteks, baru)
        }
    }

    override fun toggleKendali() {
        keadaan = keadaan.copy(kendaliTampil = !keadaan.kendaliTampil)
    }

    override fun toggleKunci() {
        keadaan = keadaan.copy(
            terkunci = !keadaan.terkunci,
            kendaliTampil = if (keadaan.terkunci) true else keadaan.kendaliTampil,
        )
    }

    // ---------------------------------------------------------------- track

    override fun pilihAudio(id: Int) = terapkanTrack(id, C.TRACK_TYPE_AUDIO)

    override fun pilihSubtitle(id: Int) = terapkanTrack(id, C.TRACK_TYPE_TEXT)

    private fun terapkanTrack(id: Int, tipe: Int) {
        val player = player ?: return
        val pembangun = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(tipe)
            .setTrackTypeDisabled(tipe, id < 0)
        val target = pemetaanTrack.firstOrNull { it.id == id && it.tipe == tipe }
        if (target != null) {
            pembangun.setOverrideForType(
                TrackSelectionOverride(target.grup.mediaTrackGroup, listOf(target.indeks)),
            )
        }
        player.trackSelectionParameters = pembangun.build()
        perbaruiTrack(player.currentTracks)
    }

    // --------------------------------------------------------------- status

    private val listener = object : Player.Listener {

        override fun onCues(cueGroup: CueGroup) {
            val teks = cueGroup.cues
                .mapNotNull { it.text?.toString()?.takeIf(String::isNotBlank) }
                .joinToString("\n")
                .ifBlank { null }
            if (teks != keadaan.teksSubtitle) {
                keadaan = keadaan.copy(teksSubtitle = teks)
            }
        }

        override fun onPlaybackStateChanged(status: Int) {
            when (status) {
                Player.STATE_BUFFERING ->
                    keadaan = keadaan.copy(memuat = true)

                Player.STATE_READY -> {
                    val durasi = durasiAman(keadaan.durasi)
                    keadaan = keadaan.copy(
                        memuat = false,
                        siap = true,
                        habis = false,
                        galat = null,
                        durasi = durasi,
                    )
                }

                Player.STATE_ENDED ->
                    keadaan = keadaan.copy(
                        memuat = false,
                        diputar = false,
                        habis = true,
                        posisi = keadaan.durasi,
                        kendaliTampil = true,
                    )

                else -> Unit
            }
        }

        override fun onIsPlayingChanged(diputar: Boolean) {
            keadaan = keadaan.copy(diputar = diputar)
        }

        override fun onTracksChanged(tracks: Tracks) {
            perbaruiTrack(tracks)
        }

        override fun onVideoSizeChanged(ukuran: VideoSize) {
            if (ukuran.width <= 0 || ukuran.height <= 0) return
            // Lebar dan tinggi di sini sudah ukuran tampil: mesin pemutar
            // menerapkan putaran video sendiri saat menggambar.
            keadaan = keadaan.copy(
                siap = true,
                lebarVideo = ukuran.width,
                tinggiVideo = ukuran.height,
            )
        }

        override fun onPlayerError(galat: PlaybackException) {
            keadaan = keadaan.copy(
                diputar = false,
                memuat = false,
                galat = galat.pesanRingkas(),
            )
        }
    }

    private fun PlaybackException.pesanRingkas(): String = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
            "Sambungan ke berkas video terputus."

        else -> "Berkas video tidak bisa diputar."
    }

    private fun durasiAman(sebelumnya: Long): Long {
        val dariPlayer = player?.duration ?: C.TIME_UNSET
        val aman = if (dariPlayer != C.TIME_UNSET && dariPlayer > 0) dariPlayer else sebelumnya
        return aman.coerceAtLeast(0L)
    }

    private fun perbaruiTrack(tracks: Tracks) {
        val pemetaan = mutableListOf<PemetaanTrack>()
        val audio = mutableListOf<TrackPemutar>()
        val subtitle = mutableListOf<TrackPemutar>()
        val terjemahan = mutableListOf<TrackPemutar>()
        var idBerikut = 0
        var audioTerpilih = -1
        var subtitleTerpilih = -1

        for (grup in tracks.groups) {
            if (grup.type != C.TRACK_TYPE_AUDIO && grup.type != C.TRACK_TYPE_TEXT) continue
            for (indeks in 0 until grup.length) {
                if (!grup.isTrackSupported(indeks)) continue
                val format = grup.getTrackFormat(indeks)
                val id = idBerikut++
                val nama = format.label
                    ?: format.language?.takeIf { it.isNotBlank() && it != "und" }
                    ?: if (grup.type == C.TRACK_TYPE_AUDIO) {
                        "Audio ${audio.size + 1}"
                    } else {
                        "Subtitle ${subtitle.size + 1}"
                    }
                pemetaan += PemetaanTrack(id, grup, indeks, grup.type)
                if (grup.type == C.TRACK_TYPE_AUDIO) {
                    audio += TrackPemutar(id, nama)
                    if (grup.isTrackSelected(indeks)) audioTerpilih = id
                } else {
                    // Track terjemahan dipisah dari daftar resmi supaya bar
                    // "Auto Translate" di panel subtitle punya isinya sendiri.
                    if (namaTerjemahan != null && format.label == namaTerjemahan) {
                        terjemahan += TrackPemutar(id, nama)
                    } else {
                        subtitle += TrackPemutar(id, nama)
                    }
                    if (grup.isTrackSelected(indeks)) subtitleTerpilih = id
                }
            }
        }

        pemetaanTrack = pemetaan
        keadaan = keadaan.copy(
            trackAudio = audio,
            trackSubtitle = subtitle,
            trackTerjemahan = terjemahan,
            audioTerpilih = audioTerpilih,
            subtitleTerpilih = subtitleTerpilih,
        )
    }

    private fun mulaiLacakPosisi() {
        jobPosisi?.cancel()
        jobPosisi = scope.launch {
            var sejakSimpan = 0L
            while (!dirilis) {
                player?.let { aktif ->
                    if (aktif.isPlaying) {
                        val posisi = aktif.currentPosition.coerceAtLeast(0L)
                        keadaan = keadaan.copy(
                            posisi = posisi,
                            durasi = durasiAman(keadaan.durasi),
                        )
                        sejakSimpan += LANGKAH_LACAK_MS
                        if (sejakSimpan >= JEDA_SIMPAN_MS) {
                            sejakSimpan = 0
                            simpanPosisi()
                        }
                    }
                }
                delay(LANGKAH_LACAK_MS)
            }
        }
    }

    /** Menyimpan posisi terakhir; dipanggil berkala dan saat pemutar ditutup. */
    override fun simpanPosisi() {
        val player = player ?: return
        // Kalau melanjutkan tontonan dimatikan, posisi tidak perlu dicatat.
        if (!keadaan.setelan.lanjutkanTontonan) return
        PosisiTontonan.simpan(
            konteks = konteks,
            kunci = kunciPosisi,
            posisi = player.currentPosition.coerceAtLeast(0L),
            durasi = durasiAman(keadaan.durasi),
        )
    }

    /** Melepas seluruh sumber daya. Aman dipanggil berkali-kali. */
    override fun tutup() {
        if (dirilis) return
        dirilis = true
        simpanPosisi()
        // Tulis setelan subtitle dan perilaku pemutar yang mungkin masih
        // tertunda, supaya pilihan terakhir tidak hilang saat pemutar ditutup
        // sebelum jeda tulis selesai.
        simpanGayaJob?.cancel()
        simpanGayaJob = null
        SetelanSubtitle.simpan(konteks, keadaan.gayaSubtitle)
        simpanSetelanJob?.cancel()
        simpanSetelanJob = null
        SetelanPemutarPrefs.simpan(konteks, keadaan.setelan)
        jobPosisi?.cancel()
        jobPosisi = null

        playerView?.let { view ->
            view.player = null
            (view.parent as? ViewGroup)?.removeView(view)
        }
        playerView = null
        host = null

        player?.let { aktif ->
            runCatching { aktif.removeListener(listener) }
            runCatching { aktif.stop() }
            runCatching { aktif.release() }
        }
        player = null
    }

    private companion object {
        const val BATAS_TUNGGU_MS = 15_000
        const val LANGKAH_LACAK_MS = 250L
        const val JEDA_SIMPAN_MS = 5_000L
        const val JEDA_SIMPAN_GAYA_MS = 400L

        const val UA_CHROME =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"

        /**
         * Mutu awal: 720p kalau ada, karena itu titik seimbang antara tajam dan
         * hemat data. Kalau tidak ada, mutu terbesar yang paling dekat.
         */
        fun indeksMutuAwal(mutu: List<MutuMedia>): Int {
            if (mutu.isEmpty()) return 0
            val tujuhDua = mutu.indexOfFirst { it.label.contains("720") }
            if (tujuhDua >= 0) return tujuhDua
            return mutu.lastIndex
        }
    }
}
