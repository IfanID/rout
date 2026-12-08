#!/usr/bin/env python3
"""Penerbit episodes.json untuk aplikasi Rout.

Alat ini memegang kunci abyss dan jalan di CI, jadi APK yang disebar tidak
perlu memuat kunci sama sekali. Keluarannya satu berkas JSON berisi seluruh
episode Running Man yang siap diputar, dan aplikasi tinggal mengunduhnya.
Yang membaca berkasnya adalah SumberTerbitan di modul :abyss, dan bentuknya
harus tetap sama:

    { "dibuat": "<ISO>", "episode": [
        { "nomor", "tanggal", "ukuranMb", "resolusi", "pemutar", "adaSubtitle" } ] }

Ini ganti dari modul Kotlin :penerbit yang dulu dipakai. Aturan pemetaannya
disalin apa adanya dari sana (dan dari server web Rout yang jadi asalnya), jadi
hasilnya setara:

1. Dua folder bernama mirip berdiri di root, "Running Man" dan "Running Man
   Thailand". Namanya dicocokkan persis; pencarian yang longgar akan mengambil
   acara yang salah.
2. Nomor episode ada di nama folder, bukan di nama berkas.
3. Hanya berkas berstatus ready yang dipakai. Berkas yang belum selesai
   diproses akan ditolak pemutarnya.
4. Label resolusi tidak disaring ke daftar tetap; abyss pernah mengirim label
   di luar dokumentasinya.
5. Ukuran berkas dibulatkan ke bawah ke megabyte utuh.

Tanggal yang diterbitkan adalah tanggal tayang asli di SBS, bukan tanggal
unggah ke abyss. Petanya ada di `tanggal-tayang.json` di folder yang sama dan
dipakai saat nomor episodenya ada di sana; kalau tidak ada, tanggal unggah
dipakai seperti semula.

Kunci dibaca dari environment ABYSS_API_KEY. Tujuan berkasnya diambil dari
argumen pertama, default episodes.json di direktori kerja.
"""

import json
import os
import re
import sys
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone

ENDPOINT = "https://api.abyss.to"

# Alamat halaman pemutar. Id berkasnya ditempel di belakangnya.
PEMUTAR = "https://player.abyssplayer.com"

# Nama folder induk, dalam bentuk yang sudah dinormalkan.
NAMA_INDUK = "running man"

# Batas item per halaman. Seratus adalah batas abyss.
PER_HALAMAN = 100

# Berapa banyak folder yang dibuka sekaligus. Tujuh puluh lebih folder masih
# muat dalam satu halaman daftar, jadi angka ini hanya menjaga agar permintaan
# tidak ditarik berurutan satu per satu.
BERSAMAAN = 10

# Batas tunggu satu permintaan jaringan.
BATAS_TUNGGU = 12

# Akhiran berkas yang pasti video, dipakai menyaring isi folder episode.
AKHIRAN_VIDEO = (".mp4", ".mkv", ".m4v", ".mov", ".webm", ".ts")

POLA_NOMOR = re.compile(r"episode\s*(\d+)", re.IGNORECASE)

# Peta nomor episode ke tanggal tayang aslinya di SBS. Tanggal yang dikirim
# abyss adalah waktu unggah, bukan waktu siar, jadi arsip akan memajang tanggal
# unggah kalau peta ini tidak ada. Letaknya bersebelahan dengan skrip supaya
# ikut terbawa saat CI menyiapkan ruang kerjanya.
BERKAS_TANGGAL = os.path.join(
    os.path.dirname(os.path.abspath(__file__)), "tanggal-tayang.json"
)


def muat_tanggal_tayang():
    """Peta nomor episode ke tanggal tayang ISO, atau kosong kalau tak terbaca."""
    try:
        with open(BERKAS_TANGGAL, encoding="utf-8") as berkas:
            isi = json.load(berkas)
        return {int(nomor): str(tanggal) for nomor, tanggal in isi.items()}
    except Exception:
        return {}


TANGGAL_TAYANG = muat_tanggal_tayang()


