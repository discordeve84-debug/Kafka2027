/* AI Saya - Theme Core Shared Runtime (single source: theme_manifest.js) */
(function (w, d) {
  'use strict';
  var cs = d.currentScript;
  var slot = (cs && cs.getAttribute('data-slot')) || 'bg-security';
  var KEY = 'aisaya_theme';
  var MODES = ["normal", "bikini", "witch", "christmas", "dragon", "cow", "yukata", "wedding", "2", "aphrodite", "manajer", "nun", "polisi", "qipao", "suster", "tomboy", "akademi", "acheron", "cybersoldier", "hachisaku", "imperial", "kafka", "maid", "medea", "raiden", "ramielle", "arlechino", "columbina", "pure", "tactical", "tsaritsa", "blackcrimson", "gothicnun", "officelady", "officetemp", "winterqueen", "crimson", "fatal", "nocturnal", "seductive", "shadow", "bunnygirl", "darkdevil", "darkfantasy", "darksorceress", "gyaru", "heavenlyangel", "medievalfantasy", "remielleangel", "royalqueen", "tamamo", "yukionna"];
  var ALIASES = {"penyihir":"witch","natal":"christmas","naga":"dragon","sapi":"cow","nikah":"wedding","nikah 1":"wedding","nikah1":"wedding","nikah 2":"2","nikah2":"2","wedding2":"2","wedding_2":"2","cyber soldier":"cybersoldier","cyber_soldier":"cybersoldier","imperial elegance":"imperial","imperial_elegance":"imperial","raiden shogun":"raiden","raiden_shogun":"raiden","black crimson":"blackcrimson","black_crimson":"blackcrimson","gothic nun":"gothicnun","gothic_nun":"gothicnun","office lady":"officelady","office_lady":"officelady","office temptations":"officetemp","office_temptations":"officetemp","officetemptations":"officetemp","winter queen":"winterqueen","winter_queen":"winterqueen","fatal command":"fatal","fatal_command":"fatal","shadow operative":"shadow","shadow_operative":"shadow","nocturnal obsession":"nocturnal","nocturnal obssesion":"nocturnal","nocturnal_obsession":"nocturnal","bunny girl":"bunnygirl","bunny_girl":"bunnygirl","dark devil":"darkdevil","dark_devil":"darkdevil","dark fantasy":"darkfantasy","dark_fantasy":"darkfantasy","dark sorceress":"darksorceress","dark_sorceress":"darksorceress","heavenly angel":"heavenlyangel","heavenly_angel":"heavenlyangel","medieval fantasy":"medievalfantasy","medieval_fantasy":"medievalfantasy","remielle angel":"remielleangel","remielle_angel":"remielleangel","royal queen":"royalqueen","royal_queen":"royalqueen","tamamo no mae":"tamamo","tamamo_no_mae":"tamamo","yuki-onna":"yukionna","yuki onna":"yukionna","yuki_onna":"yukionna"};
  var ASSET_BASE = "https://appassets.androidplatform.net/home-theme/";
  var root = d.documentElement, current = null, ch = null, preview = false;
  function norm(m) {
    if (w.AISAYA_THEMES && w.AISAYA_THEMES.norm) return w.AISAYA_THEMES.norm(m);
    var k = String(m || '').trim().toLowerCase();
    if (ALIASES[k]) return ALIASES[k];
    return MODES.indexOf(k) > -1 ? k : 'normal';
  }
  function bgUrl(m) {
    if (w.AISAYA_THEMES && w.AISAYA_THEMES.bgUrlFor) return w.AISAYA_THEMES.bgUrlFor(m);
    return ASSET_BASE + encodeURIComponent(norm(m)) + '/bg-home';
  }
  function stored() {
    if (w.AISAYA_THEMES && w.AISAYA_THEMES.readAndSync) return w.AISAYA_THEMES.readAndSync(KEY);
    try {
      if (w.Android && typeof w.Android.getTheme === 'function') {
        var nv = norm(w.Android.getTheme());
        try { localStorage.setItem(KEY, nv); } catch (e2) {}
        return nv;
      }
    } catch (e) {}
    try { return norm(localStorage.getItem(KEY)); } catch (e) { return 'normal'; }
  }
  function apply(mode) {
    mode = norm(mode);
    root.style.setProperty('--img-' + slot, 'url("' + bgUrl(mode) + '")');
    root.setAttribute('data-theme', mode);
    if (current !== mode) {
      current = mode;
      try { d.dispatchEvent(new CustomEvent('theme:change', { detail: { theme: mode } })); } catch (e) {}
    }
    return mode;
  }
  function set(mode) {
    mode = norm(mode);
    try { localStorage.setItem(KEY, mode); } catch (e) {}
    apply(mode);
    try { if (ch) ch.postMessage(mode); } catch (e) {}
    try { if (w.Android && w.Android.onThemeSelected) w.Android.onThemeSelected(mode); } catch (e) {}
    return mode;
  }
  function sync() { if (!preview && stored() !== current) apply(stored()); }
  var q = null;
  try { q = new URLSearchParams(location.search).get('theme'); } catch (e) {}
  var nq = q ? norm(q) : null;
  preview = !!(q && MODES.indexOf(nq) > -1);
  apply(preview ? nq : stored());
  try { ch = new BroadcastChannel(KEY); ch.onmessage = function (e) { if (!preview) apply(e.data); }; } catch (e) {}
  w.addEventListener('storage', function (e) { if (e.key === KEY && !preview) apply(norm(e.newValue)); });
  w.addEventListener('pageshow', sync);
  w.addEventListener('focus', sync);
  d.addEventListener('visibilitychange', function () { if (!d.hidden) sync(); });
  w.Theme = { get: function () { return current; }, set: set, modes: MODES.slice() };
  w.setTheme = set;
})(window, document);
