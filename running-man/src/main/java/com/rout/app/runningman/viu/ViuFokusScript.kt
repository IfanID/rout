package com.rout.app.runningman.viu

/**
 * Skrip "hanya pemutar" untuk halaman episode Viu.
 *
 * Halaman Viu membawa header, info episode, daftar episode lain, rekomendasi,
 * dan footer di sekeliling pemutarnya. Skrip ini menandai seluruh bagian itu
 * supaya disembunyikan, lalu mengangkat zona pemutarnya sampai memenuhi layar,
 * jadi yang tampak cuma videonya. Kendali putar, mutu, subtitle, dan suara
 * tetap milik Viu karena halamannya tidak diubah, hanya sebagian
 * disembunyikan.
 *
 * Beberapa hal menentukan bentuknya:
 *
 * 1. Kelas CSS halaman Viu semuanya dinamis (css-xxy1q dan sejenisnya), jadi
 *    zona pemutar dicari lewat struktur, bukan nama kelas: dari <video> dinaiki
 *    sampai pembungkus yang langsung berada di bawah <main>.
 * 2. Penyembunyian berhenti di batas zona. Kontrol pemutar dan overlay
 *    subtitle hidup di dalamnya; kalau ikut disembunyikan, videonya tidak bisa
 *    dikendalikan pemakai lagi.
 * 3. Tata letak pemutar dibiarkan seperti aslinya, tidak ditimpa. Halaman Viu
 *    sudah menaruh kotak pemutarnya lewat `.css-15ztumd` dengan
 *    `position:fixed; top:56px`, jadi videonya memang duduk 56 CSS px di bawah
 *    puncak dokumen. Yang perlu ditambal cuma tinggi: wadah pemutar di halaman
 *    ini terukur nol karena pemutus rasio 56,25%-nya dilepas saat pemain
 *    terpasang. Rantai dari zona turun ke video diberi lebar penuh, dan
 *    videonya diberi rasio 16:9, jadi tingginya mengikuti lebarnya dan
 *    wadahnya ikut terisi.
 * 4. Satuan `vh` halaman ini bernilai nol di WebView Rout (pernah terukur),
 *    jadi tidak satu pun aturan di sini boleh memakainya: `height:100vh` dan
 *    `max-height:100vh` sama dengan nol, dan `max-height` nol mematikan
 *    gambar sementara suaranya tetap jalan. Tinggi zona diambil dari pasangan
 *    `top` dan `bottom`, dan `max-height` dibiarkan `none`.
 * 5. Kalau wadah pemutar tetap meninggalkan <video> setinggi nol, tingginya
 *    dipaksa dari lebar jendela (lihat tambalTinggi). Hanya tinggi yang
 *    disentuh; posisinya tetap milik halaman.
 *
 * Tidak ada yang ditulis ulang di situsnya: elemen hanya ditandai lewat
 * data-attribute plus satu <style>. React tidak menghapus attribute yang bukan
 * miliknya, dan penanda dipasang ulang berkala dari sisi Rout supaya tahan
 * terhadap hidrasi maupun render ulang.
 */
internal object ViuFokusScript {

