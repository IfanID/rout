#!/usr/bin/env python3
"""Membangun berkas aturan pasca-pemrosesan terjemahan dalam bentuk SQLite.

Berkasnya dipakai aplikasi sebagai aset `pascapemrosesan.db`: kamus istilah,
sapaan, ragam santai, nama pemain, dan frasa yang dilindungi. Data sengaja tidak
ditulis di kode Kotlin supaya bisa membesar dan disunting lewat alat SQLite biasa.

Tabel `ganti` punya satu baris per aturan:

    kelompok : istilah | sapaan | ragam | nama | lindungi
    cocok    : frasa yang dicari (atau pola regex bila kolom regex = 1)
    ganti    : penggantinya
    regex    : 1 berarti `cocok` adalah pola regex, 0 berarti frasa biasa

Tujuan `istilah` dan `nama` selalu bentuk baku. `sapaan` dan `ragam` meniru
besar-kecil huruf aslinya. `lindungi` adalah frasa yang dibentengi dari semua
lapisan lain, dipakai untuk kata yang punya arti lain seperti "sedang" (ukuran)
dan "tahu" (makanan); kolom `ganti` diabaikan. Terjemahannya dijalankan dengan
urutan id menaik.

Tabel `partikel` menyimpan partikel daerah (Jawa/Sunda) yang disisipkan di
akhir kalimat berita supaya ada rasa daerahnya:

    teks   : partikelnya, mis. "lho", "mah", "atuh", "euy"
    bahasa : jawa | sunda
    bobot  : bobot kemunculan; makin besar makin sering dipakai

Tabel `meta` menyimpan pengaturan, termasuk `partikel_jarak` (rata-rata satu
partikel tiap sekian kalimat berita; 0 mematikannya).

Jalankan ulang dari akar repo:

    python3 tools/buat-db-terjemahan.py
"""

import os
import sqlite3

KELUARAN = os.path.join(
    "running-man", "src", "main", "assets", "pascapemrosesan.db",
)

