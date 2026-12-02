package com.rout.app.data.runningman.sbs.acara

import com.rout.app.data.runningman.model.Anggota

/**
 * Keterangan tetap tentang acara: hal-hal yang tidak bergerak mingguan dan
 * tidak perlu diunduh.
 *
 * Jadwal, episode, dan klip tidak ada di sini karena isinya bergerak dan
 * sumbernya jaringan. Yang tinggal di sini adalah identitas acara, ringkasan
 * resminya, tautan keluarnya, dan daftar anggotanya.
 *
 * Isinya disalin dari halaman info acara rout-web (`useRunningMan.ts`,
 * `useRunningManAnggota.ts`, dan terjemahan `id.json`). Sumber aslinya:
 * ringkasan dari meta tag halaman program SBS, karier dari halaman cast SBS,
 * dan beberapa anggota dari Wikipedia karena SBS tidak lagi memperbarui
 * halaman castnya.
 */
internal object KeteranganAcara {

    /** Tahun acara mulai mengudara. */
    const val SEJAK = "2010"

    /** Jaringan penyiarnya. */
    const val JARINGAN = "SBS"

    /**
     * Id video tayangan langsung. Diganti kalau siarannya berpindah; parameter
     * bagikan pada tautannya tidak disimpan karena pemutar hanya butuh id-nya.
     */
    const val ID_LIVE = "d8OvbUAxaec"

    const val TAUTAN_LIVE = "https://www.youtube.com/live/$ID_LIVE"

    /** Halaman acara di jaringan penyiarnya, tempat episode dan klipnya berada. */
    const val TAUTAN_PROGRAM = "https://m.programs.sbs.co.kr/enter/runningman/main"

    /**
     * Ringkasan resmi SBS, satu paragraf per elemen. Disalin dari meta tag
     * halaman programnya, bukan ringkasan yang ditulis sendiri.
     */
    val tentang: List<String> = listOf(
        "[Rencana produksi oleh Yoo Jae-suk (유재석)]",
        "Di tengah masa ketika program variety terus menghilang dari layar, ini adalah salah satu program variety terbesar Korea yang selama lebih dari sepuluh tahun bertanggung jawab atas Minggu malam.",
        "Ciri program ini adalah banyaknya bintang dan anggota yang mengerjakan misi bersama, dan dari semua unsur yang sebuah variety show punya, program ini hanya memusatkan perhatian pada satu: tertawa.",
    )

