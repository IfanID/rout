package com.rout.app.player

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
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.rout.app.data.runningman.GayaSubtitle
import com.rout.app.data.runningman.PosisiTontonan
import com.rout.app.data.runningman.SetelanSubtitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    init {
        // Mutu berlabel sama tampil sekali saja; entri pertama tiap label
        // dipakai. Disaring di sini supaya berlaku untuk semua sumber, dan
        // sebelum `keadaan` menyusun daftar mutunya.
        sumber = sumber.tanpaMutuGanda()
    }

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
    private var jobSimpanan: Job? = null
    private var jobUnduh: Job? = null
    private var dirilis = false
    private var pemetaanTrack: List<PemetaanTrack> = emptyList()
    private var simpanGayaJob: Job? = null
    private var simpanSetelanJob: Job? = null

    private var posisiJeda = 0L
    private var lanjutSaatKembali = false

    /**
     * Penanda episode ini sudah pernah tampil, dasar penilaian tersendat.
     *
     * Pemuatan awal juga berbentuk penyanggaan, dan pada sambungan lambat ia
     * memang lama; menurunkannya di situ berarti menghukum episode yang belum
     * sempat jalan sama sekali.
     */
    private var pernahSiap = false

    /** Lama tersendat yang sedang berjalan, dalam milidetik. */
    private var sejakTersendat = 0L

    /** Segmen episode yang sedang diputar, beserta letak waktunya. */
    private var segmenDisk: List<SegmenHls> = emptyList()

    /** Alamat playlist yang sudah dipetakan ke [segmenDisk]. */
    private var alamatSimpanan: String? = null

    /** Pabrik sumber ber-simpanan, dipakai membaca sekaligus menulis ulang. */
    private var pabrikSimpan: CacheDataSource.Factory? = null

    /** Penulis simpanan yang sedang berjalan, untuk membatalkannya saat ditutup. */
    private var penulisUnduh: CacheWriter? = null

    /**
     * Segmen berikutnya yang dicoba diunduh ke disk. Dipakai supaya unduhan
     * lanjutan tidak memindai ulang seluruh daftar segmen tiap putaran.
     */
    private var indeksUnduh = 0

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
        val naik = DefaultDataSource.Factory(konteks, http)
        // Segmen video ditulis lebih dulu ke simpanan disk supaya episode yang
        // sama tidak diunduh ulang dari CDN yang lambat. Playlist dan subtitle
        // dibiarkan lewat langsung: alamatnya membawa token sesi.
        val simpanan = SimpananAliran.ambil(konteks)
        val pabrik = SimpananAliran.pabrikSimpanan(naik, simpanan)
        pabrikSimpan = pabrik
        val pabrikSumber = DefaultMediaSourceFactory(
            SimpananAliran.bungkus(naik, pabrik),
        )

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
            .setLoadControl(buatKendaliMuat())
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

    /**
     * Setelan penyangga unduhan.
     *
     * Bawaan ExoPlayer menahan gambar sampai 50 detik penyangga terkumpul,
     * sementara CDN sumber sering mengirim jauh lebih lambat daripada bitrate
     * videonya. Ambang mulai diturunkan supaya gambar pertama muncul tanpa
     * menunggu lama, ambang lanjut setelah tersendat dinaikkan supaya tidak
     * langsung tersendat lagi, dan batas atasnya tiga menit supaya sambungan
     * yang sempat longgar dipakai menumpuk cadangan.
     *
     * Penyangga belakang sengaja dibuat pendek dan tidak menahan sampel dari
     * keyframe. Pagar 64 MB di bawah dipakai bersama: tiap detik yang ditahan
     * di belakang mengurangi jatah detik yang bisa dikumpulkan di depan,
     * sehingga penyangga depan berhenti di bawah tiga menit. Lompatan mundur
     * yang lebih jauh dilayani simpanan disk, jadi tidak perlu ditahan di memori.
     *
     * Pagar 64 MB wajib ada: penyangga memori tinggal di heap aplikasi, dan
     * tanpa pagar durasi tiga menit bisa melebar mengikuti bitrate episode.
     * Setelan ini hanya mengatur seberapa lama penonton menunggu, bukan
     * menambah kecepatan unduh.
     */
    private fun buatKendaliMuat(): DefaultLoadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            PENYANGGA_MIN_MS,
            PENYANGGA_MAKS_MS,
            PENYANGGA_MULAI_MS,
            PENYANGGA_LANJUT_MS,
        )
        .setTargetBufferBytes(BATAS_BYTE_PENYANGGA)
        .setBackBuffer(PENYANGGA_MUNDUR_MS, false)
        .build()

    private fun buatItem(mutu: MutuMedia): MediaItem {
        val sub = sumber.subtitle.map { satu ->
            val pembangun = MediaItem.SubtitleConfiguration.Builder(Uri.parse(satu.url))
                .setMimeType(satu.jenis ?: MimeTypes.TEXT_VTT)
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
        // Membangun ulang item media membuang penyangga memori yang lama, jadi
        // titik ini selalu menandai awal penyangga yang baru. Penghitung
        // tersendat ikut dimulai dari nol: waktu memuat awal bukan tanda
        // jaringan lemah.
        pernahSiap = false
        sejakTersendat = 0L
        player.setMediaItem(buatItem(mutu), mulai.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = putar
        player.setPlaybackSpeed(keadaan.kecepatan)
        mulaiPetakanSimpanan()
    }

    /**
     * Memetakan segmen episode ke letak waktunya, lalu mencatat bagian mana yang
     * sudah ada di simpanan disk.
     *
     * Playlistnya diambil sekali per mutu; mengganti subtitle tidak perlu
     * mengunduhnya lagi. Selama segmennya belum terbaca, penanda simpanan
     * dibiarkan kosong daripada menebak, dan alamatnya sengaja belum dianggap
     * terpetakan supaya kegagalan sesaat masih bisa dicoba lagi.
     */
    private fun mulaiPetakanSimpanan() {
        val mutu = sumber.mutu.getOrNull(indeksMutu) ?: return
        if (mutu.ukuran > 0L) {
            // Sumber satu berkas tidak punya playlist, jadi tidak ada segmen
            // yang bisa dipetakan maupun diunduh lanjut. Ia juga sengaja tidak
            // ikut disimpan: pemutar membacanya sebagai satu aliran panjang
            // tanpa ujung yang diketahui, dan kunci simpanan yang dipegangnya
            // selama sesi membatalkan penulis mana pun.
            if (alamatSimpanan != null || segmenDisk.isNotEmpty()) {
                alamatSimpanan = null
                segmenDisk = emptyList()
                indeksUnduh = 0
                batalUnduhanLanjut()
            }
            if (keadaan.penyanggaDisk.isNotEmpty()) {
                keadaan = keadaan.copy(penyanggaDisk = emptyList())
            }
            return
        }
        if (mutu.url == alamatSimpanan) {
            scope.launch { perbaruiPenyanggaDisk() }
            return
        }
        alamatSimpanan = null
        segmenDisk = emptyList()
        indeksUnduh = 0
        keadaan = keadaan.copy(penyanggaDisk = emptyList())
        batalUnduhanLanjut()
        jobSimpanan?.cancel()
        jobSimpanan = scope.launch {
            val segmen = withContext(Dispatchers.IO) {
                BacaPlaylistHls.baca(mutu.url, sumber.referer, UA_CHROME)
            }
            val alamatKini = sumber.mutu.getOrNull(indeksMutu)?.url
            if (dirilis || mutu.url != alamatKini || segmen.isEmpty()) return@launch
            segmenDisk = segmen
            alamatSimpanan = mutu.url
            perbaruiPenyanggaDisk()
            mulaiUnduhLanjut()
        }
    }

    /** Menghentikan unduhan lanjutan yang sedang berjalan, kalau ada. */
    private fun batalUnduhanLanjut() {
        jobUnduh?.cancel()
        jobUnduh = null
        // Membatalkan penulis yang mungkin sedang diblokir di jaringan;
        // membatalkan job-nya saja tidak menghentikan proses baca yang berjalan.
        penulisUnduh?.cancel()
        penulisUnduh = null
    }

    /**
     * Melanjutkan unduhan ke simpanan disk setelah penyangga memori penuh.
     *
     * ExoPlayer berhenti mengambil data begitu penyangga memori tiga menitnya
     * penuh, karena penyangganya tinggal di heap dan dipagari 64 MB. Tanpa
     * unduhan terpisah, bagian episode di luar itu tidak pernah masuk simpanan.
     * Unduhan ini hanya menulis ke disk: penyangga memori tetap sepanjang tiga
     * menit, jadi tidak ada tambahan beban heap.
     *
     * Ia menunggu giliran dan hanya jalan saat pemutar berhenti memuat, yaitu
     * saat penyangga memori sudah penuh, supaya bandwidth tidak direbut dari
     * gambar yang sedang ditonton. Selama sisa bandwidth masih di atas bitrate
     * video, penyangganya cepat penuh lagi, jadi unduhan ini praktis jalan
     * terus dan makin jauh memimpin pemutaran.
     *
     * Catatan kelemahan yang sudah terukur: kalau bandwidth jaringan jatuh di
     * bawah bitrate video, penyangga memori tidak pernah penuh, pemutar tidak
     * pernah berhenti memuat, dan unduhan ini tidak mendapat giliran sama
     * sekali. Pada kondisi itu hanya satu sambungan yang bekerja, sehingga
     * gambar tersendat.
     */
    private fun mulaiUnduhLanjut() {
        jobUnduh?.cancel()
        val pabrik = pabrikSimpan ?: return
        jobUnduh = scope.launch { unduhLanjutSegmen(pabrik) }
    }

    /**
     * Meneruskan unduhan sumber bersegmen ke simpanan disk.
     *
     * Penanda simpanan baru terlihat di depan penanda penyangga memori karena
     * unduhan inilah: pemutar berhenti membaca begitu penyangganya penuh,
     * sedangkan unduhan ini terus maju mengikuti ujungnya.
     */
    private suspend fun unduhLanjutSegmen(pabrik: CacheDataSource.Factory) {
        val simpanan = SimpananAliran.ambil(konteks)
        while (!dirilis) {
            val aktif = player
            val segmen = segmenDisk
            if (aktif == null || segmen.isEmpty() || keadaan.galat != null) {
                delay(JEDA_UNDUH_MS)
                continue
            }
            // Pemutar sedang mengambil data: beri jalan dulu.
            if (aktif.isLoading) {
                delay(JEDA_UNDUH_MS)
                continue
            }
            // Tanpa ujung penyangga yang diketahui, titik mulainya tidak bisa
            // ditentukan; menunggu lebih baik daripada mengunduh dari awal.
            if (keadaan.penyangga <= 0L) {
                delay(JEDA_UNDUH_MS)
                continue
            }
            // Mulai di segmen yang memuat ujung penyangga memori. Batas itu
            // kerap jatuh di tengah segmen, dan segmen itu harus ikut
            // diunduh supaya penanda simpanan menyambung langsung ke
            // penyangga memori tanpa rongga. Pemutar tidak terganggu, karena
            // unduhan ini baru jalan saat penyangganya penuh dan pemutar
            // sudah berhenti meminta data.
            indeksUnduh = indeksSelepasBatas(segmen, keadaan.penyangga, indeksUnduh)
            val target = segmen.getOrNull(indeksUnduh)
            if (target == null) {
                delay(JEDA_UNDUH_MS)
                continue
            }
            if (SimpananAliran.tersimpan(simpanan, target)) {
                indeksUnduh++
                continue
            }
            val penulis = SimpananAliran.tulisSegmen(pabrik, target)
            penulisUnduh = penulis
            val berhasil = withContext(Dispatchers.IO) {
                runCatching { penulis.cache() }.isSuccess
            }
            penulisUnduh = null
            // Segmen yang gagal dicoba lagi, yang berhasil dilewati.
            if (berhasil) indeksUnduh++
            delay(if (berhasil) JEDA_UNDUH_ANTAR_MS else JEDA_UNDUH_MS)
        }
    }

    /**
     * Menghitung ulang rentang simpanan disk.
     *
     * Dipakai sumber bersegmen untuk menandai segmen yang utuh tersimpan. Tidak
     * melakukan apa pun selagi daftar segmennya belum terbaca.
     */
    private suspend fun perbaruiPenyanggaDisk() {
        if (segmenDisk.isEmpty()) return
        val simpanan = SimpananAliran.ambil(konteks)
        val rentang = withContext(Dispatchers.IO) {
            SimpananAliran.rentangTersimpan(simpanan, segmenDisk)
        }
        if (dirilis) return
        if (rentang != keadaan.penyanggaDisk) {
            keadaan = keadaan.copy(penyanggaDisk = rentang)
        }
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
     * Menurunkan mutu satu tingkat karena gambar tersendat lama.
     *
     * Pada sumber yang mengirim di bawah bitrate videonya, menunggu lebih lama
     * tidak menolong; mutu berikutnya jauh lebih ringan. Tujuannya dipilih dari
     * angka pada label, bukan dari urutan daftar, supaya arahnya tidak
     * bergantung pada urutan yang dipakai sumbernya. Naik kembali tidak
     * otomatis: kenaikan hanya pantas kalau pemakai sendiri yang memutuskan,
     * karena mutu lebih tinggi bisa tersendat lagi.
     */
    private fun turunkanMutuKarenaTersendat() {
        val kini = sumber.mutu.getOrNull(indeksMutu)?.let { angkaMutu(it.label) } ?: return
        val tujuan = sumber.mutu.indices
            .filter { angkaMutu(sumber.mutu[it].label)?.let { nilai -> nilai < kini } == true }
            .maxByOrNull { angkaMutu(sumber.mutu[it].label) ?: 0 }
            ?: return
        gantiMutu(tujuan)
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
                    pernahSiap = true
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
            var sejakPetaSimpanan = 0L
            while (!dirilis) {
                player?.let { aktif ->
                    // Penyangga ikut dipantau saat gambar tersendat, karena
                    // justru saat itu penonton perlu melihat unduhan yang
                    // berjalan. Posisinya tidak digeser saat tidak diputar
                    // supaya bar tidak melompat sendiri.
                    val posisi = if (aktif.isPlaying) {
                        aktif.currentPosition.coerceAtLeast(0L)
                    } else {
                        keadaan.posisi
                    }
                    keadaan = keadaan.copy(
                        posisi = posisi,
                        durasi = durasiAman(keadaan.durasi),
                        penyangga = aktif.bufferedPosition.coerceAtLeast(0L),
                    )
                    if (aktif.isPlaying) {
                        sejakSimpan += LANGKAH_LACAK_MS
                        if (sejakSimpan >= JEDA_SIMPAN_MS) {
                            sejakSimpan = 0
                            simpanPosisi()
                        }
                    }
                    // Penanda simpanan dipetakan berkala, bukan sekali di awal:
                    // segmen baru masuk ke disk sambil diputar, dan evictor
                    // simpanan bisa membuang yang lama kapan saja.
                    sejakPetaSimpanan += LANGKAH_LACAK_MS
                    if (sejakPetaSimpanan >= JEDA_PETA_SIMPANAN_MS) {
                        sejakPetaSimpanan = 0
                        perbaruiPenyanggaDisk()
                    }
                    // Turunkan mutu kalau gambar tersendat lama. Penghitungnya
                    // berjalan saat penyanggaan meski gambarnya belum berjalan,
                    // dan direset begitu pemutar keluar dari keadaan itu.
                    val tersendat = keadaan.setelan.turunkanMutuOtomatis &&
                        pernahSiap &&
                        keadaan.galat == null &&
                        aktif.playWhenReady &&
                        aktif.playbackState == Player.STATE_BUFFERING
                    sejakTersendat = if (tersendat) sejakTersendat + LANGKAH_LACAK_MS else 0L
                    if (sejakTersendat >= AMBANG_TURUN_MUTU_MS) {
                        sejakTersendat = 0L
                        turunkanMutuKarenaTersendat()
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
        jobSimpanan?.cancel()
        jobSimpanan = null
        batalUnduhanLanjut()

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

        /** Jarak antar pemetaan ulang isi simpanan disk. */
        const val JEDA_PETA_SIMPANAN_MS = 10_000L

        /** Jeda tunggu saat unduhan lanjutan belum bisa jalan. */
        const val JEDA_UNDUH_MS = 1_000L

        /**
         * Jeda antar segmen saat unduhan lanjutan berhasil. Cukup panjang supaya
         * pemutar sempat menyadari kalau ia mulai butuh bandwidth lagi.
         */
        const val JEDA_UNDUH_ANTAR_MS = 300L

        /** Penyangga yang dijaga terus selama mengunduh, dalam milidetik. */
        const val PENYANGGA_MIN_MS = 20_000

        /**
         * Batas atas penyangga memori. Episode 720p berbitrate 2,32 Mbps, jadi
         * tiga menit setara sekitar 52 MB.
         */
        const val PENYANGGA_MAKS_MS = 180_000

        /**
         * Penyangga di belakang posisi putar. Pendek saja: ia memakai jatah byte
         * yang sama dengan penyangga depan, sedangkan lompatan mundur yang jauh
         * sudah dilayani simpanan disk. Cukup untuk menutup tombol mundur 10 detik.
         */
        const val PENYANGGA_MUNDUR_MS = 15_000

        /**
         * Pagar ukuran penyangga memori. Tiga menit 720p masih muat di sini
         * (sekitar 52 MB), termasuk saat bitrate episodenya naik ke puncaknya.
         */
        const val BATAS_BYTE_PENYANGGA = 64 * 1024 * 1024

        /** Tahan sebentar di awal supaya gambar pertama tidak langsung tersendat. */
        const val PENYANGGA_MULAI_MS = 1_500

        /** Setelah tersendat, tunggu lebih banyak supaya tidak tersendat berulang. */
        const val PENYANGGA_LANJUT_MS = 5_000

        /**
         * Lama tersendat sebelum mutu diturunkan. Enam detik cukup untuk
         * membedakan sambungan lambat dari sendatan sesaat.
         */
        const val AMBANG_TURUN_MUTU_MS = 6_000L

        /** Angka pada label mutu, misalnya `720p` jadi 720; null kalau tidak ada. */
        fun angkaMutu(label: String): Int? = label.filter(Char::isDigit).toIntOrNull()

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
