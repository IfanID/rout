# Arah Desain rout

Status: **sebagian**. Dial: ENERGY 2 / RHYTHM 2 / MOTION 1.

Dokumen ini sumber keputusan visual untuk rout. Palet dan tipografinya sudah
tetap. Kerangka tetap (header dan navbar) sudah dibentuk; bagian Alur dan
Status berkas menyusul saat layar fitur pertama dirancang. Layar `Placeholder`
masih penanda bahwa kerangka jalan.

## Identitas

rout adalah alat pelacak Running Man, bukan aplikasi sosial, dan dibuka cepat
dengan satu ibu jari. Kerangka tetapnya: header di atas, isi layar di tengah,
navbar di bawah.

Header menyusun merek (ikon crosshair cyan + kata "Rout"), judul layar, dan
lonceng notifikasi berlatar `hull` dengan garis bawah 1 dp. Navbar punya lima
slot tetap: Home, Cari, Running Man, Pengaturan, Profil, berlatar `ridge`
dengan sudut atas rata. Slot Running Man memakai mark huruf "R", bukan ikon.

Kerangka ini belum lengkap, tetapi beberapa bagian sudah hidup. Navbar punya
penanda tetesan yang bergeser ke slot yang ditekan, dan lonceng header membuka
panel aktivitas. Empat layar slot sudah ada: Beranda, Cari, Running Man, dan
Pengaturan. Beranda masih kerangka. Pengingat tayang Running Man sudah berjalan
di tingkat aplikasi, dan tombolnya duduk di kartu tayang berikutnya di beranda
Running Man. Slot Profil masih rangka sementara, sedangkan halaman aktivitas
yang dituju kaki panel lonceng sudah berjalan.

## Palet

Cyan adalah satu-satunya aksen, dan nilainya diambil dari wordmark ikon
peluncur `#00FFFF` supaya ikon dan UI memakai warna yang sama. Dynamic color
tidak dipakai supaya warna Rout tidak berubah mengikuti wallpaper.

| Nama | Hex | Peran |
|---|---|---|
| laut dalam | `#0A1220` | latar utama mode gelap |
| foam | `#F4F7FB` | teks utama mode gelap, latar mode terang |
| muted | `#8FA0B5` | teks sekunder |
| cyan | `#00FFFF` | aksen mode gelap: tetesan navbar, ikon crosshair, angka lonceng |
| cyan gelap | `#006B7B` | aksen mode terang, cyan digelapkan |
| teks aksen | `#062B33` | teks dan ikon yang duduk di atas aksen cyan |
| hull | `#14233A` | permukaan kartu dan header |
| ridge | `#22344F` | navbar, badan panel lonceng, garis pemisah |
| ridge terang | `#304564` | border panel dan garis yang berdiri di atas `ridge` |
| pit | `#0D1524` | kolom input dan bidang sisip |
| coral | `#FF7A6E` | error, satu-satunya warna hangat |
| kuning simpanan | `#FFD166` | penanda simpanan disk di bar kemajuan pemutar |

Kuning simpanan satu-satunya tambahan di luar palet lama: bar kemajuan pemutar
perlu membedakan data yang ada di penyimpanan perangkat dari yang sedang di
penyangga memori, dan coral sudah dipakai untuk yang kedua. Diukur terhadap
dasar bar, kontrasnya 13,00:1.

Pemetaan ke peran Material 3 ada di
`app/src/main/java/com/rout/app/ui/theme/Theme.kt`.

## Tipografi

Huruf sistem (`FontFamily.Default`) tanpa berkas font tambahan. Monospace
hanya untuk angka yang perlu disejajarkan; sejauh ini belum ada.

## Bentuk dan Jarak

Radius: 8 dp (kecil), 12 dp (chip dan kontrol), 16 dp (tombol), 20 dp (kartu),
28 dp (permukaan besar). Jarak memakai skala 4/8/12/16/24/32 dp. Target sentuh
minimal 48 dp.

Header dan navbar memakai angka berikut: header tinggi 32,6 dp (3 dp
vertikal, tinggi baris 25,6 sp, zona tepi 56 dp, ikon 18 dp, angka notifikasi
12 sp), navbar tinggi 72 dp TERMASUK garis atas 1 dp dengan ikon 24 dp dan
kotak mark 24 dp.

Sudut atas varian navbar yang menempel sengaja dibiarkan rata, bukan
melengkung 12 dp. Lengkungan itu hanya terbaca di sudut kiri (tetesan cyan
ada di situ), sedangkan sudut kanan hampir tidak terlihat karena latar navbar
dan latar halaman hanya berbeda 1,26:1, jadi navbar tampak melengkung
sebelah. Varian mengambang tetap bersudut 12 dp di keempat sisi karena
keempat sudutnya terlihat sama.

Posisi slot navbar dibagi rata: lima kotak 24 dp, ruang tepi dan ruang antar
item sama besar, lalu tetesan 94 x 56 dp dianker di tepi atas dan membesar
1,1 kali di slot aktif. Di lebar 768 dp ke atas navbar berhenti menempel tepi
layar dan menjadi kotak mengambang selebar 440 dp, 24 dp di atas dasar,
bersudut 12 dp di keempat sisi dan bergaris penuh. Ruang gesture bar
ditambahkan di kedua bentuk lewat `navigationBarsPadding()`.

Tiga penyimpangan sadar di navbar. Dua di antaranya demi R-32 dan R-39 yang
tidak bisa ditawar: penanda tekan Material tetap dipakai supaya tiap slot
punya state tekan, dan saat difokus keyboard ikonnya diterangkan dari `muted`
ke `foam` sebagai penanda fokus. Kalau kesederhanaan lebih penting, dua baris
itu yang dicabut lebih dulu. Yang ketiga, sudut atas varian menempel dibuat
rata, seperti dijelaskan di atas.

Padding samping header dan jarak antar kolom memakai satu nilai: 16 dp di
layar yang lebarnya 480 dp ke bawah dan 24 dp di atasnya. Isi header dibatasi
1152 dp lalu dipusatkan, jadi di layar lebar merek dan lonceng tetap duduk di
dalam kolom isi, tidak menempel ke dinding layar seperti kalau batas itu
tidak ada.

Kotak merek dan kotak lonceng sama-sama 56 dp, jadi header simetris dan kotak
judul terpusat oleh konstruksi, bukan oleh perkiraan lebar huruf "Rout". Kotak
lonceng tingginya 24 dp dan ikonnya rata kanan, jadi penanda tekan dan cincin
fokusnya lonjong dan sejajar dengan merek di kiri. Kotak itu digeser 7 dp ke
kanan supaya ikonnya berhenti tepat di tepi kolom isi. Area sentuh 48 dp
didapat dari penegakan minimum target sentuh Compose, tanpa memperbesar kotak
visualnya.

Yang belum dibaca tampil sebagai angka yang menempel di kiri ikon lonceng,
diringkas jadi 99+ kalau lebih dari 99, disertai titik cyan 8 dp di pojok kanan
atas ikon seperti di rout-web. Titik itu penanda "ada yang belum dibaca" yang
bentuknya tidak ikut berubah saat angka di sebelahnya bertambah digit,
sedangkan angkanya memberi jumlah. Keduanya penanda visual saja dan
disembunyikan dari pembaca layar, sebab jumlahnya sudah diucapkan lewat label
tombolnya; ikon, ukuran kotak, dan letaknya tidak berubah.

Panel lonceng: lebar 320 dp (dibatasi lebar layar dikurangi 32 dp), tinggi
maksimum 384 dp, dan sudut 12 dp. Jarak atas dan kanannya sama, 8 dp: 8 dp di
bawah garis header dan 8 dp dari tepi kanan layar, jadi panelnya duduk tepat
di bawah lonceng. Warnanya satu lapis lebih terang dari header (`ridge` di
atas `hull`), sedangkan border dan pemisah barisnya memakai `ridge terang`
supaya terlihat di atas `ridge`. Panel memakai bayang lembut 8 dp sebagai
pemisah dari isi layar.

Isi panel disusun ulang supaya tiap barisnya bisa dibaca sekilas. Kepalanya
memuat judul "Notifikasi", jumlah yang belum dibaca, dan aksi teks "Tandai
dibaca" yang hanya muncul kalau masih ada yang belum dibaca; aksi itu di situ
supaya angkanya bisa dimatikan tanpa membuka halaman riwayat. Tiap barisnya
membawa ikon jenis peristiwanya, kalimatnya, waktu relatifnya ("2 jam lalu"),
dan batang aksen 2 dp di tepi kiri untuk yang belum dibaca, jadi keadaannya
terbaca dari bentuk, bukan dari warna saja. Keadaan kosong memakai ikon redup
beserta kalimat yang menyebut sebabnya, bukan cuma sepotong teks. Kakinya
tetap satu jalan ke "Lihat semua aktivitas".

Jumlah yang dihitung dan yang tampil sengaja cuma lima entri terbaru di panel;
sisanya lewat halaman riwayat, jadi panelnya tetap ringkas dan tidak menyerupai
halaman penuh.

## Layar

Layar Cari dan Pengaturan memakai satu kerangka isi: kolom maksimum 1152 dp
yang dipusatkan, jarak sisi 16 dp di lebar 480 dp ke bawah dan 24 dp di
atasnya, jarak atas 24/32 dp, jarak bawah 48/64 dp, dan judul 30 sp bold
dengan tinggi baris 37,5 sp serta letter-spacing −0,02 em. Kerangka ini sengaja
tidak disatukan dalam kode: kedua layar harus tampak identik, tetapi satu layar
tidak boleh ikut bergeser saat layar lain diubah.

Halaman Pengaturan isinya beberapa kontrol. Di kanan judul ada pemilih bahasa:
tombol sekunder bersudut 8 dp berisi ikon bahasa 16 dp, kode bahasa, dan chevron
14 dp yang berputar saat menunya terbuka; area sentuhnya 48 dp walau kotak
visualnya sekitar 32 dp. Area kode bahasanya 28 dp tetap dan rata tengah, jadi
tombolnya tidak berubah bentuk saat kode berganti antara EN, ID, dan KO.
Menunya tumbuh ke bawah, rata kanan dengan tombol, dan lebarnya mengikuti opsi
terpanjang. Di bawah label "Slot tengah" ada pemilih isi slot: baris pemicu
berisi mark 24 dp dan nama opsi, lalu panel yang naik dari dasar layar (bottom
sheet) dengan tirai gelap 60%, sudut atas 12 dp, dan lebar maksimum 544 dp.
Kepala panelnya bertuliskan "Pilih isi slot tengah" beserta tombol tutup, lalu
grid dua kolom berisi empat kartu (mark 28 dp, nama 14 sp, keterangan dipangkas
dua baris). Pilihan slot hanya tersimpan sebagai keadaan layar; navbar belum
ikut berubah.