# (kelompok, cocok, ganti, regex)
ATURAN = [
    # ── istilah: hasilnya selalu bentuk baku ──
    *[("istilah", c, "Running Man", 0) for c in (
        "menjalankan pria", "pria yang sedang berlari", "pria sedang berlari",
        "orang yang berlari", "pria berlari", "sedang menjalankan pria",
        "pria yang harus berlari", "berjalan pada pria", "menjalankan manusia",
    )],
    ("istilah", "tag nama", "papan nama", 0),
    ("istilah", "nama tag", "papan nama", 0),
    ("istilah", "label nama", "papan nama", 0),
    ("istilah", "spy", "mata-mata", 0),
    ("istilah", "bestie", "sahabat", 0),
    ("istilah", "gosh", "astaga", 0),
    ("istilah", "oleh karena itu", "makanya", 0),
    ("istilah", "karena itu", "makanya", 0),
    ("istilah", "akan tetapi", "tapi", 0),
    ("istilah", "gunting rock-paper", "suit", 0),
    ("istilah", r"rock[ -]?paper([ -]?scissors)?", "suit", 1),

    # ── sapaan: meniru besar-kecil huruf asli, frasa panjang lebih dulu ──
    ("sapaan", "kamu semua", "kalian", 0),
    ("sapaan", "anda", "kamu", 0),
    ("sapaan", "saya", "aku", 0),

    # ── ragam santai: frasa panjang lebih dulu ──
    ("ragam", "benar-benar", "bener-bener", 0),
    ("ragam", "memberi tahu", "kasih tau", 0),
    ("ragam", "memberitahu", "kasih tau", 0),
    ("ragam", "kasih tahu", "kasih tau", 0),
    ("ragam", "terima kasih", "makasih", 0),
    ("ragam", "tidak dapat", "nggak bisa", 0),
    ("ragam", "tak dapat", "nggak bisa", 0),
    ("ragam", "tidak", "nggak", 0),
    ("ragam", "tak", "nggak", 0),
    ("ragam", "sudah", "udah", 0),
    ("ragam", "telah", "udah", 0),
    ("ragam", "bagaimana", "gimana", 0),
    ("ragam", "mengapa", "kenapa", 0),
    ("ragam", "begitu", "gitu", 0),
    ("ragam", "saja", "aja", 0),
    ("ragam", "tahu", "tau", 0),
    ("ragam", "lihat", "liat", 0),
    ("ragam", "benar", "bener", 0),
    ("ragam", "memang", "emang", 0),
    ("ragam", "seperti", "kayak", 0),
    ("ragam", "sedang", "lagi", 0),
    ("ragam", "tersebut", "itu", 0),
    ("ragam", "merupakan", "itu", 0),
    ("ragam", "namun", "tapi", 0),
    ("ragam", "tetapi", "tapi", 0),
    ("ragam", "kemudian", "terus", 0),
    ("ragam", "mempunyai", "punya", 0),
    ("ragam", "hendak", "mau", 0),
    ("ragam", "yakni", "yaitu", 0),
    ("ragam", "seseorang", "orang", 0),
    ("ragam", "apakah", "apa", 0),
    ("ragam", "mari", "ayo", 0),
    ("ragam", "supaya", "biar", 0),
    ("ragam", "agar", "biar", 0),
    ("ragam", "hanya", "cuma", 0),
    ("ragam", "untuk", "buat", 0),
    ("ragam", "akan", "bakal", 0),
    ("ragam", "tetap", "tetep", 0),
    ("ragam", "berkata", "bilang", 0),
    ("ragam", "mengatakan", "bilang", 0),

    # ── ragam: tambahan dari sumber GitHub/Hugging Face ──
    # Sumber normalisasi (yudiwbs/indonesian_slang, insomniagung/kamus_kbba)
    # dan leksikon gaul LorthGyu/indonesian-slang-lexicon (MIT). Hanya bentuk
    # yang wajar diucapkan yang diambil; singkatan alay/typing seperti "gmn"
    # atau "bnyk" sengaja tidak dipakai.
    # Tier 1: kata umum.
    ("ragam", "harus", "mesti", 0),
    ("ragam", "saat", "pas", 0),
    ("ragam", "ayo", "yuk", 0),
    ("ragam", "tahun", "taun", 0),
    ("ragam", "karena", "karna", 0),
    # Tier 2: kata daerah. "harus"->"kudu" (Jawa) tidak dipakai karena bentrok
    # dengan "mesti"; "sangat/sekali"->"pisan" (Sunda) dilewati karena "sekali"
    # juga berarti "satu kali".
    ("ragam", "suka", "demen", 0),
    ("ragam", "makan", "maem", 0),
    # Tier 3: leksikon gaul.
    ("ragam", "keren", "kece", 0),
    ("ragam", "santai", "santuy", 0),
    ("ragam", "kuno", "jadul", 0),
    ("ragam", "berlebihan", "lebay", 0),
    ("ragam", "berkhayal", "halu", 0),
    ("ragam", "mengkhayal", "halu", 0),

    # ── nama pemain: hasilnya selalu bentuk baku ──
    ("nama", "chaeryeeong", "Chaeryeong", 0),
    ("nama", "chaeryeong", "Chaeryeong", 0),
    ("nama", "jae seok", "Jae Seok", 0),
    ("nama", "jaeseok", "Jae Seok", 0),
    ("nama", "jong kook", "Jong Kook", 0),
    ("nama", "jongkook", "Jong Kook", 0),
    ("nama", "ji hyo", "Ji Hyo", 0),
    ("nama", "jihyo", "Ji Hyo", 0),
    ("nama", "se chan", "Se Chan", 0),
    ("nama", "sechan", "Se Chan", 0),
    ("nama", "ye eun", "Ye Eun", 0),
    ("nama", "yeeun", "Ye Eun", 0),
    ("nama", "seok jin", "Seok Jin", 0),
    ("nama", "seokjin", "Seok Jin", 0),
    ("nama", "so min", "So Min", 0),
    ("nama", "somin", "So Min", 0),
    ("nama", "kwang soo", "Kwang Soo", 0),
    ("nama", "kwangsoo", "Kwang Soo", 0),
    ("nama", "kyeong hwan", "Kyeong Hwan", 0),
    ("nama", "kang hoon", "Kang Hoon", 0),
    ("nama", "cho rong", "Cho Rong", 0),
    ("nama", "kyu hyun", "Kyu Hyun", 0),
    ("nama", "ah young", "Ah Young", 0),
    ("nama", "eun bi", "Eun Bi", 0),
    ("nama", "yu bin", "Yu Bin", 0),
    ("nama", "nayeon", "Nayeon", 0),
    ("nama", "wonhee", "Wonhee", 0),
    ("nama", "haha", "Haha", 0),

    # ── lindungi: frasa yang tidak boleh disentuh lapisan lain ──
    # Kata di daftar ini punya arti lain selain arti yang biasa disantai-kan,
    # jadi frasa lengkapnya dibentengi supaya tidak ikut berubah. `ganti`
    # diabaikan; cukup frasa di `cocok` yang menentukan bentengnya.
    *[("lindungi", c, c, 0) for c in (
        "ukuran sedang",
        "ukuran besar sedang",
        "atau sedang",
        "sedang dan",
        "dan sedang",
        "saat ini",
        "tahu goreng",
        "kepal tahu",
        "tahu isi",
        "tahu putih",
        "tahu sumedang",
        "tahu telur",
        "tahu gejrot",
    )],
]