def normalisasi(nama):
    """Huruf besar-kecil dan spasi berlipat tidak berpengaruh saat mencocokkan."""
    return " ".join(nama.strip().lower().split())


def ke_nomor(nama):
    """Nomor episode dari nama folder, atau None kalau bukan pola episode."""
    cocok = POLA_NOMOR.search(nama)
    return int(cocok.group(1)) if cocok else None


def nama_video(nama):
    """Nama berkas yang berakhiran salah satu ekstensi video."""
    return nama.strip().lower().endswith(AKHIRAN_VIDEO)


def ke_tanggal(iso):
    """Waktu unggah berbentuk ISO dari abyss, dijadikan tanggal UTC.

    Pelarinnya UTC, sama dengan zona bawaan yang dulu dipakai versi Kotlin.
    """
    try:
        teks = iso.strip()
        if teks.endswith("Z"):
            teks = teks[:-1] + "+00:00"
        # Buang pecahan detik yang lebih dari enam digit; fromisoformat tidak
        # menerima lebih dari mikrosekon.
        teks = re.sub(r"(\.\d{6})\d+", r"\1", teks)
        return datetime.fromisoformat(teks).astimezone(timezone.utc).date()
    except Exception:
        return datetime.now(timezone.utc).date()


def panggil(jalur, param):
    """Satu permintaan GET yang mengharapkan teks JSON.

    Semua kegagalan dikembalikan sebagai None: alamat tidak terjangkau, jawaban
    bukan 200, atau badan yang tidak bisa dibaca.
    """
    query = urllib.parse.urlencode(param)
    alamat = f"{ENDPOINT}{jalur}?{query}"

    try:
        permintaan = urllib.request.Request(
            alamat,
            headers={"Accept": "application/json", "User-Agent": "Rout/0.0.1"},
        )
        with urllib.request.urlopen(permintaan, timeout=BATAS_TUNGGU) as jawaban:
            if jawaban.status != 200:
                return None
            return json.loads(jawaban.read().decode("utf-8"))
    except Exception:
        return None


def cari_induk(kunci):
    """Folder induk "Running Man" di root, atau None kalau tidak ketemu."""
    isi = panggil(
        "/v1/folders/list", {"key": kunci, "maxResults": str(PER_HALAMAN)}
    )
    if isi is None:
        return None

    for satu in isi.get("items") or []:
        if normalisasi(satu.get("name") or "") != NAMA_INDUK:
            continue
        fid = (satu.get("id") or "").strip()
        return fid or None
    return None


def daftar_folder(kunci, induk):
    """Folder episode di bawah folder induk, mengikuti pageToken sampai habis.

    None berarti daftarnya gagal diambil, dan itu berbeda dari daftar kosong.
    """
    hasil = []
    token = None

    while True:
        param = {
            "key": kunci,
            "folderId": induk,
            "maxResults": str(PER_HALAMAN),
        }
        if token:
            param["pageToken"] = token

        isi = panggil("/v1/folders/list", param)
        if isi is None:
            return None

        for satu in isi.get("items") or []:
            fid = (satu.get("id") or "").strip()
            if not fid:
                continue
            nomor = ke_nomor(satu.get("name") or "")
            if nomor is None:
                continue
            hasil.append({"id": fid, "nomor": nomor})

        token = isi.get("pageToken")
        if not token or not str(token).strip():
            break
        token = str(token)

    return hasil


def ada_subtitle(kunci, id_berkas):
    """Apakah berkas video punya subtitle yang menempel.

    None berarti pemeriksaannya gagal, dan pemanggilnya memperlakukannya
    sebagai tidak ada.
    """
    if not id_berkas:
        return None
    isi = panggil(f"/v1/subtitles/{id_berkas}/list", {"key": kunci})
    if isi is None:
        return None
    return len(isi.get("items") or []) > 0


