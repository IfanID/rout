package com.rout.app.ui.search

/** Katalog contoh untuk layar Cari.
 *
 *  Sumber aslinya belum ada. Katalog ini yang membuat tata letaknya bisa
 *  dinilai penuh, dan gampang diganti begitu sumber sungguhan terpasang:
 *  yang dibutuhkan layar cuma [results] dan [groups]. */
internal object SampleCatalog {

    private val pages = listOf(
        SearchResult(ResultType.PAGE, "page:beranda", "Beranda", "Halaman depan, sorotan, dan pintasan ke bagian lain."),
        SearchResult(ResultType.PAGE, "page:running-man", "Running Man", "Beranda acara: tayang berikutnya, pintasan, dan klip terbaru."),
        SearchResult(ResultType.PAGE, "page:tentang", "Tentang Running Man", "Sejarah acara, statistik, dan pengenalan anggota cast."),
        SearchResult(ResultType.PAGE, "page:episode", "Episode Running Man", "Daftar episode yang tersedia untuk ditonton."),
        SearchResult(ResultType.PAGE, "page:tonton", "Tonton episode", "Pemutar video untuk satu episode Running Man."),
        SearchResult(ResultType.PAGE, "page:klip", "Klip Running Man", "Seluruh klip tayang, berurutan atau diacak."),
        SearchResult(ResultType.PAGE, "page:pengaturan", "Pengaturan", "Pilih bahasa dan isi slot tengah navbar."),
        SearchResult(ResultType.PAGE, "page:profil", "Profil", "Profil dan pintasan aktivitas di perangkat ini."),
        SearchResult(ResultType.PAGE, "page:aktivitas", "Aktivitas", "Riwayat notifikasi yang tercatat di perangkat ini."),
    )

    private val members = listOf(
        SearchResult(ResultType.MEMBER, "member:jaesuk", "Yoo Jae-suk", "유재석"),
        SearchResult(ResultType.MEMBER, "member:jongkook", "Kim Jong-kook", "김종국"),
        SearchResult(ResultType.MEMBER, "member:haha", "Haha", "하하"),
        SearchResult(ResultType.MEMBER, "member:jihyo", "Song Ji-hyo", "송지효"),
        SearchResult(ResultType.MEMBER, "member:kwangsoo", "Lee Kwang-soo", "이광수"),
        SearchResult(ResultType.MEMBER, "member:sukjin", "Ji Suk-jin", "지석진"),
        SearchResult(ResultType.MEMBER, "member:somin", "Jeon So-min", "전소민"),
        SearchResult(ResultType.MEMBER, "member:sechan", "Yang Se-chan", "양세찬"),
    )

    private val episodes = (701..706).map { number ->
        SearchResult(
            type = ResultType.EPISODE,
            id = "episode:$number",
            title = "Episode $number",
            description = "Tersedia untuk ditonton",
            badge = number.toString(),
        )
    }

    // Judulnya sengaja seragam supaya kueri "klip" memunculkan lebih banyak
    // baris daripada batas tampil, jadi baris "Lihat semua" ikut terpakai.
    private val clipTopics = listOf(
        "Sorotan", "Momen lucu", "Wawancara", "Tantangan", "Kameo",
        "Misi rahasia", "Reaksi", "Tarian", "Kunjungan", "Penutup",
    )

    private val clips = (0 until 22).map { index ->
        val number = 701 + index % 6
        val minutes = 4 + index % 5
        val seconds = index * 13 % 60

        SearchResult(
            type = ResultType.CLIP,
            id = "clip:${701 + index}",
            title = "${clipTopics[index % clipTopics.size]} klip ${index + 1}",
            description = "Episode $number · $minutes:${seconds.toString().padStart(2, '0')}",
        )
    }

    private val all: List<SearchResult> = pages + members + episodes + clips

    /** Semua kecocokan, urut sesuai deklarasi katalog. */
    fun results(query: String): List<SearchResult> {
        val needle = query.trim()
        if (needle.isEmpty() || isTooShort(needle)) return emptyList()

        return all.filter { result ->
            result.title.contains(needle, ignoreCase = true) ||
                result.description.contains(needle, ignoreCase = true)
        }
    }

    /** Kecocokan yang sudah dipecah per kelompok dan dipotong batas tampil. */
    fun groups(query: String): List<ResultGroup> {
        val matched = results(query)

        return ResultType.entries.mapNotNull { type ->
            val ofType = matched.filter { it.type == type }
            if (ofType.isEmpty()) {
                null
            } else {
                ResultGroup(
                    type = type,
                    results = ofType.take(groupLimit.getValue(type)),
                    total = ofType.size,
                )
            }
        }
    }
}