Di bawahnya ada bagian "Ingat" berisi dua saklar: "Halaman terakhir" dan "Posisi
gulir". Seluruh barisnya bisa ditekan, bukan cuma kotak saklarnya, dan tingginya
dipatok minimal 48 dp. Keterangan kecil di bawah tiap judul menjelaskan bedanya.
Keadaan saklar disimpan di `SetelanIngat` dan langsung berlaku tanpa restart.

### Tempat terakhir

Membuka Rout lagi mengembalikan pemakai ke tempat terakhirnya, bukan selalu ke
Beranda. Tab navbar, halaman Running Man, dan urutan klipnya dicatat di simpanan
preferensi (`LokasiTerakhir`) setiap berubah, lalu dibaca lagi saat aplikasi
dibuka. Yang disimpan hanya nama tempat, bukan isi halamannya.

Fitur ini bisa dimatikan lewat saklar "Halaman terakhir" di Pengaturan dan
menyala secara bawaan. Saat mati, tempat tersimpan tidak dibaca maupun ditulis,
jadi aplikasi selalu mulai di Beranda dan halaman Running Man kembali ke index;
nilai lama dibiarkan supaya menyalakannya lagi tidak menghilangkan apa pun.

Halaman yang butuh data bawaan tidak dipulihkan apa adanya: pemutar dan halaman
tonton Viu yang membawa daftarnya jatuh ke halaman induknya, supaya membuka
aplikasi tidak menahan pemakai di layar tanpa isi. Halaman riwayat aktivitas
tidak ikut diingat, jadi selalu mulai tertutup. Kartu notifikasi Viu tetap
menang: menekannya langsung membuka halaman Episode by.viu dan menimpa tempat
tersimpan.

### Pengingat tayang

Rout mengingatkan saat episode Running Man tayang lewat satu alarm di jam
tayangnya, bukan lewat kabar dari server. Jam tayangnya dihitung dari jadwal SBS
yang sama dengan kartu beranda, lalu diubah ke waktu Korea `Asia/Seoul` supaya
zona HP tidak ikut menggesernya.

Pengingatnya dipasang dari lonceng di kanan baris tanggal dan waktu pada kartu
"Tayang berikutnya" di beranda Running Man: satu tekanan memasang, tekanan
berikutnya melepas. Loncengnya sengaja di kartu itu dan bukan di layar
Pengaturan, karena di situlah tanggal tayangnya terlihat, jadi pengingatnya
dipasang tepat untuk episode yang sedang dibaca. Tidak ada aset baru: loncengnya
ikon yang sama dengan lonceng header. Keadaannya dibaca dari bentuknya, lonceng
berisi berwarna aksen saat terpasang dan lonceng garis sewarna teks keterangan
saat belum, dan perannya diminta `toggleable` supaya pembaca layar menyebut
keadaan beserta tindakannya, bukan cuma tindakannya. Modul `:running-man` tidak
mengenal alarm maupun simpanan app, jadi keadaan dan tindakannya masuk sebagai
parameter dari `app`, dan jadwal yang dipasang ikut dari kartunya, bukan dibaca
ulang di sana.

Loncengnya menyala bawaan: saat aplikasi dibuka, pengingat episode terbaru
dipasang sendiri dari jadwal yang baru dibaca, jadi pemakainya tidak perlu
menekan loncengnya lebih dulu. Membuka aplikasi sekaligus menimpa waktu alarmnya
dengan jadwal terbaru, sama seperti yang terjadi saat loncengnya ditekan. Pilihan
pemakai untuk melepasnya disimpan di berkas preferensi tersendiri
(`PilihanPengingat`), bukan menumpang di berkas waktu alarmnya: berkas waktu itu
ikut dihapus saat pengingatnya dibatalkan, jadi menumpang di sana membuat "mati"
tak bisa dibedakan dari "belum pernah dipasang". Karena itu lonceng yang dimatikan
tetap mati saat aplikasi dibuka lagi, sampai pemakainya menyalakannya sendiri.
Jadwal yang jam tayangnya sudah lewat dilewati, bukan dipasang: jadwal hari ini
tetap bertanggal hari ini walau jamnya sudah lewat, dan alarm dengan waktu lampau
langsung berbunyi sehingga akan terulang tiap aplikasi dibuka sampai harinya
berganti.

Saat alarmnya berbunyi, penerimanya menampilkan kartu notifikasi lalu memasang
alarm minggu depan dari waktu itu sendiri, tanpa membaca jaringan lagi, karena
tayangannya mingguan dan Seoul tidak memakai daylight saving. Alarm tidak
bertahan melewati HP yang dimatikan, jadi waktunya disimpan di berkas preferensi
dan dipasang ulang oleh penerima siaran saat HP menyala lagi. Kalau HP-nya lama
mati sampai waktunya lewat, tanggalnya dimajukan per minggu beserta nomor
episodenya.

Notifikasinya dikirim lewat satu kanal bernama "Pengingat tayang" dengan tingkat
gangguan tinggi, supaya kartunya muncul sekilas di layar, bukan cuma mengendap di
panel notifikasi. Kanal di sistem tidak bisa diubah lagi setelah dibuat, jadi
kanalnya dinamai khusus pengingat tayang, bukan nama umum. Ikon kecilnya memakai
crosshair yang sama dengan merek di header, ditambah huruf R di tengahnya
(`ic_crosshair_r`), supaya di status bar kartunya langsung terbaca sebagai Rout
dan bukan sekadar lingkaran. Menekan kartunya membuka aplikasi.

Izinnya tiga, dan ketiganya berdiri di manifes `:app`. `POST_NOTIFICATIONS`
diminta saat aplikasi dibuka, lalu sekali lagi saat pengingatnya baru dipasang;
sejak episode baru Viu menyusul, ada dua notifikasi Rout, dan keduanya memakai
izin yang sama.
`RECEIVE_BOOT_COMPLETED` dipakai penerima siaran untuk memasang ulang pengingat
setelah HP menyala. `SCHEDULE_EXACT_ALARM` yang paling merepotkan: di Android 13
ke atas izin ini tidak diberikan otomatis dan tidak bisa diminta dari dalam
aplikasi, jadi kalau pemakainya memasang pengingat tanpa izin itu, muncul pesan
sebentar yang menyebutkan bahwa pengingatnya bisa telat dan izinnya ada di
pengaturan "Alarm dan pengingat" milik Android. Tanpa izin itu alarmnya tetap
berbunyi dengan `setAndAllowWhileIdle`, tetapi bisa telat sampai sekitar satu jam
di perangkat yang sedang tidur.

### Episode baru Viu

Rout juga memberi tahu begitu episode baru Running Man muncul di Viu, dan bagian
ini tidak perlu dinyalakan: kartunya menyusul sendiri. Sumber waktunya sama
dengan pengingat tayang, yaitu jadwal tayang SBS, karena Viu mengunggah episode
baru beberapa jam sampai sehari setelah tayang di Korea. Jendelanya dibuka 36 jam
sejak jam tayang, dan di dalamnya daftar Viu diperiksa tiap 6 jam. Di luar
jendela itu tidak ada pemeriksaan sama sekali, jadi jaringan dan baterai tidak
terpakai sepanjang minggu hanya untuk menunggu satu episode. Setelah episodenya
ketemu, atau setelah 36 jam lewat tanpa apa-apa, jendelanya ditutup dan menunggu
tayang berikutnya.

Yang menentukan "baru" adalah catatan nomor episode terbesar yang sudah diketahui
di perangkat. Catatan itu ditulis dua pihak: pemeriksa latar belakang saat
menemukan nomor yang lebih besar, dan halaman Episode by.viu setiap kali daftarnya
dibuka. Pemeriksaan pertama sengaja hanya mencatat tanpa mengirim kartu, supaya
episode yang sudah ada sebelum bagian ini pernah jalan (termasuk yang sudah
ditonton pemakai) tidak disebut baru.

Alarmnya sengaja alarm tidak-tepat. Ketepatan jamnya tidak penting di sini, dan
dengan begitu izin `SCHEDULE_EXACT_ALARM` tidak dibutuhkan; titik periksa selalu
jatuh pada kelipatan 6 jam dari jam tayang, bukan dari pemeriksaan terakhir,
supaya membuka aplikasi berkali-kali tidak mempercepat pemeriksaannya. Penerima
siarannya juga mendengar HP menyala dan memasang ulang jendelanya, karena
alarmnya hilang saat HP dimatikan.

Notifikasinya memakai kanal sendiri, "Episode baru Viu", dengan tingkat gangguan
menengah. Terpisah dari kanal pengingat tayang supaya pemakai bisa mematikan
salah satunya saja, dan menengah karena kartunya tidak perlu menyergap layar
seperti pengingat tayang yang waktunya memang ditunggu. Ikon kecilnya sama
dengan kartu pengingat tayang, crosshair berhuruf R. Menekan kartunya membuka
halaman Episode by.viu langsung, bukan sekadar membuka aplikasi: kartunya sendiri
yang menyebut halaman itu, jadi tekanan atasnya sampai ke sana. Sumber daftar dan
model episodenya tidak disentuh sama sekali; pemeriksanya memakai jalur data Viu
yang sudah ada.

### Riwayat aktivitas

Notifikasi Rout meninggalkan jejak. Setiap kartu yang benar-benar tampil dicatat
ke simpanan preferensi berikut jenis peristiwanya dan nomor episodenya, bukan
kalimat jadinya, supaya entri lama ikut benar saat kalimatnya kelak berubah.
Daftarnya dibatasi 50 entri dan yang baru duduk di depan. Lonceng di header
membuka ringkasan lima entri terbaru beserta kaki "Lihat semua aktivitas",
sedangkan angka belum dibaca dihitung dari seluruh daftar, bukan dari yang
tampil di panel. Karena yang dicatat cuma peristiwa yang diumumkan, riwayat ini
tidak menyimpan halaman mana yang dibuka: itu akan jadi pelacak tanpa ada yang
memintanya.