def isi_folder(kunci, folder):
    """Satu episode dari isi foldernya.

    Mengembalikan ("siap", episode), ("kosong", None), atau ("gagal", None).
    Kalau ada beberapa berkas, yang paling baru unggahannya yang dipakai, dan
    berkas berakhiran video didahulukan supaya subtitle yang ikut diunggah ke
    folder yang sama tidak terpilih sebagai episodenya.
    """
    isi = panggil(
        "/v1/resources",
        {
            "key": kunci,
            "folderId": folder["id"],
            "type": "files",
            "maxResults": str(PER_HALAMAN),
        },
    )
    if isi is None:
        return ("gagal", None)

    siap = []
    for satu in isi.get("items") or []:
        if satu.get("isDir", False):
            continue
        if satu.get("status") != "ready":
            continue
        id_berkas = (satu.get("id") or "").strip()
        if not id_berkas:
            continue
        siap.append((satu, satu.get("updatedAt") or ""))

    if not siap:
        return ("kosong", None)

    video = [satu for satu in siap if nama_video(satu[0].get("name") or "")]
    kandidat = video or siap

    terpilih = None
    diubah_terpilih = ""
    for satu, diubah in kandidat:
        if terpilih is None or diubah > diubah_terpilih:
            terpilih = satu
            diubah_terpilih = diubah

    if terpilih is None:
        return ("kosong", None)

    id_berkas = terpilih.get("id") or ""
    resolusi = [
        satu
        for satu in (terpilih.get("resolutions") or [])
        if isinstance(satu, str) and satu.strip()
    ]

    nomor = folder["nomor"]
    tanggal = TANGGAL_TAYANG.get(nomor) or ke_tanggal(diubah_terpilih).isoformat()

    ep = {
        "nomor": nomor,
        "tanggal": tanggal,
        "ukuranMb": int((terpilih.get("size") or 0) // 1_000_000),
        "resolusi": resolusi,
        "pemutar": f"{PEMUTAR}/{id_berkas}",
        "adaSubtitle": ada_subtitle(kunci, id_berkas) is True,
    }
    return ("siap", ep)


def susun(episode):
    """Bentuk keluarannya: satu objek berisi waktu terbit dan larik episode."""
    larik = sorted(episode, key=lambda satu: satu["nomor"])
    return json.dumps(
        {
            "dibuat": datetime.now(timezone.utc)
            .isoformat(timespec="milliseconds")
            .replace("+00:00", "Z"),
            "episode": larik,
        },
        indent=2,
        ensure_ascii=False,
    )


def main():
    kunci = (os.environ.get("ABYSS_API_KEY") or "").strip()
    if not kunci:
        print("ABYSS_API_KEY belum diisi", file=sys.stderr)
        return 1

    tujuan = sys.argv[1] if len(sys.argv) > 1 else "episodes.json"

    induk = cari_induk(kunci)
    if induk is None:
        print("Folder Running Man tidak ada di akun abyss", file=sys.stderr)
        return 2

    daftar = daftar_folder(kunci, induk)
    if daftar is None:
        print("Daftar folder abyss tidak bisa diunduh", file=sys.stderr)
        return 3

    # Folder kosong atau yang gagal dibuka dilewati tanpa membatalkan seluruh
    # penerbitan: satu folder bermasalah bukan alasan berkasnya jadi kosong.
    # Episode itu akan ikut lagi pada penerbitan berikutnya.
    episode = []
    gagal = 0

    with ThreadPoolExecutor(max_workers=BERSAMAAN) as kolam:
        hasil = list(
            kolam.map(lambda folder: isi_folder(kunci, folder), daftar)
        )

    for folder, (status, satu) in zip(daftar, hasil):
        if status == "siap":
            episode.append(satu)
        elif status == "gagal":
            gagal += 1
            print(
                f"Folder episode {folder['nomor']} gagal dibuka", file=sys.stderr
            )

    induk_dir = os.path.dirname(os.path.abspath(tujuan))
    os.makedirs(induk_dir, exist_ok=True)
    with open(tujuan, "w", encoding="utf-8") as berkas:
        berkas.write(susun(episode))

    print(f"Ditulis {len(episode)} episode ke {os.path.abspath(tujuan)} (gagal: {gagal})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