# Partikel daerah yang disisipkan di akhir kalimat berita supaya bunyinya
# bernuansa Jawa/Sunda. (teks, bahasa, bobot)
PARTIKEL = [
    ("lho", "jawa", 2),
    ("mah", "sunda", 2),
    ("atuh", "sunda", 1),
    ("euy", "sunda", 1),
]


def main():
    os.makedirs(os.path.dirname(KELUARAN), exist_ok=True)
    if os.path.exists(KELUARAN):
        os.remove(KELUARAN)

    db = sqlite3.connect(KELUARAN)
    db.executescript(
        """
        CREATE TABLE ganti (
            id       INTEGER PRIMARY KEY AUTOINCREMENT,
            kelompok TEXT NOT NULL,
            cocok    TEXT NOT NULL,
            ganti    TEXT NOT NULL,
            regex    INTEGER NOT NULL DEFAULT 0
        );
        CREATE TABLE partikel (
            id     INTEGER PRIMARY KEY AUTOINCREMENT,
            teks   TEXT NOT NULL,
            bahasa TEXT NOT NULL,
            bobot  INTEGER NOT NULL DEFAULT 1
        );
        CREATE TABLE meta (
            kunci TEXT PRIMARY KEY,
            nilai TEXT NOT NULL
        );
        """
    )
    db.executemany(
        "INSERT INTO ganti (kelompok, cocok, ganti, regex) VALUES (?, ?, ?, ?)",
        ATURAN,
    )
    db.executemany(
        "INSERT INTO partikel (teks, bahasa, bobot) VALUES (?, ?, ?)",
        PARTIKEL,
    )
    db.execute("INSERT INTO meta (kunci, nilai) VALUES ('versi', '1')")
    db.execute("INSERT INTO meta (kunci, nilai) VALUES ('partikel_jarak', '10')")
    db.commit()
    jumlah = db.execute("SELECT COUNT(*) FROM ganti").fetchone()[0]
    jumlah_partikel = db.execute("SELECT COUNT(*) FROM partikel").fetchone()[0]
    db.close()

    print(
        f"dibuat: {KELUARAN} "
        f"({jumlah} aturan, {jumlah_partikel} partikel, {os.path.getsize(KELUARAN)} byte)"
    )


if __name__ == "__main__":
    main()