Halaman riwayat menampilkan seluruh daftar, dikelompokkan per tanggal ("Hari
ini", "Kemarin", lalu tanggalnya), dengan chip saringan jenis peristiwa
(Semua, Tayang, Viu). Chip itu kotak visualnya 32 dp tetapi area sentuhnya 48
dp, dan hanya muncul kalau ada isinya. Keadaan kosong dibedakan antara belum ada
riwayat sama sekali dan tidak ada hasil di saringan yang sedang dipilih, supaya
pemakainya tahu harus memilih Semua atau memang belum ada catatan.

Tiap barisnya bisa digeser ke kiri untuk dihapus, dan karena geser saja tidak
terjangkau pembaca layar, barisnya juga membawa aksi khusus "Hapus aktivitas
ini" yang bisa dipanggil TalkBack. Ada pula tombol "Hapus semua riwayat" di
bawah daftar yang memunculkan dialog konfirmasi lebih dulu, sebab tindakan itu
tidak bisa dibatalkan.

Seluruh entri ditandai terbaca saat halaman itu dibuka, bukan saat panel
loncengnya dibuka: yang tampil di panel cuma ringkasan, dan angka yang hilang
sebelum isinya terbaca tidak memberi kabar apa-apa. Halaman itu tinggal di dalam
shell dan ditutup lewat tombol kembali sistem, jadi navbar tidak bertambah satu
slot.

Di beranda ada kartu "Uji notifikasi" sementara: dua tombol yang menampilkan
kartu contoh pengingat tayang dan episode baru Viu lewat jalur yang sama dengan
notifikasi aslinya, supaya kanal dan riwayatnya bisa dicoba tanpa menunggu
jadwal tayang. Kartu itu peralatan uji dan akan dilepas setelah tidak dipakai.

### Running Man

Bagian Running Man berdiri sebagai modul Gradle sendiri (`:running-man`, paket
`com.rout.app.runningman`) dan tidak mengimpor apa pun dari modul `app`. Modul
memuat teks, drawable, dan kerangka halamannya sendiri karena hampir semua
komponen `app` bertanda `internal`. Perpindahan antar halaman memakai keadaan
rute di dalam modul plus tombol kembali sistem, jadi `app` hanya memanggil satu
pintu masuk dan navigasinya tidak menyentuh slot navbar.

Kerangka isi tiap halaman mengulang angka yang sama dengan layar lain (kolom
maksimum 1152 dp, jarak sisi 16/24 dp, jarak atas 24/32 dp, jarak bawah 48/64 dp,
judul 30 sp bold). Angkanya ditulis ulang di dalam modul, bukan disatukan dengan
kerangka layar Cari dan Pengaturan, supaya perubahan di satu tempat tidak
menggeser yang lain.

Sepuluh halaman itu: beranda, info acara, daftar episode, halaman menonton,
daftar klip, satu klip, daftar episode Viu, pemutar episode Viu, Arsip SBS, dan
pemutarnya. Halaman Viu dan SBS dipisah dari daftar episode Running Man
biasa karena sumbernya beda: jadwal dan arsip Running Man datang dari SBS,
sedangkan daftar episode Viu datang dari Viu. Beranda menaruh tiga pintasan
episode berdampingan di bagian Daftar Episode: kartu "Arsip Episode" ke daftar
abyss, kartu "Viu" ke daftar Viu, dan kartu "Arsip SBS" ke arsip resmi SBS.
Ketiganya berbobot sama, karena semuanya sumber setara dan bukan sumber utama
dengan tambahan, dan tingginya disamakan supaya kartu yang isinya lebih pendek
tidak terlihat setengah jadi.
Info acara
tidak lagi sebaris dengan pintasan episode: kartunya sendiri, selebar penuh,
tepat di bawah pil rekap episode, karena isinya soal acaranya dan bukan soal
daftar tontonan. Daftar Viu dibaca hanya saat halamannya dibuka, bukan ikut
dibaca saat beranda Running Man dibuka, supaya beranda tidak menunggu dua
sumber jaringan sekaligus.

Klip Running Man tidak lagi contoh: daftarnya diambil dari arsip klip SBS yang
sama seperti dipakai halaman klip SBS sendiri, seratus baris tiap kali digulir,
dengan thumbnail 16:9 aslinya yang jatuh ke kotak ikon putar saat gambarnya
belum turun atau gagal. Urutannya tiga, Terbaru, Terlama, dan Terpopuler, dan
ketiganya diteruskan ke SBS, bukan dihitung ulang di HP. Satu klip diputar di
dalam aplikasi: halaman satu klip memuat pemutar berbagi milik SBS di sebuah
WebView, lengkap dengan kendali putar, mutu, dan layar penuhnya sendiri. Untuk
peramban mobile pemutar SBS sengaja menunggu ketukan dan memasang iklan, jadi
di sini klipnya dimulai sendiri dan iklannya dilewati lewat alamat `noad`.
Tombol "Buka di SBS" tetap ada di bawahnya, jadi kalau pemutarnya menolak
jalan, jalan itu masih tersedia. Halaman info acara tidak lagi contoh:
ringkasan resmi SBS, 12 anggota beserta sapaan, deskripsi, dan riwayat kariernya
disalin dari halaman info rout-web, dan fotonya diambil dari CDN SBS serta
Wikimedia. Dua anggota yang fotonya cuma ada di repo rout-web ikut dibundel, dua
foto berlisensi Creative Commons mencantumkan kredit fotografernya, dan selama
gambarnya belum turun atau gagal, foto jatuh ke mark huruf pertama nama supaya
barisnya tidak pernah kosong dan tingginya tidak berubah.
Tombol buka halaman klip dan tombol cadangan
di bagian live membuka tautan di aplikasi lain lewat `Intent.ACTION_VIEW`; kalau
tidak ada aplikasi yang bisa membukanya, muncul pesan singkat. Karena Rout hanya
punya satu aksen cyan, tanda status memakai aksen `primary` dengan latar 10% dan
tidak ada warna sukses tersendiri. Jadwal tayang tidak lagi contoh: nomor dan
tanggalnya diambil dari menu 다시보기 SBS, dengan lantai cadangan yang disimpan di
basis data supaya kartunya tetap berisi angka saat jaringan gagal.

Halaman Viu juga bukan contoh, dan pemberitahuan data contoh yang dulu ada di
kaki setiap halaman Running Man sudah dibuang. Daftarnya diambil dari API Viu
yang sama seperti yang dipakai halaman
Viu sendiri (tiga seri musim 2024 sampai 2026, seratus episode), dikelompokkan
per tahun, dan episodenya diputar di dalam Rout lewat pemutar Media3. Episode
gratis dibuka dengan token tamu, episode berbayar dengan token akun yang dipinjam
dari cookie sesi `WebView`, dan yang alirannya gagal dibaca ditonton lewat
`WebView` yang membuka halaman episode di Viu. Di jalur `WebView` itu kendali
putar, mutu, dan suaranya tetap milik Viu, dan pendaftaran Viu di `WebView`
tersebut ikut terbawa karena kukinya dipakai bersama.
Daftarnya diunduh ulang setiap kali halaman dibuka supaya episode baru ikut
terlihat, dan hasil terakhir ditahan di memori hanya sebagai cadangan saat
jaringan gagal. Dua hal karena itu selalu ikut segar: pil jumlah episode dan
satu baris jangkauan nomor (episode paling lama, tanda hubung, paling baru)
tepat di bawahnya.

Halaman daftar Viu memakai kerangka isi yang sama dengan halaman lain, lalu
ditambah dua hal yang tidak ada di tempat lain. Pertama, judul tahun menempel
di atas saat daftar digulir dan bisa diketuk untuk menutup atau membukanya;
jumlah episode selalu ikut tertulis di sebelah tahun dan chevron menunjuk ke
bawah saat terbuka dan ke kanan saat tertutup, jadi keadaannya tidak
bergantung warna. Kedua, kotak cari dipaku di kaki halaman dan naik di atas
papan ketik memakai tinggi keyboard yang sudah dikurangi tinggi area bawah
layar, sama seperti panel pencarian di app. Kotak itu memakai jarak samping yang
sama dengan baris daftar di atasnya (16 dp di layar sempit, 24 dp di layar
lebar), jadi tepinya sebaris, bukan lebih melebar. Kotak itu menyaring nomor, judul,
dan tahun tanpa peduli besar-kecil huruf; saat ada kueri, daftarnya jadi datar
tanpa judul tahun supaya hasilnya tidak tersembunyi di balik tahun yang
tertutup, dan bagian judul yang cocok dicetak tebal beraksen. Satu baris status
di atas kotak menyebut jumlah episode, jumlah hasil, atau jumlah yang sedang
tampil di antara tahun yang tertutup. Baris episodenya sendiri tetap menulis
"Episode N" ditambah tanggal dan durasinya, dengan sampul Viu di kiri; judul
penuh dari Viu ikut tersimpan dan ikut dicari, tetapi tidak ditampilkan karena
nomor sudah cukup di baris itu.

Menonton episode Viu berjalan di dalam shell, jadi header dan navbar Rout tetap
tampil selama videonya jalan, sama seperti halaman menonton abyss. Episode gratis
diputar Rout sendiri dengan pemutar Media3 yang sama seperti abyss: halaman
menontonnya memakai kerangka yang sama (tombol kembali, judul "Episode N", kotak
16:9 tetap di atas, isi bergulir di bawahnya), dan mutu gambar diambil dari
`stream.airplayurl` pada jawaban `/playback/distribute` Viu. Token tamu diminta
tanpa akun untuk isi gratis, dan tiap master playlist sudah membawa track
subtitlenya, jadi panel subtitle Rout bisa dipakai apa adanya; bahasanya dipilih
Indonesia lebih dulu karena yang bertanda default di HLS Viu adalah Inggris.
Episode berbayar dibuka dengan token akun yang dipinjam dari cookie sesi
`WebView`: permintaan `distribute` yang membawa token itu diterima, sedangkan
tanpa token Viu menjawab "Access violated". Kunci HLS-nya tidak menuntut akun,
jadi sisa pemutarannya sama seperti episode gratis. Episode yang alirannya gagal
dibaca mundur ke jalur `WebView` yang membuka halaman episode di Viu, supaya
tidak ada yang hilang dibanding sebelum pemutar Media3 dipakai. Di jalur
`WebView`, kendali putar, mutu, dan suaranya tetap milik Viu, dan pendaftaran Viu
ikut terbawa karena kukinya dipakai bersama.

Di bawah gambarnya ada isi yang bisa digulir: kartu episode yang sedang diputar,
tombol "Buka di Viu", tombol episode sebelum dan sesudah, lalu daftar episode lain
bersampul. Menekan episode lain menukar episode di layar yang sama, dan daftar
episode dibawa dari halaman Episode by.viu lalu ditahan di keadaan rute, jadi
pemutarnya tidak mengunduh ulang dari Viu. Di jalur cadangan `WebView`, panel yang
sama ditempel tepat di bawah gambar, dengan titik atasnya diukur dari halaman
(rasio bawah video dikali tinggi `WebView`); kalau sisanya terlalu sempit, misalnya
saat layar mendatar tanpa layar penuh, panelnya disembunyikan dan yang tampak cuma
videonya.

Halaman Viu menolak `WebView` yang menandai dirinya sendiri, jadi di jalur cadangan
ada layar sapaan (sampul, nomor episode, "Menyiapkan pemain…") yang menutup layar
sampai penanda kesiapan dari skrip fokus datang, dengan batas waktu sebagai jaring
pengaman. Skrip fokus itu juga menyembunyikan bagian halaman di luar pemutar, jadi
yang tampak cuma videonya. Gambarnya dibuat 16:9 selebar layar, dan posisinya tidak
diatur Rout: halaman Viu sudah menaruh kotak pemutarnya lewat aturannya sendiri
(`position:fixed` dengan jarak 56 px dari puncak dokumen), tepat seperti yang dipakai
pemutar ViuSub. Yang ditambal cuma tingginya, sebab wadah pemutar terukur nol setelah
pemutus rasionya dilepas saat pemain terpasang: rantai dari zona pemutar sampai ke
`video` diberi lebar penuh, dan videonya diberi rasio 16:9, jadi wadahnya terisi dan
lapisan pemain yang menempel padanya jatuh tepat pada gambar. Satu hal wajib dijauhi
di sini: satuan `vh`. Di `WebView` Rout, `100vh` halaman ini terukur nol, dan
`max-height` nol mematikan gambarnya sementara suaranya tetap jalan. Karena itu tinggi
zona diambil dari pasangan `top` dan `bottom`, `max-height` dibiarkan `none`, dan
tinggi dijadikan jaring pengaman terakhir kalau wadahnya tetap nol.

Layar cadangan itu memakai skema gelapnya sendiri (`TemaPemutarViu`), sebab isinya
berlatar hitam dan tema terang aplikasi tidak terbaca di sana; komponen bersama
dipakai di bawah skema itu supaya kartu, tombol, dan labelnya tampil benar di atas
hitam. Permintaan layar penuh dari halaman ditangani dengan menempelkan view videonya
ke dekor jendela, satu lapis di atas seluruh isi layar, karena view itu tidak bisa
ditaruh di dalam Compose. Di jalur Media3, layar penuh ditangani jendela dialog Rout
sendiri, sama seperti abyss.

### Arsip SBS

Bagian "Daftar Episode" di beranda berisi tiga kartu kategori yang setara: Arsip
Episode, Viu, dan Arsip SBS. Kartu terakhir adalah pintu masuk arsip dari
sumbernya, SBS. Bedanya dengan Arsip Episode: abyss adalah salinan dengan subtitle
Indonesia, sedangkan berkas SBS adalah videonya apa adanya dari SBS. Pintunya
sengaja ditaruh di beranda, bukan di kepala daftar abyss, karena sumbernya
pilihan yang berdiri sendiri, bukan tambahan di dalam daftar abyss.

Halamannya (`running-man/.../sbs/`, data di `data/.../sbs/vod/`) memakai kerangka
Rout yang sama dengan daftar lain: judul, sub, pil jumlah, jangkauan nomor, dan
catatan asal video. Karena arsipnya berjalan dari 2010 sampai sekarang, daftarnya
dikelompokkan per tahun dan tiap tahun bisa ditutup-buka; kotak cari di kaki
halaman mendatarkan hasilnya. Judul tahunnya satu komponen bersama dengan daftar
Viu (`ui/JudulTahun.kt`), jadi bentuk dan labelnya tidak bisa berbeda. Barisnya
memakai sampul asli SBS, dengan jatuhan kotak bernomor yang sama seperti baris
lain, dan nomor episodenya ditulis tiga digit (`nomorTiga`), sama seperti daftar
abyss sampai daftar klip. Judul Korea-nya dipangkas satu baris supaya tinggi
barisnya seragam walau judulnya panjang; judul lengkapnya ada di kartu keterangan
layar menonton. Episode khusus jadi satu-satunya pengecualian: barisnya
bertuliskan "Spesial", bukan nomornya.

Episode yang tidak gratis diberi label kecil "Pratinjau": di Rout yang bisa
diputar cuma cuplikan satu menitnya. Penandanya datang dari `free` di daftar
arsip, dan itu cuma petunjuk, bukan keputusan. Empat episode di ujung 2025
(nomor 780 sampai 783) ditandai gratis padahal jawaban detailnya berbayar, jadi
label satu-dua baris di sekitar batas itu bisa meleset. Karena itu batasnya
ditambal: baris gratis pertama versi daftar dan beberapa baris sesudahnya
ditanyakan ke jawaban detail sampai ketemu baris yang benar-benar gratis, dan
yang ternyata berbayar ikut ditandai. Pemeriksaannya beberapa permintaan yang
tidak perlu ditunggu daftarnya: halaman menampilkan daftar lebih dulu, lalu
penandanya menyusul. Batas pemeriksanya enam belas baris; kalau penanda daftarnya
meleset lebih jauh dari itu, yang sudah diperiksa tetap ditandai dan selebihnya
dibiarkan. Meleset di tengah arsip tidak ikut ditambal: itu butuh memeriksa
seluruh daftar satu per satu. Yang benar-benar menentukan tetap jawaban detail
saat episodenya dibuka. Arti labelnya dijelaskan di kepala halaman, bukan cuma
di barisnya atau di layar menonton: satu catatan kecil di bawah catatan asal
video menyebutkan bahwa episode bertanda itu hanya bisa diputar cuplikan satu
menitnya, dan episode penuhnya ada di arsip resmi SBS.

Soal episode khusus itu bukan hiasan. SBS memakai ulang nomor kecil untuknya:
nomor 1 dipakai episode pertama 2010 dan episode khusus 2022, nomor 3 dipakai
episode 2010 dan episode khusus 2025. Kalau nomornya tetap ditulis, mencari "001"
memunculkan dua episode berbeda dan pemakainya tidak bisa tahu mana yang dimaksud.
Jadi baris episode khusus ditulis "Spesial" tanpa nomor, nomornya tidak ikut
dicari, dan sebagai gantinya kata "Spesial" itu sendiri yang bisa dicari: judul
aslinya berbahasa Korea, dan nomornya justru menyesatkan.

Daftarnya diunduh ulang tiap kali halaman ini dibuka, satu permintaan untuk
seluruh arsip lewat endpoint yang dipakai aplikasi resmi SBS (`sbs_vodalllist`),
yang juga menyebut penanda episode khusus itu. Arsip yang kosong dianggap gagal:
arsip Running Man yang benar tidak pernah kosong, dan bentuk jawaban yang berubah
lebih baik jatuh ke salinan memori daripada tampil sebagai daftar kosong yang
membingungkan. Hasil terakhir ditahan di memori saja sebagai cadangan, tidak
ditulis ke disk: yang dibutuhkan cuma dibaca ulang dari jaringan, dan berkas
daftar di disk menambah yang harus dijaga tanpa mengubah apa pun yang dilihat
pemakai.

Dua hal yang sama dengan Arsip Episode dan Episode by.viu ikut berlaku di sini.
Posisi gulir daftarnya diangkat ke layar induk, jadi kembali dari pemutar tidak
melempar pemakai ke atas daftar, dan ikut disimpan ke disk lewat saklar "Posisi
gulir". Baris yang terakhir dibuka bertanda R "Terakhir" seperti di dua daftar
itu, dengan `mdaId` sebagai penandanya: satu nomor episode bisa punya beberapa
entri di arsip SBS, jadi nomornya tidak cukup untuk memisahkannya.

Arsipnya jauh lebih panjang dari satu layar, jadi di pojok kanan bawah ada tombol
kembali ke atas. Tombolnya muncul begitu daftarnya bergerak, sama ambangnya dengan
daftar Arsip Episode, dan ia duduk di atas kotak cari supaya tidak menutupinya.
`RunningManLazyPage` menerima `backToTop` untuk ini; daftar Viu memakai kerangka
yang sama tetapi belum menyalakannya.

Selain posisi gulir yang diangkat itu, episode yang terakhir ditonton dinaikkan lagi
ke layar begitu kembali dari pemutar (`sbs/IndeksSbs.kt` menghitung barisnya), dan
barisnya diletakkan di tengah layar, bukan menempel di tepi atas: judul tahun
menempel di sana dan akan menutupi barisnya. Di ujung arsip barisnya hanya bisa
sejauh yang halaman izinkan: episode terbaru berhenti di atas, episode paling lama
di bawah. Yang dinaikkan adalah episode yang terakhir ditonton, termasuk yang
ditukar di dalam pemutar. Alasannya kotak cari dan tahun yang ditutup tidak ikut
bertahan saat halamannya dilepas: pemakai bisa mencari satu nomor, menontonnya,
lalu kembali dan mendarat tepat di episode itu, bukan di ujung atas arsip yang
panjang. Lompatannya sekali saja, jadi membuka Arsip SBS dari beranda tanpa
menonton apa pun tetap memakai posisi gulir yang tersimpan.

Daftar yang dioper ke layar menonton selalu seluruh arsip, termasuk saat episode
dibuka dari hasil pencarian. Layar menonton menyusun episode sebelum, sesudah, dan
bagian "Episode lain" dari daftar itu; kalau yang dioper cuma hasil pencarian, satu
kecocokan saja sudah menghapus ketiganya. Daftar Viu diperlakukan sama.

Pemutarannya lewat `LayarPemutar` yang sama dengan abyss dan Viu: aliran HLS SBS
dibaca Rout sendiri lewat Media3 dengan perujuk `RefererSbs`. Tiap episode
diminta pada dua kode mutu (720p lalu 480p) yang dijalankan bersamaan, lalu label
yang sama dibuang saat digabung: episode lama menjawab satu mutu untuk kedua
permintaan, dan episode baru menjawab 1080p untuk keduanya. SBS kadang mengenal
episodenya tetapi menolaknya (`service_yn` bukan `Y`), dan keadaan itu
ditampilkan apa adanya sebagai keterangan, berbeda dari kegagalan jaringan yang
bisa dicoba lagi. Tidak ada cadangan WebView di dalam Rout: tombol cadangan
pemutar membuka arsip resmi SBS di peramban.

Episode yang berbayar cuma dilayani sebagai cuplikan satu menit, dan keadaan itu
dituliskan sebagai keterangan di bawah pemutar, lengkap dengan tombol "Buka di
SBS": episode penuhnya memang hanya bisa ditonton di sana. Keterangan itu muncul
dari jawaban detail saat episodenya dibuka (`SbsVodRepositori.aliran`), bukan dari
label di daftar, jadi cuplikan tidak pernah tampil seolah episode utuh.

Bentuk kartu pintunya sama dengan dua kartu kategori di sebelahnya: ikon di kotak
lembut, judul 16 sp, keterangan 13 sp sampai dua baris, latar `surfaceContainer`
bergaris `outlineVariant`, sudut 12 dp. Ketiganya diberi bobot sama dan tingginya
disamakan `IntrinsicSize.Min`, jadi tidak ada yang terlihat sebagai sumber utama
atau tambahan. Teksnya sengaja tidak diredupkan: peredupan menurunkan kontras di
bawah 4,5:1, sedangkan keadaannya tetap terbaca dari bentuk dan ikonnya. Dialnya
tetap ENERGY 2 / RHYTHM 2 / MOTION 1: tidak ada gerak maupun warna baru.

### Sampul dan lencana episode abyss

Baris daftar episode abyss memakai sampul aslinya kalau abyss punya. Sampulnya
diturunkan dari alamat pemutarnya: abyss memberi poster berkas video dengan id
yang sama seperti videonya, di `img.freeimagecdn.net`, dan tanpa header `Referer`
bermuatan ranah abyss (Cloudflare menolak dengan 403). Tidak ada kolom basis data
baru untuk ini, id berkasnya cukup dibaca dari alamat pemutar yang sudah
tersimpan. Abyss tidak membuat poster untuk sebagian berkas. Untuk berkas
seperti itu, Rout mengambil satu bingkai dari videonya sendiri: satu titik acak
antara 3% dan 95% durasi, dibaca lewat `MediaMetadataRetriever` dengan perujuk
yang sama seperti posternya, lalu diperkecil dan disimpan permanen di
`filesDir`, jadi sekali jadi tidak dibuat ulang. Kalau poster maupun bingkai
videonya gagal, baris abyss tidak jatuh ke kotak kosong: kotaknya
berisi mark play bergaris aksen cyan dengan huruf R yang juga cyan, jadi
marknya satu warna. Segitiganya sengaja tidak diisi penuh, sebab cyan di atas
bidang abu cuma 2,1:1 di tema gelap dan 1,1:1 di tema terang; di dalam garis
segitiga, R duduk di atas latar kotak, dan di situ cyan lolos 4,5:1 di kedua
mode. Tidak ada gambar yang ditebak, marknya sama untuk semua
episode seperti itu, dan tinggi barisnya tetap sama seperti kotak sebelumnya,
jadi judul tidak bergeser. R-nya duduk di titik berat segitiga, bukan di tengah
kotak, supaya terlihat seimbang di bentuk yang runcing ke kanan; mark ini mark
Rout, beda dari lencana R "Awal Cerita" yang menempel di baris meta. Kotak
pengganti di luar baris abyss, termasuk Viu, tetap kotak bernomor.
Pemuat gambarnya satu berkas bersama dengan sampul Viu: `HttpURLConnection`
dengan `LruCache`, tanpa pustaka pihak ketiga, yang berbeda cuma perujuknya.
Bingkai videonya dimuat berkas terpisah (`BingkaiVideo.kt`), sebab butuh
membongkar halaman pemutar dan membaca frame, bukan sekadar mengunduh gambar.

Nomor episodenya tidak cuma duduk di dalam kotak pengganti. Setiap baris abyss
menaruh nomor itu sebagai pil monospace 10 sp tepat di atas judul, beraksen cyan
seperti label, sebab tanpa itu baris yang sampulnya tampil jadi sulit dibedakan:
judul dan tanggalnya sama semua. Karena nomornya sudah dibawa pil, kotak
pengganti di baris abyss tidak lagi menulis nomornya sendiri. Baris Viu tidak
ikut berubah: kotak penggantinya tetap bernomor, dan tidak ada pil di atas
judulnya.

Subtitle di abyss menempel ke id berkas videonya, bukan ke folder, jadi subtitle
yang diunggah lewat menu Subtitle di dashboard muncul sendiri sebagai track di
pemutar tanpa ubah kode pemutarnya. Baris episode yang berkasnya bersubtitle
diberi lencana `SUB`: pil netral 10 sp di depan penanda mutu, bukan aksen, sebab
ini metadata berkasnya dan bukan keadaan yang perlu diperhatikan. Statusnya
disimpan di baris episode, diperiksa saat foldernya dibuka ulang, dan diperiksa
ulang sekelompok untuk episode yang belum berlencana paling cepat sekali per jam.

Satu pengerasan menyertainya: kalau ada berkas berakhiran video di folder
episode, hanya berkas itu yang dihitung saat memilih episodenya. Sebelumnya
berkas dengan waktu ubah terbaru selalu menang, dan `.srt` yang ikut diunggah ke
folder episode bisa terpilih sebagai videonya.

### Label episode

Pemakai boleh menempelkan satu label pada tiap episode abyss, dan labelnya
tersimpan permanen. Sebelumnya label hanya hidup selama halaman dibuka, jadi
begitu layarnya ditinggalkan ia hilang; sekarang ia dibaca dan ditulis dari basis
data yang sama dengan daftar episode. Labelnya terpisah dari kolom episode, di
tabel sendiri (`label_episode` per nomor episode), sebab penyegaran abyss menulis
ulang baris episode dengan `INSERT ... REPLACE`; label yang menempel di tabel itu
akan terhapus tiap penyegaran. Daftar label yang bisa dipilih juga disimpan
(`label_tersedia`), jadi label buatan pemakai tidak ikut hilang. Isi bawaannya
`Favorit`, `Belum ditonton`, dan `Sudah ditonton`, ditulis sekali saat halaman
pertama dibuka.

Satu label istimewa berupa tanda huruf R, mark yang sama dengan garis tengah
navbar. Namanya "Awal Cerita": tanda itu menandai episode Running Man yang pertama
kali ditonton, titik mulai pemakai mengenal serinya. Hanya boleh ada satu di
seluruh daftar, jadi tempatnya di tabel `label_r` yang kunci utamanya dipaku di
satu baris. Di episode yang belum memakainya, opsinya tampil sebagai baris biasa
yang diredupkan, dan nomor episode pemakainya tampil sebagai pil nomor penuh
terang di kanan (sisanya yang redup), bukan kalimat "dipakai di episode 729":
bentuknya harus sama dengan baris label
lain supaya panelnya tidak memanjang, dan keterangan lengkapnya hanya dibunyikan
TalkBack. Karena satu episode hanya memuat satu label biasa, susunan yang mungkin
cuma satu dari tiga: satu label, satu label plus R, atau R saja.

Di barisnya, nomor episode, tanda R, dan label duduk sejajar dalam satu baris
kecil di atas judul. Nomornya berdiri sendiri sebagai identitas baris, sedangkan R
dan label berkelompok setelahnya: jarak dari nomor ke kelompok itu 20 dp, dan di
dalam kelompoknya 4 dp. Dengan begitu label jelas bukan bagian dari nomor episode.
Tinggi baris meta ini dijaga tetap walau labelnya belum ada, sebab lencana label
lebih tinggi daripada pil nomor; kalau tidak, judul episode bergeser turun begitu
label dipasang.
Tanpa label, tinggal pil nomornya seperti semula. Dial bagian ini tetap
ENERGY 2 / RHYTHM 2 / MOTION 1: tidak ada gerak baru, dan tanda R memakai latar
aksen penuh supaya beda dari label biasa yang latarnya aksen tipis.

### Terakhir ditonton

Tiap daftar episode menandai satu barisnya: episode terakhir yang dibuka pemakai.
Arsip Episode, Episode by.viu, dan Arsip SBS punya catatannya sendiri
(`TerakhirDitonton`), sebab nomor abyss tidak berarti di daftar Viu dan
sebaliknya, sedangkan SBS menyimpan `mdaId` entrinya. Pencatatannya berdiri
sendiri, tidak ikut saklar "Ingat" di Pengaturan: yang diingat di sini posisi
menonton, bukan halaman yang sedang dibuka.

Catatannya ditulis saat episode dibuka dari daftar, bukan saat videonya benar-benar
jalan: dengan begitu penandanya sudah benar begitu pemakainya kembali ke daftar.
Di pemutar abyss pindah episode juga tercatat, sebab layar menontonnya membuka
episode lewat jalur yang sama dengan daftarnya; di pemutar SBS pindah episode di
dalam pemutar juga menulis ulang catatannya, supaya pemakainya kembali ke episode
yang terakhir ditonton; di pemutar Viu pindah episode di dalam pemutar tidak
menulis ulang catatannya. Nomor yang tersimpan tapi sudah tidak ada lagi di daftar
cukup tidak menampilkan apa-apa, dan penandanya ikut tersaring bersama barisnya
saat halaman sedang dicari.

Bentuk penandanya pil berlatar aksen penuh berisi mark huruf R lalu kata
"Terakhir", ditaruh di sisi kanan kartu: di Arsip Episode di puncak kolom kanan
yang memuat ukuran dan mutu berkas, di daftar Viu dan Arsip SBS di ujung
kanannya. Latar aksen penuh dipakai supaya teksnya lolos kontras di kedua tema,
sama seperti lencana R "Awal Cerita". Bedanya, pil ini bertulisan: R telanjang
tanpa teks gampang disangka penanda Awal Cerita. Kata "Terakhir" dijaga pendek
supaya barisnya tidak memanjang, sedangkan keterangan "Terakhir ditonton" cuma
dibunyikan TalkBack. Baris yang ditandai bertambah tinggi sekitar 20 dp
sendirian, tanpa menggeser baris lain.

### Pencarian Arsip Episode

Arsip Episode memakai kotak cari yang sama dengan daftar Episode by.viu:
komponen `KotakCari` di modul ini, dipaku di kaki halaman lewat slot `bar`
`RunningManPage`, dengan tombol kembali ke atas ikut naik supaya tidak
menutupinya. Isi yang dicocokkan nomor episode, tanggal yang tampil, dan
tahunnya; judulnya sama untuk semua baris, jadi tidak ikut dicocokkan. Satu
baris status di atas kotak menyebut total episode, atau jumlah hasil saat ada
kata kunci. Kata kuncinya sementara: hilang begitu halamannya ditinggalkan, sama
seperti di Episode by.viu, dan tidak ikut fitur "ingat".

### Pemutar Arsip Episode

Berkas episode abyss diputar Rout sendiri di perangkat, lewat Media3 ExoPlayer.
Halaman pemutar abyss dibaca lebih dulu untuk menyusun alamat berkas yang siap
diputar, lalu halaman itu ditinggalkan; sejak titik itu tidak ada lagi WebView
di jalur utama, dan kendali putarnya sepenuhnya milik Rout.

Pembacaan halaman itu ada di modul `:abyss` dan ditulis sendiri di Rout, tidak
mengambil apa pun dari aplikasi lain saat berjalan. Halaman abyss menyimpan
daftar mutu, daftar subtitle, dan nama domain penyimpan berkasnya. Nama
berkasnya disandikan AES-256-CTR: kuncinya MD5 gabungan `user_id`, `slug`, dan
`md5_id` episode, ibu jarinya 16 byte pertama kunci itu, dan token `sora/`
dibentuk dari ukuran berkas yang disandikan lagi lalu dibungkus Base64 dua
lapis. Setiap permintaan berkas membawa perujuk `https://abyssplayer.com/`
supaya server mau melayani, dan perujuk itu disalin ExoPlayer saat alamatnya
dialihkan ke domain lain. Hasil pembacaannya disimpan per episode, jadi pindah
maju-mundur tidak membaca ulang halaman. Subtitle diambil dari
`cdn.iamcdn.net` dengan pola `subtitle/{md5_id}/{slug}.{type}`. Mutu awalnya
720p kalau ada, sebab itu titik seimbang antara tajam dan hemat data.

Satu permukaan gambar ExoPlayer melayani dua mode: kotak 16:9 di halaman
menonton dan jendela layar penuh. Saat layar penuh dipilih dari menu opsi lain,
permukaan yang sudah hidup dipindahkan ke jendela penuh, bukan membuat pemutar
kedua,
sebab dua pemutar berarti dua suara dan putarnya terputus. Layar penuh dipakai
lewat jendela `Dialog` yang memenuhi layar, bukan lapisan biasa: halaman
menonton duduk di dalam kerangka aplikasi yang berheader dan bernavbar, jadi
lapisan biasa tidak akan pernah menutupi seluruh layar. Karena permukaannya
dipindahkan, ia harus dikembalikan ke kotak halaman secara eksplisit saat
layar penuh ditutup.

Gesturnya mengikuti pemutar VLC: geser mendatar untuk melompat dengan rumus
jarak VLC, geser vertikal di sisi kanan untuk volume dan di sisi kiri untuk
kecerahan, ketuk ganda di tepi untuk melompat, dan ketuk ganda di tengah untuk
putar atau jeda. Volume yang diubah gestur adalah volume sistem.
Arah geseran diputuskan setelah jari melewatinya ambang supaya gerakan miring
tidak langsung dikunci ke satu arah. Tahan layar lebih dari 300 md
mempercepat video selama jari masih menempel, ditandai pil kecepatan di atas
tengah, dan kecepatannya kembali ke setelan semula begitu jari dilepas. Selagi
tahan berjalan, geser dimatikan sementara supaya gerakan kecil tidak
membatalkan tahan. Tidak ada cubit, karena tidak dipakai di pemutar ini.
Masing-masing gestur bisa dimatikan, jarak lompatan ketuk ganda dan kecepatan
tahan bisa diatur di panel Setelan pemutar.

Kendalinya lengkap: putar dan jeda, mundur dan maju 10 detik, bar kemajuan
yang bisa digeser di mana saja, waktu berjalan, kecepatan putar, pilihan track
audio, pilihan track subtitle beserta tampilannya, mutu gambar, skala gambar,
orientasi layar, layar penuh, kunci kendali, serta panel galat dengan tombol
coba lagi dan tombol pindah ke pemutar abyss. Kendalinya menutup sendiri setelah empat detik
ketika video berjalan, kecuali saat terkunci atau ada panel terbuka.

Bar kendali disusun seperti pemutar acuan: panel subtitle di kiri, mundur dan
maju 10 detik mengapit tombol putar di tengah, serta orientasi, layar penuh,
dan titik tiga di kanan. Tombol di kiri membuka panel subtitle, yang terbagi
jadi bagian bahasa subtitle dan bagian tampilan subtitle. Tombol titik tiga membuka menu
opsi lain, tempat pilihan audio, mutu gambar, skala gambar, kecepatan putar,
dan setelan pemutar berkumpul. Menu itu disusun seperti menu pemutar acuan:
baris
ringkas berisi ikon, nama pilihan, dan nilai aktifnya, lalu pilihan audio, mutu
gambar, skala gambar, kecepatan putar, dan setelan pemutar dibuka sebagai
subbagian di dalam menu yang sama, lengkap dengan tombol kembali. Dengan begitu
menunya tetap pendek walau daftar mutunya panjang. Subbagian "Setelan pemutar"
mengelompokkan perilakunya jadi Gestur, Tahan cepat, Pemutaran, dan Orientasi:
saklar untuk tiap gestur, penggeser jarak lompatan ketuk ganda dan kecepatan
tahan, saklar melanjutkan dari posisi terakhir, saklar menurunkan mutu saat
gambar tersendat, serta daftar orientasi. Saklar
dan penggeser yang bergantung pada pilihan lain diredupkan saat pilihan
induknya mati. Tombol layar penuh ada di samping kiri
titik tiga, karena itu pintu yang paling sering dicari; pemutar acuan tidak
punya tombol itu sebab layarnya selalu penuh. Skala gambar pindah ke menu demi
ruang bar yang sempit, karena pilihannya banyak dan lebih rapi sebagai daftar.

Isi bar berbeda menurut mode, karena lebar kotak halaman menonton hanya sekitar
360 dp. Di kotak halaman menonton: panel subtitle di kiri, mundur dan maju 10
detik mengapit tombol putar di tengah, serta layar penuh dan titik tiga di
kanan.
Tombol di kotak itu dirapatkan ke ukuran tap target minimum 44 dp supaya
seluruhnya muat tanpa saling menimpa. Kunci kendali dan orientasi hanya muncul
di layar penuh yang lebih lapang, sebab kunci berguna saat kendali bisa
disembunyikan dan orientasi punya ruang untuk berputar. Orientasi layar juga
hanya dikunci di layar penuh: di kotak halaman menonton pemutar tidak memutar
seluruh aplikasi, sehingga kotak 16:9 tetap di tempatnya dan halaman di
bawahnya tidak ikut terhimpit. Selama muatannya belum siap, kotak menampilkan
spinner dengan keterangan "Menyiapkan video", yang berganti jadi "Sambungan
lambat" bila belum juga siap setelah beberapa detik, supaya pemakai tahu
pemutar masih bekerja.

Di kotak halaman menonton, panel dibuka bukan sebagai jendela penuh melainkan
popup yang turun dari tepi bawah kotak video, rata dengan tombol yang
membukanya: rata kiri untuk panel subtitle, rata kanan untuk menu opsi lain.
Popup berjangkar pada kotak video, jadi ia selalu muncul persis di bawah
kotaknya, bukan menempel di kaki layar, dan tidak menutupi daftar episode di
bawahnya. Di layar penuh panel tetap dibuka sebagai jendela `Dialog`, karena
permukaan gambar memenuhi seluruh layar.

Subtitle digambar sendiri oleh Rout di atas permukaan gambar, bukan oleh
penggambar bawaan ExoPlayer, karena lebar garis tepi bawaan Media3 dipatok dan
tidak bisa diatur sedangkan di sini harus bisa. Posisi tegaknya diatur Rout:
teks dinaikkan saat bar kendali tampil supaya tidak tertutup bar kemajuan, lalu
turun lagi begitu kendali menghilang. Ukurannya mengikuti tinggi permukaan
gambar, jadi tetap sebanding antar kotak halaman menonton dan layar penuh.

Tampilan subtitle bisa diatur pemakai, terpisah dari pilihan track-nya. Ada
sembilan setelan yang dikelompokkan jadi tiga: Teks (ukuran, jenis huruf, gaya
huruf), Warna dan latar (warna teks, latar teks), serta Tepi dan posisi (tepi
huruf, ketebalan tepi, warna tepi, posisi tegak). Semuanya dikumpulkan di panel
subtitle yang dibuka tombol kiri bar kendali. Panel itu dipisah menjadi dua
bagian supaya tidak bercampur: "Bahasa subtitle" membuka daftar berkas subtitle
yang diputar, sedangkan "Tampilan subtitle" membuka kesembilan setelan gaya.
Di bawah daftar berkas itu ada baris "Tambahkan dari berkas" untuk memasang
subtitle luar dari perangkat.
Bagian tampilan dibuat lebih lapang karena isinya paling banyak, dan
pratinjaunya dipaku di atas panel: header dan
pratinjau tetap terlihat sementara deretan setelan di bawahnya
digeser sendiri, jadi perubahan gaya selalu bisa dibandingkan tanpa menutup
panel. Latar pratinjaunya sengaja dibuat lebih terang daripada pilihan latar
teks yang semuanya gelap, supaya kotak latar teks terlihat jelas dan tidak
menyatu dengan latar pratinjaunya.
Ukuran teks bertingkat dari kecil sampai sangat besar, jenis huruf mencakup
bawaan, sans, serif, dan mono, sedangkan gaya huruf normal, tebal, miring, atau
tebal miring. Warna teks dan warna tepi ditampilkan sebagai pil bertitik warna
supaya pilihannya terbaca tanpa dibuka. Latar teks bertingkat dari bening sampai
pekat. Tepi huruf bisa digaris, dibayangi, atau dimatikan; saat tidak dimatikan
muncul penggeser ketebalannya dari tipis ke tebal, hal yang tidak mungkin dengan
penggambar bawaan. Posisi tegak bertiga tingkat. Deret pilihannya bisa digeser
mendatar, jadi pilihan yang panjang tetap muat di panel sempit. Baris "Atur
ulang tampilan" mengembalikan semuanya ke bawaan, yaitu teks putih dengan garis
tepi hitam. Pilihannya disimpan di preferensi, terpisah dari track, dan bertahan
antar pemutaran; nilai lama yang tidak lagi dikenal jatuh ke bawaan.

Subtitle luar juga bisa dipasang sendiri dari berkas di perangkat (`.vtt`,
`.srt`, atau `.ass`) lewat baris "Tambahkan dari berkas" di panel subtitle.
Berkasnya dibaca langsung dari perangkat apa adanya, tanpa konversi dan tanpa
jaringan, dan hanya berlaku selama episode itu dibuka. Jenisnya dibaca dari
ekstensi nama berkas, bukan dari MIME yang dilaporkan pengelola berkas, karena
banyak pengelola melaporkan `.srt` sebagai teks biasa. Berkas yang tidak
didukung ditolak dengan pesan singkat di atas gambar.

Segmen video yang sudah terunduh ditulis ke penyimpanan privat aplikasi (batas
3 GB, pembuangan LRU), jadi keluar dari episode lalu membukanya lagi tidak
mengunduh ulang bagian yang sudah pernah ditonton. Begitu penyangga memori
penuh, unduhan diteruskan di latar ke simpanan yang sama, sehingga episode bisa
dilanjutkan tanpa jaringan pada bagian yang sudah tersimpan. Playlist dan
subtitle sengaja tidak ikut disimpan: alamat keduanya membawa token sesi, dan
menyalinnya justru membuat pemutaran berikutnya gagal.

Simpanan disk hanya dipakai sumber bersegmen (Viu). Viu mengemas seluruh episode
jadi satu berkas dan memotongnya dengan `#EXT-X-BYTERANGE`, jadi segmen
dibedakan lewat rentang bytenya, bukan lewat nama berkas, dan penanda kuning
baru menyala setelah potongan itu benar-benar tersimpan utuh. Sumber yang berupa
satu berkas utuh (abyss) sengaja tidak ikut disimpan: pemutar membacanya sebagai
satu aliran panjang tanpa ujung yang diketahui, sehingga Media3 memegang kunci
simpanan dari byte 0 sampai ujung berkas selama sesi, dan kunci itu membuat
penulis simpanan mana pun dibatalkan diam-diam. Untuk sumber seperti itu hanya
penyangga memori yang bekerja.

Bar kemajuan menggambar dua penanda di belakang posisi putar. **Kuning** menandai
bagian yang datanya sudah ada di simpanan disk, **coral** menandai bagian yang
sedang ditahan penyangga memori. Penandanya digambar sebagai beberapa rentang,
karena bagian yang dilompati tanpa ditonton memang tidak ada di perangkat.

Mutu gambar turun sendiri satu tingkat kalau gambar tersendat lebih dari enam
detik, dan tidak pernah naik sendiri: naik-turun otomatis membuat gambar
berkedip dan item medianya terunduh ulang. Tersendat baru dihitung setelah
gambar pertama tampil, karena pemuatan awal bukan tanda jaringan lemah.
Pemakainya bisa mematikan perilaku ini di panel Setelan pemutar, dan menaikkan
mutunya sendiri kapan saja lewat panel Mutu.

Perilaku latar juga diatur: ExoPlayer memegang fokus audio sendiri sehingga ia
menjeda saat ditelepon dan melanjut setelahnya, video dijeda saat aplikasi
ditinggalkan lalu dilanjutkan kalau tadi memang berjalan, layar dijaga tetap
menyala selama pemutar terbuka, dan kecerahan layar dikembalikan ke setelan
awal saat pemutar ditutup, kecuali pemakai memilih "Simpan kecerahan".

Posisi tontonan disimpan per episode, terpisah dari saklar "Ingat": itu posisi
menonton, bukan halaman yang sedang dibuka. Posisi ditulis berkala selagi video
jalan dan saat pemutar ditutup, lalu dibaca lagi saat episode dibuka, tetapi
hanya kalau "Lanjutkan dari posisi terakhir" aktif; saat dimatikan, episode
selalu mulai dari awal dan posisi tidak lagi dicatat. Posisi
yang terlalu dekat awal (di bawah 15 detik) atau terlalu dekat akhir (di atas
durasi kurang 30 detik) dibuang, supaya tidak selalu mulai dari nol atau selalu
dianggap selesai.

Halaman web abyss tinggal jadi cadangan. Ia dipakai hanya kalau halaman abyss
tidak terbaca atau pemutarnya gagal, dengan keterangan singkat di atas kotak
supaya pemakai tahu kendalinya berpindah ke abyss. Tombol "Pakai pemutar
abyss" memaksa perpindahan itu lebih awal, dan tombol coba lagi pada panel
galat menawarkan pemutaran ulang sebelum menyerah.

### Autoplay dan posisi daftar episode

Di halaman web abyss yang tinggal jadi cadangan, pemutarnya tidak memutar
sendiri di perangkat sentuh, jadi putar diminta
skrip pembungkusnya. Autoplaynya hanya di awal, sesudah iklan, dan lewat
`jwplayer` yang sama dengan kendali bawaannya: `play()` dicoba terus sampai
videonya benar-benar jalan, dengan batas sekitar delapan detik sebagai jaring
pengaman. Skrip berhenti dan tidak pernah mencoba lagi begitu videonya jalan,
dialog lanjut-menonton muncul, bar kemajuan digeser, atau pemakai menyentuh
pemutarnya. Keadaan `playing` dan `buffering` tidak pernah diganggu, sebab bar
kemajuan jwplayer dibaca lewat sentuhan yang sama. Saat bar kemajuannya sendiri
sedang ditahan dan digeser, jwplayer menjeda videonya dan menandainya dengan
kelas `jw-flag-dragging`; selama tanda itu ada, permintaan putar ditahan sama
sekali supaya titiknya tidak lepas dari jari. Pemeriksaan berkala di skrip
pembungkus memakai `textContent`, bukan `innerText`, supaya tidak memaksa tata
ulang halaman pemutar. Elemen `<video>` tidak dipanggil langsung; memutarnya di
luar jwplayer membuat kendali pemutar, termasuk bar kemajuan, tidak sinkron.
Riwayat lanjut-menonton tetap milik pemutar abyss sendiri; Rout tidak menyimpan
posisi apa pun dan tidak menyuntikkannya ke pemutar. Kalau pemutar abyss
memunculkan dialog "Continue watching", putar otomatisnya berhenti dan pemakainya
dibiarkan memilih; skrip tidak menekan tombol dialognya.

Pemutarnya duduk di bagian tetap halaman, di luar area yang bergulir (slot `tetap`
pada `RunningManPage`). Halaman pemutar abyss sudah melarang gulir lewat
`touch-action: none` pada bar kemajuannya, dan halaman aslinya memang tidak pernah
menggulir (`html { overflow: hidden }`); larangan itu hanya berlaku di dalam
halaman web dan tidak dihormati gulir Compose. Selama pemutar berada di dalam area
bergulir, geseran bar yang agak miring ke atas atau bawah direbut gulir halaman dan
titiknya lepas dari jari. Tinggi bagian tetap dibatasi supaya daftar di bawahnya
tetap mendapat ruang dan tetap bisa digulir, termasuk di layar pendek.

Yang dibutuhkan dari daftar episode cuma satu: pemakai yang barusan menonton
episode 2 dan berada di baris bawah daftar tidak dilempar kembali ke atas saat
menutup pemutarnya. Posisi gulirnya diangkat ke keadaan halaman Running Man
(`rememberScrollState` di `IsiSiap`) lalu diteruskan ke `EpisodePage` dan
`RunningManPage`. Karena keadaan halaman tetap hidup saat rute berganti, daftar
kembali persis di titik gulir terakhir, bukan disejajarkan ke baris tertentu.
Tidak ada bar progres, angka waktu, atau penanda riwayat di barisnya.

Daftar Episode by.viu mendapat perlakuan yang sama. State gulirnya diangkat ke
`IsiSiap` (`rememberLazyListState`) lalu diteruskan lewat `ViuEpisodePage` ke
`RunningManLazyPage`, jadi kembali dari pemutar Viu tidak melempar pemakai ke
atas daftar. Kata kunci pencarian dan tahun yang ditutup sengaja tidak ikut
diangkat: keduanya keadaan sekali pakai milik layarnya, bukan posisi baca.

Selain posisi gulir itu, episode yang terakhir ditonton dinaikkan lagi ke layar
begitu kembali dari pemutar (`viu/IndeksViu.kt` menghitung barisnya), persis
seperti Arsip SBS: tahunnya dibuka dulu kalau sedang tertutup, barisnya
diletakkan di tengah layar, dan kalau sudah mentok di dasar daftar ia dibiarkan
supaya tidak terlempar keluar layar. Yang dinaikkan termasuk episode yang
ditukar di dalam pemutar Viu, karena pemutarnya memberitahu halaman daftar lewat
`onPindah`. Lompatannya juga sekali saja.

Arsip SBS ikut memakai cara yang sama: state gulirnya diangkat ke `IsiSiap` lalu
diteruskan lewat `SbsEpisodePage`, jadi kembali dari pemutarnya tidak melempar
pemakai ke atas daftar.

Posisi gulir bertahan selama aplikasi berjalan. Saklar "Posisi gulir" di
Pengaturan, mati secara bawaan, menambah ingatan lintas tutup aplikasi: saat
menyala, posisi Arsip Episode (offset piksel) serta Episode by.viu dan Arsip SBS
(baris dan geserannya) dibaca saat aplikasi dibuka dan ditulis lagi setelah gulir
berhenti sesaat. Karena daftar SBS berkelompok per tahun dan bertambah di ujung
atas, posisi tersimpannya bisa meleset beberapa baris; yang penting pemakainya
tidak dilempar jauh dari tempat terakhir. Saat saklar mati, ketiga daftar mulai
dari atas tiap aplikasi dibuka, sesuai bagian "Tempat terakhir".

### Masuk Viu dan episode premium

Sebagian episode Viu hanya bisa ditonton dengan akun, jadi halaman Episode
by.viu punya penanda akun di kepala daftarnya. Masuk dan keluar berdiri di situ,
bukan di layar Pengaturan, karena yang butuh sesi adalah episode premium di
daftar itu juga. Tombolnya duduk di kanan judul halaman, sejajar dengannya,
sedangkan kartunya tinggal menulis keadaan sesinya. Setelah masuk, JWT akunnya
tinggal di cookie `token` milik `WebView`, dan penanda sesinya cuma
`SharedPreferences` yang dipakai UI. Token itu dipinjam sebentar saat episode
berbayar diminta supaya alirannya terbuka di pemutar Media3; Rout tidak
menyimpannya sendiri dan tidak mengirimnya ke mana pun selain Viu. Karena halaman masuk butuh tinggi penuh dan
papan ketiknya tidak boleh berebut ruang dengan header dan navbar, layar itu
berdiri sebagai activity sendiri di luar shell dengan tema gelap
`Theme.Rout.Pemutar`. Berhasilnya masuk dinilai dari perubahan cookie antara
saat layar dibuka dan saat ditutup; itu satu-satunya petunjuk yang bisa dibaca
sisi Rout tanpa menyentuh sandi, jadi sifatnya perkiraan yang jujur.

Status premium sebuah episode datang dari `user_level` di jawaban API Viu:
nilainya 2 untuk episode berbayar, 0 untuk yang gratis. Baris episodenya
menandai episode premium dengan label kecil "Premium", dan mengetuknya tanpa
sesi memunculkan ajakan masuk; setelah masuknya berhasil, episode yang tertunda
langsung dibuka. Daftar episodenya tetap tampil tanpa masuk, sebab yang butuh
sesi hanya pemutaran episode premium.

Permintaan iklan Viu ditolak di `WebView`, sebelum keluar. Tag iklannya datang
dari Google Ad Manager dan alamatnya tertulis di konfigurasi halaman Viu sendiri
(`pubads.g.doubleclick.net/gampad/ads`, akun `94348418`), jadi menolak host itu
sudah cukup. Yang dibalas bukan galat, melainkan VAST kosong, yaitu jawaban
"tidak ada iklan" yang sah, sehingga pemutar langsung lanjut ke konten. Ini
penyaringan yang disengaja dan dicatat sebagai penyimpangan: lapisan iklan
Bitmovin jatuh di luar cabang pemutar yang dipertahankan skrip fokus, jadi iklan
yang muncul hanya suaranya tanpa gambarnya, dan iklan seperti itu lebih baik
tidak diunduh sekaligus. Tidak ada tampilan atau kendali Rout yang berubah
karenanya; yang berubah cuma isi sambungan keluar.

Bilah persetujuan Viu dan lembar "Nonton di Aplikasi" tidak disaring dari DOM.
Keduanya muncul karena halaman tidak menemukan cookie penandanya, lalu Viu
sendiri menutupnya beberapa saat kemudian, dan itulah yang sempat terlihat
sekejap di atas pemain. Cookie penanda itu, `cookie_consent_accept` untuk
persetujuan dan `home_web_to_app_banner` untuk ajakan aplikasi, ditanam lewat
`CookieManager` sebelum halaman dimuat, dengan nama, domain, dan nilai yang
sama seperti yang ditulis halaman ketika tombolnya ditekan. Karena halaman
membacanya saat komponen Viu pertama dirender, kedua lapisan itu tidak pernah
terbentuk. Cara ini menutup penyebabnya tanpa menyentuh halaman sama sekali.

Tayangan langsung dan halaman Viu adalah dua bagian yang benar-benar berjalan.
Tayangan langsung diputar di dalam Rout memakai `WebView` berisi penyisipan
resmi YouTube, jalan sendiri dan senyap sejak halaman beranda dibuka, dan
kendali putar, mutu, serta suara tetap milik YouTube. Izin `INTERNET` dan `ACCESS_NETWORK_STATE` berdiri di
manifes `:app`, sebab izin Android berlaku untuk seluruh aplikasi dan halaman
lain menyusul memakainya.

Lima keputusan teknis menyertainya, dan dua yang pertama terbukti menentukan
lewat pengujian di HP. Pertama, identitas embedder-nya jujur: halaman pembungkus
berpangkalan di ranah aplikasi sendiri (`https://rout.app/`), dan pangkalan itu
menjadi perujuk bagi frame di dalamnya. Memakai `youtube.com` sebagai pangkalan
berarti mengaku sebagai YouTube sendiri, dan YouTube menolaknya dengan galat 152
("embedder.identity.denied"; namanya terbaca di `base.js` pemutar YouTube).
Kedua, ukuran pemutar ditetapkan dalam piksel dan mode ringkasan `WebView`
(`loadWithOverviewMode`) dimatikan. Dengan mode ringkasan menyala, `WebView`
menentukan viewport tata letaknya dari tinggi isi halaman; halaman pembungkus ini
isinya setinggi nol, jadi seluruh satuan persen dan `vh` di dalamnya ikut nol dan
kotak pemutarnya tidak pernah tergambar walau isinya jalan. Ketiga, penanda
`; wv` dan `Version/4.0` dibuang dari user agent `WebView`, sebab penanda itu tidak
pernah ada di Chrome dan pemutar YouTube memutuskan berdasarkan lingkungan
pemanggilnya; ini dikerjakan bersamaan dengan perubahan identitas, jadi
perannya sendiri belum dipisahkan pengujiannya. Keempat, dokumen pembungkus itu
memuat pemutarnya lewat IFrame API resmi YouTube, sebab API-nya melapor saat
pemutarnya siap dan bisa memerintahkan putar saat itu juga; siaran senyap tidak
selalu jalan sendiri di `WebView`. Kelima, pemutarnya dijeda saat aplikasi
ditinggalkan supaya siarannya tidak berbunyi di latar.

Di dalam kotak 16:9 hanya ada dua keadaan: keterangan memuat sampai gambar
pertamanya tergambar, lalu kotak pemutarnya. Keadaan itu ditanyakan berkala tiap
satu detik sampai tujuh detik, sebab pemutar yang dibungkus tidak melapor sendiri
ke sisi aplikasi; begitu jawabannya jelas, keterangannya langsung dibuka. Pesan
gagal sengaja tidak ditaruh menutupi pemutar, melainkan di bawah kotak, supaya
pesan yang datang dari YouTube sendiri tetap terbaca; di situ juga ada tombol
coba lagi. Tombol "Buka di YouTube" tetap ada sebagai jalan cadangan. Layar penuh
milik YouTube belum ditangani, jadi tombolnya belum berbuat apa-apa.

### Terjemahan subtitle otomatis Viu

Episode Viu yang belum punya subtitle Indonesia resmi diterjemahkan Rout
sendiri di perangkat (ML Kit, Inggris ke Indonesia). Hasilnya berdiri sebagai
track terpisah, bukan menggantikan subtitle resmi, dan berkasnya dibuang begitu
Viu menerbitkan subtitle Indonesia-nya. Keadaannya tampil di dua tempat.

Di kepala halaman menonton ada penanda kecil yang mengikuti keadaannya: saat
menerjemahkan, ikonnya berganti penanda putar dan teksnya menyebut persentase
kalau jumlah cue-nya sudah diketahui; saat hasilnya siap, penandanya berganti
ikon bahasa dengan label "Terjemahan otomatis"; dan begitu subtitle resmi
terbit, penandanya hilang.

Di panel subtitle, bar "Terjemahan otomatis" duduk sebagai baris ketiga di
bawah "Bahasa subtitle" dan "Tampilan subtitle". Subbagiannya menampilkan bar
progres selagi menyiapkan: keterangan "Menerjemahkan subtitle" di kiri,
persentase di kanan dengan huruf tabular supaya digitnya tidak menggeser baris,
dan bar bergradien yang mengisi halus di bawahnya. Selama jumlah cue-nya belum
diketahui (model bahasanya masih diunduh), barnya bergerak sebagai sapuan
denyut tanpa angka, jadi pekerjaan yang hidup tetap terbaca. Begitu hasilnya
siap, opsi track "Indonesia • otomatis" muncul beserta keterangan kecil bahwa
itu hasil terjemahan otomatis, bukan terjemahan resmi.

Persentasenya dihitung dari cue yang sudah selesai, bukan byte: mesin
penerjemahnya bekerja per baris teks, jadi cue adalah langkah terbesar yang bisa
dilaporkan dengan jujur. Pekerjaan latar hanya mengirim pembaruan saat persennya
berubah, bukan tiap cue.

Model terjemahannya bukan bagian dari APK: Play services mengunduhnya sekali
sekitar 30 MB lalu menerjemahkan tanpa jaringan. Baris "Model terjemahan" di
Pengaturan menampilkan keadaannya beserta aksi "Unduh", "Hapus", dan "Unduh
ulang". Play services tidak melapor persentase unduhan model, jadi selama
mengunduh yang tampil hanya penanda putar; yang berpersentase adalah
terjemahan episodenya, bukan unduhan modelnya.

## Motion

MOTION 1: hanya transisi Material untuk perubahan state nyata. Tidak ada
animasi masuk per elemen, loop dekoratif, atau glow.

Pengecualian pertama: kerangka memuat (skeleton) berdenyut halus selagi data dibaca.
Denyutnya menandakan proses masih berjalan, dan ia cuma muncul selama
pemuatan, bukan sepanjang pemakaian. Bloknya memakai `surfaceContainerHigh`,
alpha turun dari 1 ke 0,55 dalam 1,3 detik, dan berhenti bergerak bila animasi
sistem dimatikan. Kerangka ini dipakai di beranda Running Man dan halaman
daftar episode Viu.

Pengecualian kedua: bar progres terjemahan Viu. Isian yang sudah diketahui
digerakkan halus ke nilai barunya supaya perpindahan persen tidak melompat,
dan selama jumlah cue-nya belum diketahui barnya bergerak sebagai sapuan
gradien yang berulang. Keduanya hanya muncul selama penerjemahan berjalan,
bukan sepanjang pemakaian, dan sama seperti kerangka memuat, keduanya berhenti
bila animasi sistem dimatikan. Angka persentasenya tetap ditulis sebagai teks
yang menyertai barnya, bukan satu-satunya penanda, sebab gerak saja tidak
terbaca oleh pembaca layar.

## Ikon

Ikon peluncur memakai berkas dari pemilik produk: cincin putus-putus dan
tulisan 라우트 `#00FFFF` di atas latar hitam. Lapisan latar adaptive icon
disetel `#000000` agar pinggiran gambar tidak terbaca sebagai kotak, dan
lapisan monokrom sengaja tidak dibuat karena latarnya opaque (versi monokrom
hanya akan jadi bidang penuh tanpa bentuk).

Kanvas 108 dp dipakai apa adanya: di berkas sumber cincinnya hanya 60% dari
kanvas, jadi diameternya 64,5 dp dan masuk di lingkaran aman 72 dp tanpa
terpotong mask launcher.

Ikon header dan navbar mengikuti geometri set ikon lucide. Enam ikon
(home, search, settings, person, notifications, arrow-forward) diambil dari
`material-icons-core` varian outlined. Artifact itu bukan lagi bawaan
`material3` 1.5.0, jadi ditambahkan eksplisit dan versinya tetap diatur
compose-bom. Ikon crosshair tidak ada di set core, jadi digambar sebagai vector
drawable `res/drawable/ic_crosshair.xml`: lingkaran r=10 plus empat garis
pendek di jam 12/3/6/9, goresan 2. Ikon mark Pengaturan (star, bookmark,
activity, languages) juga tidak ada di set core, jadi digambar sebagai vector
drawable bergoresan 2 dengan geometri lucide. Mark huruf "R" dirender sebagai
teks, bukan ikon, karena bentuknya huruf.

## Splash

Latar `#0A1220` tetap di kedua mode, dan itu keputusan kontras: wordmark
`#00FFFF` punya 14,95:1 di atas latar gelap, tetapi di atas `#F4F7FB` tinggal
sekitar 1,1:1. Wordmark dari berkas transparan diletakkan pada kanvas 288 dp
dengan tinta di lingkaran 192 dp, sesuai ukuran resmi splash tanpa latar ikon.
Sistem merender kanvas itu ke kotak 192 dp (160 dp dikali faktor 1,2 dari
`starting_surface_icon_size`), jadi tintanya tampil sekitar 118 dp, sebanding
dengan ikon adaptif di launcher. Isinya dipusatkan pada kanvas: di berkas
sumber wordmark duduk 20 px di bawah titik tengah, lalu dinaikkan sebanyak itu.

Tidak ada spinner atau teks tambahan di splash. Sesuai panduan Android,
splash hanya ditutup setelah konten siap, jadi indikator terpisah justru
mengaburkan kesan selesai.

Penyimpangan dari panduan: dokumen Android meminta ikon splash berupa vector
drawable. Berkas pemilik produk adalah bitmap, dan wordmark yang sudah jadi
tidak masuk akal digambar ulang sebagai vector. Karena itu dipakai PNG per
densitas (`ic_splash_logo`), dan fitur yang hilang cuma animasi keluar-masuk
ikon, yang memang tidak diinginkan di dial MOTION 1.

## Kontras

Teks normal minimal 4.5:1, batas komponen minimal 3:1. Pasangan yang sudah
dihitung: cyan di atas laut dalam 14.95:1, cyan di atas hull 12.58:1, cyan di
atas ridge 10.02:1, teks aksen di atas cyan 11.95:1, cyan gelap di atas foam
5.77:1, foam di atas laut dalam 17.45:1, muted 7.02:1, coral 7.37:1, cyan ikon
di atas hitam 16.75:1, foam pesan panel di atas ridge 11.69:1, muted judul dan
teks kosong panel di atas ridge 4.70:1, cyan kaki panel di atas ridge 10.02:1.
Penanda penyangga (`coral`) 7.37:1 di atas dasar bar, dan penanda simpanan
(`kuning simpanan`) 13.00:1. Keduanya hanya terpaut 1.76:1 satu sama lain, jadi
batasnya tidak diserahkan pada warna: kuning selalu berada di luar coral, dan
pada perbatasannya diberi celah 1 dp sewarna dasar bar.

Garis pemisah dan border (`ridge` di atas `hull` 1.26:1, `ridge terang` di
atas `ridge` 1.29:1) memang di bawah 3:1 dan itu disengaja: ia hiasan, bukan
satu-satunya penanda. Batas panel ditentukan oleh bayang 8 dp dan perbedaan
lapisan terhadap isi layar di bawahnya.

## Lisensi

rout dilisensikan di bawah GNU General Public License v3.0; teks lengkapnya
ada di berkas `LICENSE`.

Pemutar video Rout beserta lapisan kendalinya disalin dari
[rout-navi](https://github.com/IfanID/rout-navi), yang merupakan fork dari
[Prism File Explorer](https://github.com/Raival-e/Prism-File-Explorer) karya
Raival-e. Basis kode Prism berlisensi GPLv3, dan berkas pemutar itu berasal
dari sana, jadi Rout ikut memakai lisensi yang sama. Konsekuensinya, siapa pun
yang menerima APK Rout berhak atas kode sumber lengkapnya, sesuai syarat
GPLv3.

```
Prism File Explorer: A modern Android file manager
Copyright (C) 2024 Raival-e
Modifikasi fork (C) 2026 IfanID
```