    const val SUMBER = """
(function () {
  'use strict';
  if (window.top !== window.self) return;
  // Hanya jantung yang masih berdenyut (tik <5 detik lalu) yang boleh
  // menolak pemasangan ulang. Install mayat, tanda tertulis tapi jantung
  // beku/tak ada, diganti total, sebab seluruh state-nya di luar window.
  var heart = window.__RoutPemutarHeart | 0;
  if (window.__RoutPemutarFocus && heart && (new Date()).getTime() - heart < 5000) return;
  window.__RoutPemutarFocus = true;
  window.__RoutPemutarHeart = 0;

  var PAGE_RE = /\/ott\/[^\/]+\/[^\/]+\/vod\//;
  var CSS_ID = 'rout-pemutar-focus-css';
  var ATTR_PLAYER = 'data-rout-player';
  var ATTR_HIDE = 'data-rout-hide';
  var ATTR_FILL = 'data-rout-fill';
  var ATTR_LOCK = 'data-rout-lock';
  var ATTR_FULL = 'data-rout-full';
  var SKIP = { SCRIPT: 1, STYLE: 1, NOSCRIPT: 1, TEMPLATE: 1, LINK: 1, META: 1 };

  var chromeDone = false;
  var zoneDone = false;

  function injectCss() {
    if (document.getElementById(CSS_ID)) return;
    // `head` bisa belum ada saat pemantangan dini (onPageStarted):
    // melempar di sini berarti tik pertama mati dan interval tak lahir.
    var root = document.head || document.documentElement;
    if (!root) return;
    var st = document.createElement('style');
    st.id = CSS_ID;
    // Semuanya mengikuti gaya ViuSub, dengan satu pembetulan: satuan `vh`
    // tidak dipakai sama sekali. Di halaman ini `100vh` terukur nol di WebView
    // Rout, sehingga `max-height:100vh` memaksa kotak <video> setinggi nol
    // (layar hitam, suara tetap jalan). Tinggi zona diambil dari pasangan
    // `top` dan `bottom`, bukan dari `vh`.
    st.textContent =
      '[data-rout-hide]{display:none!important}' +
      '[data-rout-player]{position:fixed!important;top:0!important;left:0!important;' +
      'right:0!important;bottom:0!important;' +
      'max-width:none!important;max-height:none!important;aspect-ratio:auto!important;' +
      'z-index:2147483000!important;background:#000!important;overflow:hidden!important;' +
      'margin:0!important;padding:0!important}' +
      '[data-rout-fill]{width:100%!important;max-width:none!important;' +
      'max-height:none!important;align-self:flex-start!important;margin:0!important}' +
      '[data-rout-player] video{width:100%!important;height:auto!important;' +
      'aspect-ratio:16/9!important;max-height:none!important;display:block!important;' +
      'object-fit:contain!important;background:#000!important}' +
      // Saat layar penuh, layar mendatar biasanya lebih lebar dari 16:9. Aturan
      // di atas membuat video 16:9 selebar layar, jadi tingginya melebihi layar
      // dan terpotong. Di layar penuh, isinya ditinggikan penuh lalu
      // `object-fit:contain` yang menyeimbangkan, jadi frame utuh dengan bar
      // hitam di kiri-kanan.
      '[data-rout-full] [data-rout-fill],:fullscreen [data-rout-fill]' +
      '{height:100%!important}' +
      '[data-rout-full] [data-rout-player] video,:fullscreen video,video:fullscreen' +
      '{width:100%!important;height:100%!important;aspect-ratio:auto!important;' +
      'max-height:none!important;object-fit:contain!important}' +
      '[data-rout-lock]{overflow:hidden!important;height:100%!important}';
    (document.head || document.documentElement).appendChild(st);
  }

  /** Wrapper tahan lempar: kesalahan tak boleh membunuh interval. */
  function safeTick() {
    try {
      tick();
      // Jantung: catat kapan tik terakhir benar-benar hidup; guard di atas
      // memakainya untuk menilai install masih hidup atau mayat.
      window.__RoutPemutarHeart = (new Date()).getTime();
    } catch (err) {}
  }

  /** "1" saat zona pemain sudah dipromosikan; dibaca layar sapaan. */
  window.__RoutPemutarFocusReady = '0';

  function markHidden(el) {
    if (!el || SKIP[el.tagName]) return;
    // Rambu tetap: kontrol dan overlay subtitle pemain hidup di elemen
    // bmpui. Apa pun yang bmpui, atau wadah yang MEMUAT elemen bmpui,
    // tidak boleh disembunyikan, dari jalur mana pun ia datang. Wadah
    // halaman bersih (header, info, daftar episode, footer) tak memuat
    // bmpui, jadi tetap tersembui.
    try {
      if (IS_BMPUI(el)) return;
      if (el.querySelector &&
          el.querySelector('[class*="bmpui"],[id*="bmpui"]')) return;
    } catch (err) { return; }
    el.setAttribute(ATTR_HIDE, '1');
  }

  /**
   * Tahap pertama: bersihkan yang sudah jelas sebelum pemain terpasang:
   * portal di luar root aplikasi dan header dalam main. Sisa halaman
   * menunggu zona pemain ditemukan, supaya bagian dalam zona tidak ikut
   * tersapu.
   */
  function hideChrome() {
    // Dijalankan SETIAP tik, bukan sekali: simpul baru dari hidrasi dan
    // perpindahan SPA di dalam situs dikejar terus; kejaran inilah
    // penyembuhannya; tanda lama pada simpul yang masih hidup tak berubah.
    //
    // Membukukan SEMUA anak <main>, termasuk pembungkus pemain: tidak ada
    // lagi tebakan "div pertama tersimpan". Heuristik itu gagal bila
    // varian halaman menaruh Drawer-root sebagai anak pertama dan zona
    // pemain tersapu bersama sisanya. Zona sejati dibuka kembali lewat
    // promote(): rangkainya tak ikut tersembui.
    var app = document.getElementById('__next');
    if (!app) return;
    var outer = document.body.children;
    for (var i = 0; i < outer.length; i++) {
      if (outer[i] !== app) markHidden(outer[i]);
    }
    var main = app.querySelector('main');
    if (!main) return;
    var kids = main.children;
    for (var j = 0; j < kids.length; j++) {
      markHidden(kids[j]);
    }
    chromeDone = true;
  }

  /**
   * <video> "pemain" = ber-area terbesar. Kandidat cadangan: video pertama
   * di luar simpul tersembui, lalu video apa pun: pemain bisa sah
   * berukuran nol sesaat (baru terpasang/tersemat terbalik); audio saja
   * pata layar hitam adalah tanda itu. Tanpa cadangan, zona tidak pernah
   * terpromosikan dan halaman tetap hitam dikehndal tombol CTA.
   */
  function findVideo() {
    var all = document.querySelectorAll('video');
    if (!all.length) return null;
    var best = null;
    var bestArea = 0;
    var plain = null;
    for (var i = 0; i < all.length; i++) {
      var r = all[i].getBoundingClientRect();
      var area = r.width * r.height;
      if (area > 0 && area > bestArea) {
        bestArea = area;
        best = all[i];
      }
      if (!plain && !all[i].closest('[' + ATTR_HIDE + ']')) plain = all[i];
    }
    return best || plain || all[0];
  }

  /**
   * Ancestor <video> pertama yang pembungkus langsungnya <main>, root
   * aplikasi, atau <body>. Kalau pemain hidup di portal di luar main,
   * anchor yang sama tetap bekerja.
   */
  function detectZone(video) {
    var cur = video;
    while (cur) {
      var p = cur.parentElement;
      if (!p) return null;
      if (p.tagName === 'MAIN' || p.id === '__next' || p === document.body) {
        return cur;
      }
      cur = p;
    }
    return null;
  }

  /**
   * Hanya saudara dari tetua zona yang disembunyikan, mulai level zona ke
   * atas: kotak-kotak lain dalam main, isi root di luar main, portal di
   * luar root. Bagian dalam zona tidak disentuh: di sana ada overlay
   * subtitle dan tombol pemain yang harus tetap terekam dan terlihat.
   */
  function hideOffBranch(zone) {
    var cur = zone;
    while (cur && cur.parentElement) {
      var p = cur.parentElement;
      if (p === document.documentElement) break;
      var kids = p.children;
      for (var i = 0; i < kids.length; i++) {
        if (kids[i] !== cur) markHidden(kids[i]);
      }
      cur = p;
    }
  }

  /**
   * Apakah simpul ini bagian kulit pemain (bibson/bmpui). Dari batas ini
   * ke bawah adalah overlay subtitle, kontrol, dan menu pemain: wajib
   * tetap hidup dan tampak, karena itu bagian pemutar yang dipakai pemakai.
   */
  function IS_BMPUI(el) {
    var cl = typeof el.className === 'string' ? el.className : '';
    return cl.indexOf('bmpui') !== -1 || String(el.id || '').indexOf('bmpui') !== -1;
  }

  /**
   * Jaring pengaman tinggi.
   *
   * Halaman Viu meninggalkan wadah pemutar setinggi nol begitu pemutus rasio
   * 56,25%-nya dilepas saat pemain terpasang, dan seluruh gambar ikut hilang
   * walau suaranya jalan. Kalau kotak <video> masih nol setelah aturan di atas
   * berlaku, tingginya dipaksa dari lebar jendela.
   *
   * Hanya tinggi yang disentuh, posisi tidak: pemutar tetap duduk di kedudukan
   * aslinya di halaman, dan lapisan pemain tetap menempel pada kotak yang
   * tingginya kini sama dengan gambarnya.
   */
  function tambalTinggi(z, v) {
    if (v.getBoundingClientRect().height >= 1) return;
    var w = z.clientWidth || window.innerWidth || 0;
    if (w <= 0) return;
    var tinggi = Math.round(w * 9 / 16);
    var u = v;
    while (u && u !== z) {
      u.style.setProperty('height', tinggi + 'px', 'important');
      u.style.setProperty('min-height', '0', 'important');
      u.style.setProperty('max-height', 'none', 'important');
      u = u.parentElement;
    }
    v.style.setProperty('width', '100%', 'important');
    v.style.setProperty('height', tinggi + 'px', 'important');
    v.style.setProperty('max-height', 'none', 'important');
  }

  function promote(zone, video) {
    // Fase bersih membungkus SEMUA anak <main>: pembungkus zona ikut
    // tersembui. Buka rantai zona dulu (dari <video> naik sampai zona),
    // lalu saudaranya disembunyikan lagi oleh hideOffBranch pada tik ini.
    zone.removeAttribute(ATTR_HIDE);
    var u = video;
    while (u && u !== zone) {
      u.removeAttribute(ATTR_HIDE);
      u = u.parentElement;
    }
    hideOffBranch(zone);
    // Di dalam zona pun ada kotak yang bukan pemain: sisi kanan grid
    // berisi info dan daftar episode yang pada layar sempit tumpuk di
    // bawah pemain. Disembunyikan juga, TAPI setiap calon korban
    // diperiksa lebih dulu: kalau ia sendiri elemen bmpui atau MEMUAT
    // elemen bmpui (pembungkus kontrol, overlay subtitle, menu), ia
    // dilewati. Tidak menebak "kulit" dari rantai video: di sebagian
    // varian <video> justru saudara pembungkus overlay, bukan
    // keturunannya. Yang memuat kontrol pemain pasti selamat.
    // Semua hanya ditandai display:none, tidak ada yang dihapus dari DOM.
    var s = video;
    while (s && s !== zone) {
      var p = s.parentElement;
      if (!p) break;
      var sy = p.children;
      for (var i = 0; i < sy.length; i++) {
        if (sy[i] === s) continue;
        try {
          if (IS_BMPUI(sy[i])) continue;
          if (sy[i].querySelector &&
              sy[i].querySelector('[class*="bmpui"],[id*="bmpui"]')) continue;
        } catch (err) { continue; }
        markHidden(sy[i]);
      }
      s = p;
    }
    zone.setAttribute(ATTR_PLAYER, '1');
    var a = video;
    while (a && a !== zone) {
      a.setAttribute(ATTR_FILL, '1');
      a = a.parentElement;
    }
    document.documentElement.setAttribute(ATTR_LOCK, '1');
    document.body.setAttribute(ATTR_LOCK, '1');
    zoneDone = true;
    // Dipasang tiap tik: halaman kerap menulis ulang gaya elemennya sendiri,
    // termasuk saat pemutarnya menyusun ulang tata letak.
    tambalTinggi(zone, video);
  }

  function unmarkAll() {
    var sel = '[' + ATTR_HIDE + '],[' + ATTR_PLAYER + '],[' + ATTR_FILL + ']';
    var els = document.querySelectorAll(sel);
    for (var i = 0; i < els.length; i++) {
      els[i].removeAttribute(ATTR_HIDE);
      els[i].removeAttribute(ATTR_PLAYER);
      els[i].removeAttribute(ATTR_FILL);
    }
    document.documentElement.removeAttribute(ATTR_LOCK);
    document.body.removeAttribute(ATTR_LOCK);
    document.documentElement.removeAttribute(ATTR_FULL);
    chromeDone = false;
    zoneDone = false;
  }

  /**
   * Menandai layar penuh. Halaman Viu memakai Fullscreen API, jadi keadaannya
   * terbaca dari document. Penanda ini yang memicu aturan letterbox di atas.
   */
  function tandaiLayarPenuh() {
    var fs = document.fullscreenElement || document.webkitFullscreenElement;
    var root = document.documentElement;
    if (fs) root.setAttribute(ATTR_FULL, '1');
    else root.removeAttribute(ATTR_FULL);
  }

  function tick() {
    tandaiLayarPenuh();
    injectCss();
    if (PAGE_RE.test(location.pathname)) {
      hideChrome();
      var video = findVideo();
      if (video) {
        var zone = detectZone(video);
        if (zone) promote(zone, video);
      }
      // Zona yang bertanda bisa ikut hilang bila simpulnya digantikan;
      // turunkan statusnya supaya promote dipasang kembali di tik ini.
      if (zoneDone && !document.querySelector('[' + ATTR_PLAYER + ']')) {
        zoneDone = false;
      }
    } else if (chromeDone || zoneDone) {
      unmarkAll();
    }
    window.__RoutPemutarFocusReady = zoneDone ? '1' : '0';
  }

  safeTick();
  setInterval(safeTick, 250);
})();
"""

    /**
     * Kesiapan zona pemutar: `"2"` kalau zona sudah dipromosikan (bentuk
     * akhir), selain itu `"0"`. Dipakai layar sapaan: baru dibuka setelah
     * pemain benar-benar terpasang, bukan sekadar halaman selesai dimuat.
     */
    const val READ_READY =
        "(function(){return window.__RoutPemutarFocusReady === '1' ? '2' : '0'})()"

    /**
     * Rasio 0..1 posisi bawah video terbesar terhadap tinggi jendela, atau -1
     * kalau belum ada video. Dipakai untuk menempelkan bar info tepat di bawah
     * gambarnya, bukan di dasar layar.
     */
    const val READ_VIDEO_BOTTOM =
        "(function(){var vs=document.querySelectorAll('video');if(!vs.length)return -1;" +
            "var best=null,area=0;for(var i=0;i<vs.length;i++){var r=vs[i].getBoundingClientRect();" +
            "var a=r.width*r.height;if(a>area){area=a;best=r;}}" +
            "if(!best)return -1;var h=window.innerHeight||1;" +
            "return Math.max(0,Math.min(1,best.bottom/h))})()"
}