    val anggota: List<Anggota> = listOf(
        Anggota(
            kunci = "yuseok",
            latin = "Yoo Jae-suk",
            hangul = "유재석",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2019– MBC “Kalau Bosan, Apa yang Dilakukan? (놀면 뭐하니?)”",
                "2018– tvN “You Quiz on the Block (유 퀴즈 온 더 블럭)”",
                "2018 SBS “Michuri 8-1000 (미추리 8-1000)”",
                "2015 JTBC “Proyek UU - Shugaman (투유 프로젝트 - 슈가맨)”",
                "2015 SBS “Bermimpi, Tidak Apa-apa (동상이몽, 괜찮아 괜찮아)”",
                "2010– SBS “Running Man (런닝맨)”",
                "2008 SBS “Hari Minggu Enak - Keluarga Berpendiri (일요일이 좋다 - 패밀리가 떴다)”",
                "2006 MBC “Infinite Challenge (무한도전)”",
                "2006 SBS “X-Man, Hari Minggu Enak (X맨 일요일이 좋다)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/BfC1610675893269-300-300.jpg",
            sapaan = "Si troublemaker yang tak berubah-ubah",
            deskripsi = listOf(
                "Harga diri Running Man.",
                "Bukan karena dia sendiri yang merasa, tapi para anggota mengakui dia peringkat pertama dari sisi kegantengan di Running Man.",
                "Tertawa sudah tentu tertawa, tajam sudah tentu tajam, cepat sudah tentu cepat.",
                "Bakat sungguhan yang membuat anggota lain iri, sekaligus si pengusung suasana resmi Running Man. Dan persona Urus Willis.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "jiseokjin",
            latin = "Jee Seok-jin",
            hangul = "지석진",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2018 채널A “Harus Pulang (팔아야 귀국)”",
                "2016 Radio MBC FM4U “Kencan Jam Dua, Saya Jee Seok-jin (2시의 데이트 지석진입니다)”",
                "2010– SBS “Running Man (런닝맨)”",
                "2005 KBS2 “Happy Sunday - Campuran Ansel-Ansel (해피선데이 - 여걸식스)”",
                "2004 KBS2 “Star Golden Bell (스타골든벨)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/KNY1610675946066-300-300.jpg",
            sapaan = "Hugh Grant dari Jukwon-dong yang memaksakan diri menyayangi keluarganya",
            deskripsi = listOf(
                "Awalnya ia bahkan ingin menarik diri, tapi sekarang selalu bilang Running Man yang paling bagus.",
                "Sering mendapat ejekan dari orang-orang di sekitarnya.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "gimjongguk",
            latin = "Kim Jong-kook",
            hangul = "김종국",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2020 KBS2 “Flying Shotsuri - The New Beginning (날아라 슛돌이 - 뉴 비기닝)”",
                "2017 tvN, Mnet “Suaramu Terlihat (너의 목소리가 보여)”",
                "2016– SBS “Anak Setan yang kami Sayang (미운 우리 새끼)”",
                "2012 KBS2 “Melarikan Diri, Nomor Satu (위기탈출 넘버원)”",
                "2010– SBS “Running Man (런닝맨)”",
                "2008 SBS “Hari Minggu Enak - Keluarga Berpendiri (일요일이 좋다 - 패밀리가 떴다)”",
                "2006 SBS “X-Man, Hari Minggu Enak (X맨 일요일이 좋다)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/Amn1610675998137-300-300.jpg",
            sapaan = "Kim-chichi saat musim panas, Kim si manajer di musim lain",
            deskripsi = listOf(
                "Hati saya adalah botol kecap!",
                "Dari yang biasa jadi preman sampai jadi sasaran semua orang!",
                "Kerja bakti pun selalu menyertakan si anak nakal itu!",
                "Selamat atas penghargaan entertainer tahun 2020.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "haha",
            latin = "Haha (Ha Dong-hoon)",
            hangul = "하하",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2020 E채널 “Teman Sejati (찐한친구)”",
                "2019– 채널A “IconTact (아이콘택트)”",
                "2019 SKY, 라이프타임채널 “The Play (위플레이)”",
                "2017 Mnet “Rapper SMA (고등래퍼)”",
                "2010– SBS “Running Man (런닝맨)”",
                "2006 MBC “Infinite Challenge (무한도전)”",
                "2006 SBS “X-Man, Hari Minggu Enak (X맨 일요일이 좋다)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/biu1610676047908-300-300.jpg",
            sapaan = "Si kumis kumal yang berpura-pura paling muda di antara entertainer tahun 1979",
            deskripsi = listOf(
                "Ayah dari tiga anak sekaligus, sekaligus orang yang paling sering digurui di Running Man.",
                "Masih belum dia sendiri sadari, atau lebih tepatnya masih tidak ingin mengakuinya.",
                "Bekerja keras untuk menghidupi Kw Entertainment yang mungil itu.",
                "Pemimpin perusahaan yang diberi sedikit uang receh saja, langsung berlari.",
                "Baru-baru ini dia mengirim uang jajan ke aku.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "songjihyo",
            latin = "Song Ji-hyo",
            hangul = "송지효",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2020 Drama JTBC “Kita, Pernah Cinta? (우리, 사랑했을까)”",
                "2020 Film “Penyusup (침입자)”",
                "2018 Drama KBS2 “Lovely Horribly (러블리 호러블리)”",
                "2016 Drama JTBC “Minggu Ini Istri saya Sedang Hendak Bercerai (이번 주 아내가 바람을 핍니다)”",
                "2014 Drama tvN “Emergency Couple (응급남녀)”",
                "2010– SBS “Running Man (런닝맨)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/NXL1610676103329-300-300.jpg",
            sapaan = "Nama asli Cheon Seong-im dan Cheon Su-yeon, nama panggilnya Jeok Toma",
            deskripsi = listOf(
                "Tidak bisa disebut chemistry-nya luar biasa dengan anggota Running Man, tapi juga tidak bisa disebut tidak ada sama sekali.",
                "Singkatnya, Ji-hyo akhir-akhir ini lucu.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "igwangsu",
            latin = "Lee Kwang-soo",
            hangul = "이광수",
            aktif = false,
            keluar = "2021-04-27",
            karier = listOf(
                "2019 Film “Kakak-Adik Particularly (나의 특별한 형제)”",
                "2018 Film “Detektif: The Returns (탐정: 리턴즈)”",
                "2018 Drama tvN “Live (라이브)”",
                "2016 Drama tvN “Dear My Friends (디어 마이 프렌즈)”",
                "2016 Sitcom KBS2 “Suara Hati (마음의 소리)”",
                "2014 Drama SBS “Tidak Apa-apa, Itu Cinta (괜찮아 사랑이야)”",
                "2010– SBS “Running Man (런닝맨)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/Emx1610676161738-300-300.jpg",
            sapaan = "Si pelayan aktor kelas A",
            deskripsi = listOf(
                "Kelas B? Pergi saja!",
                "Aku hanya caring soal yang kelas A!",
                "Bisa setinggi tiga meter, tapi tetap malas jadi aktor bintang.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "yangsechan",
            latin = "Yang Se-chan",
            hangul = "양세찬",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2020 KBS2 “Flying Shotsuri - The New Beginning (날아라 슛돌이 - 뉴 비기닝)”",
                "2019 tvN “Suara Tanaman Dicabut 3 - Ekspedisi (풀 뜯어먹는 소리 3 - 대농원정대)”",
                "2019 MBC “Cinta si-hoo (호구의 연애)”",
                "2018 채널A “Harus Pulang (팔아야 귀국)”",
                "2017– SBS “Running Man (런닝맨)”",
                "2011– tvN “Comedy Big League (코미디빅리그)”",
                "2003 SBS “Ubiquitous SA (웃찾사)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/e381610676386804-300-300.jpg",
            sapaan = "Si adik Yang Se-hyung",
            deskripsi = listOf(
                "Pria dengan gusi yang menarik. Sepertinya punya pacar.",
                "Boneka kesayangan Kim Jong-kook.",
                "Tapi diam-diam dia mencaci Kim Jong-kook dari belakang.",
                "Jongkook biasanya berpura-pura tidak tahu, tapi begitu buktinya ketahuan, dia punya rencana untuk membunuhnya.",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "jeonsomin",
            latin = "Jeon So-min",
            hangul = "전소민",
            aktif = false,
            keluar = "2023-10-23",
            karier = listOf(
                "2018 Drama tvN “Top Star Baek (톱스타 유백이)”",
                "2017– SBS “Running Man (런닝맨)”",
                "2016 Drama 드라맥스 “Sesuatu yang Satu Persen (1%의 어떤 것)”",
                "2014 Drama SBS “Cinta yang Tak Berujung (끝없는 사랑)”",
                "2013 Drama MBC “Putri Aurora (오로라 공주)”",
            ),
            foto = "https://img2.sbs.co.kr/img/sbs_cms/WE/2021/01/15/86o1610676342528-300-300.jpg",
            sapaan = "Si penyair yang kehilangan kesenggolan",
            deskripsi = listOf(
                "Setelah menonton lama, ternyata dia memang tipe yang begitu.",
                "Bertindak sebagai satu-satunya aktris yang mirip Han Min-kwan.",
                "Yakin bisa lebih lucu daripada para komedian!",
                "Bisa beracting berlebihan, komedi situational, alur cinta, menggoda dengan jebakan, mengkhianati, dan gondrong",
            ),
            kredit = null,
        ),
        Anggota(
            kunci = "songjoongki",
            latin = "Song Joong-ki",
            hangul = "송중기",
            aktif = false,
            keluar = "2011-04-27",
            karier = listOf(
                "2022– JTBC “The Youngest Son of a Chaebol (재벌집 막내아들)”",
                "2021 cinema “Reportman (보고타)”",
                "2020– tvN “Vincenzo (빈센조)”",
                "2020 SBS “A Dog’s Courage (승리호)”",
                "2019 tvN “Arthdal Chronicles (아스달 연대기)”",
                "2016– KBS2 “Descendants of the Sun (태양의 후예)”",
                "2012 KBS2 “Nice Guy, No Such Thing as a Nice Guy (세상 어디에도 없는 착한남자)”",
                "2012 cinema “Werewolf Boy (늑대소년)”",
                "2010–2011 SBS “Running Man (런닝맨)”",
                "2010 KBS2 “Sungkyunkwan Scandal (성균관 스캔들)”",
            ),
            foto = null,
            sapaan = "Song Joong-ki, aktor yang naik kelas lewat drama 《Sungkyunkwan Scandal》",
            deskripsi = listOf(
                "Aktor Korea Selatan yang lahir pada 19 September 1985 di Seoncheon-ri, Daejeon.",
                "Dikenal luas lewat drama KBS 《Sungkyunkwan Scandal》 (2010), lalu memegang peran utama pertamanya di 《Nice Guy, No Such Thing as a Nice Guy》 (2012), bersama film 《Werewolf Boy》 yang tahun sama juga berhasil.",
                "Lulus dari Sungkyunkwan University, Fakultas Manajemen. Ia juga atlet lari pendek sejak kelas satu sekolah dasar dan tiga kali mewakili Daejeon di Pekan Olahraga Nasional, sampai cedera pergelangan kaki di kelas dua SMP mengakhiri karier atletnya.",
                "Ia menjalani wajib militer pada Agustus 2013, lalu kembali sekitar tiga tahun kemudian lewat 《Descendants of the Sun》 (2016) , drama yang membawanya meraih Daesang di KBS Drama Awards.",
            ),
            kredit = "LGE / Wikimedia Commons, CC BY 2.5, dipotong",
        ),
        Anggota(
            kunci = "lizzy",
            latin = "Lizzy (Park Soo-young)",
            hangul = "리지",
            aktif = false,
            keluar = "2011",
            karier = listOf(
                "2020 tvN “Oh My Baby (오마이베이비)”",
                "2015–2018 “After School Blue (애프터스쿨 블루)”",
                "2014–2015 Mnet “Hitmaker (히트메이커)”",
                "2011 cinema “White: The Melody of the Curse (백마)”",
                "2010–2011 SBS “Running Man (런닝맨)”",
                "2010–2017 Pledis “After School (애프터스쿨)”, sub-unit “Orange Caramel (오렌지캐러멜)”",
            ),
            foto = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/79/Park_Soo-young_in_2019.png/250px-Park_Soo-young_in_2019.png",
            sapaan = "Lizzy, nama panggung yang ia pakai 2010–2018; sejak 2020 ia memakai lagi nama aslinya",
            deskripsi = listOf(
                "Penyanyi dan aktris Korea Selatan yang lahir pada 31 Juli 1992 di Busan.",
                "Dikenal sebagai anggota grup idol After School dan sub-unit Orange Caramel. Pada Mei 2018 ia meninggalkan After School setelah kontraknya berakhir, tetapi tetap berada di Orange Caramel.",
                "Sebelum itu, pada 2009 ia sempat menjadi backup dancer Son Dam-bi.",
                "Sudah sejak 2011 ia membagi waktu antara musik dan akting , mulai dari kamera cameonya di film 《White: The Melody of the Curse》 (2011), lalu film 《Momo Salon》 (2014) dan serial layar lebar 《Angry Mom》 (2015) serta 《Oh My Baby》 (2020).",
            ),
            kredit = "beautypl / Wikimedia Commons, CC BY 3.0",
        ),
        Anggota(
            kunci = "gary",
            latin = "Gary",
            hangul = "개리",
            aktif = false,
            keluar = "2016-10-25",
            karier = listOf(
                "2014 digital single “Shower Later”",
                "2014 digital single “XX몰라”",
                "2014 KBS “Emergency Couple (응급부대)”",
                "2010–2016 SBS “Running Man (런닝맨)”",
                "2002– Leessang (리쌍)",
                "1997 X-Teen, 1999–2000 Honey Family",
            ),
            foto = null,
            sapaan = "Gary, dari sapaan “Gae” (개, berarti anjing) waktu SMP yang ia adaptasi jadi nama panggung",
            deskripsi = listOf(
                "Rapper Korea Selatan yang tampil dengan nama panggung Gary. Ia lahir pada 24 Februari 1978; nama itu berasal dari sapaan teman sekelasnya waktu SMP, “Gae”.",
                "Karier rap-nya dimulai di grup X-Teen pada 1997, lalu Honey Family, dan pada 2002 ia membentuk duo Leessang bersama Gil.",
                "Pada Januari 2014 ia releasing mini album pertamanya “Mr. Gae”, dan pada 2020 ia menandatangani kontrak dengan Million Market lewat agensinya Double 8.",
                "Ia juga pernah tampil sebagai tamu di drama Korea, termasuk “Emergency Couple” (2014) di KBS.",
            ),
            kredit = "Jinho Jung / Wikimedia Commons, CC BY-SA 2.0",
        ),
        Anggota(
            kunci = "jiyeoun",
            latin = "Ji Ye-eun",
            hangul = "지예은",
            aktif = true,
            keluar = null,
            karier = listOf(
                "2026– TV CHOSUN “What Did You Do in Your Life (왕은 무얼 자셨는가)”",
                "2025 쿠팡플레이 “Working Adults Season 3 (직장인들 시즌 3)”",
                "2025 KBS2 “Crazy Rich Korean (크레이지 리치 코리안)”",
                "2024– SBS “Running Man (런닝맨)”",
                "2024 쿠팡플레이 “Working Adults (직장인들)”",
                "2024– 넷플릭스 “Chief Detective Kian (대환장 기안장)”",
                "2023 MBC “Radio Star (라디오스타)”",
                "2022– SNL 코리아 “SNL Korea Reboot Season 3 (SNL 코리아 리부트 시즌 3)”",
                "2019 MBC “The Newest Trend Program 2 (최신유행 프로그램 2)”",
            ),
            foto = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/34/Ji_Ye-eun.jpg/250px-Ji_Ye-eun.jpg",
            sapaan = "Ji Ye-eun, artis yang dikenal dari SNL Korea",
            deskripsi = listOf(
                "Dikenal sebagai kru SNL Korea season 3 (SNL 코리아 리부트 시즌 3) sejak 2022. Setahun kemudian dia muncul di Running Man (런닝맨) dan Chief Detective Kian (대환장 기안장).",
                "Lulus dari Korea National University of Arts, Program Studi Drama.",
                "Mulai berkarier sebagai pebakat pada 2017. Pada 2024 dia menerima SBS Entertainment Awards Rising Star Award.",
            ),
            kredit = "Republic of Korea / Wikimedia Commons, CC BY-SA 4.0",
        ),
    )
}
