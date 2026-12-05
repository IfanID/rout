# rout

Aplikasi Android untuk melacak jadwal tayang dan menonton episode *Running Man*.
Dibuat satu ibu jari: pemutar episode, arsip, klip, dan pengingat berdiri di
satu aplikasi tanpa bergantung peramban.

## Fitur

- **Jadwal tayang dan pengingat.** Jadwal SBS dihitung ke waktu Korea, lalu
  sebuah alarm mengingatkan saat episodenya tayang.
- **Arsip Episode (abyss).** Daftar episode lengkap beserta pencarian, penanda
  terakhir ditonton, dan pemutar sendiri di dalam aplikasi.
- **Episode by.viu.** Daftar episode Viu, termasuk episode berbayar yang dibuka
  dengan akun Viu.
- **Klip SBS.** Daftar klip terbaru, terlama, dan terpopuler, dengan pemutar
  klip berbagi milik SBS.
- **Info acara.** Ringkasan resmi, anggota, dan riwayat karier.
- **Riwayat aktivitas.** Catatan kejadian penting aplikasi lewat lonceng header.
- **Tempat terakhir.** Membuka aplikasi lagi mengembalikan ke halaman dan posisi
  gulir terakhir, bila diinginkan.

## Pemutar

Episode abyss dan episode Viu diputar Rout sendiri memakai Media3 ExoPlayer,
bukan di dalam WebView, supaya kendali putar, mutu, kecepatan, orientasi, dan
subtitle seragam di kedua sumber.

- Satu mesin pemutar melayani keduanya: abyss berbentuk MP4 dari hasil bongkar
  halaman pemutarnya, sedangkan Viu berbentuk HLS dari jawaban
  `/playback/distribute`.
- Subtitle digambar Rout sendiri di Compose supaya ketebalan tepinya bisa
  diatur; untuk Viu, bahasa Indonesia dipilih lebih dulu.
- Episode Viu berbayar dibuka dengan token akun yang dipinjam sebentar dari
  cookie sesi WebView. Bila alirannya tidak bisa dibaca, pemutar mundur ke
  halaman Viu supaya tidak ada yang hilang.

Arah desain dan keputusan visualnya ada di [`DESIGN.md`](DESIGN.md).

## Modul

| Modul | Isi |
|---|---|
| `:app` | Modul aplikasi: shell, navbar, tema, pengingat, dan riwayat aktivitas. |
| `:running-man` | Halaman Running Man: beranda, episode, klip, Viu, dan pemutarnya. |
| `:data` | Model dan repositori: katalog SBS, daftar Viu, Room, dan preferensi. |
| `:abyss` | Pembaca berkas terbitan abyss, berdiri sebagai modul JVM murni. |

## Membangun

Butuh JDK 25 dan Android SDK dengan platform 37.

```bash
./gradlew :app:assembleDebug
```

APK debug dan rilis dibagi per ABI, dan build ini hanya menyertakan `arm64-v8a`.
APK rilis ditandatangani dengan keystore di mesin pengembang, di luar repositori.

## Lisensi

GNU General Public License v3.0. Lihat [`LICENSE`](LICENSE).
