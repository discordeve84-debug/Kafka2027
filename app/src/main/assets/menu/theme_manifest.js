/* AI Saya - Single Source of Truth for Theme IDs, aliases, and background paths */
(function (w) {
  'use strict';
  var ASSET_BASE = "https://appassets.androidplatform.net/home-theme/";
  var MODES = ["normal", "bikini", "witch", "christmas", "dragon", "cow", "yukata", "wedding", "2", "aphrodite", "manajer", "nun", "polisi", "qipao", "suster", "tomboy", "akademi", "acheron", "cybersoldier", "hachisaku", "imperial", "kafka", "maid", "medea", "raiden", "ramielle", "arlechino", "columbina", "pure", "tactical", "tsaritsa", "blackcrimson", "gothicnun", "officelady", "officetemp", "winterqueen", "crimson", "fatal", "nocturnal", "seductive", "shadow", "bunnygirl", "darkdevil", "darkfantasy", "darksorceress", "gyaru", "heavenlyangel", "medievalfantasy", "remielleangel", "royalqueen", "tamamo", "yukionna"];
  var ALIASES = {"penyihir":"witch","natal":"christmas","naga":"dragon","sapi":"cow","nikah":"wedding","nikah 1":"wedding","nikah1":"wedding","nikah 2":"2","nikah2":"2","wedding2":"2","wedding_2":"2","cyber soldier":"cybersoldier","cyber_soldier":"cybersoldier","imperial elegance":"imperial","imperial_elegance":"imperial","raiden shogun":"raiden","raiden_shogun":"raiden","black crimson":"blackcrimson","black_crimson":"blackcrimson","gothic nun":"gothicnun","gothic_nun":"gothicnun","office lady":"officelady","office_lady":"officelady","office temptations":"officetemp","office_temptations":"officetemp","officetemptations":"officetemp","winter queen":"winterqueen","winter_queen":"winterqueen","fatal command":"fatal","fatal_command":"fatal","shadow operative":"shadow","shadow_operative":"shadow","nocturnal obsession":"nocturnal","nocturnal obssesion":"nocturnal","nocturnal_obsession":"nocturnal","bunny girl":"bunnygirl","bunny_girl":"bunnygirl","dark devil":"darkdevil","dark_devil":"darkdevil","dark fantasy":"darkfantasy","dark_fantasy":"darkfantasy","dark sorceress":"darksorceress","dark_sorceress":"darksorceress","heavenly angel":"heavenlyangel","heavenly_angel":"heavenlyangel","medieval fantasy":"medievalfantasy","medieval_fantasy":"medievalfantasy","remielle angel":"remielleangel","remielle_angel":"remielleangel","royal queen":"royalqueen","royal_queen":"royalqueen","tamamo no mae":"tamamo","tamamo_no_mae":"tamamo","yuki-onna":"yukionna","yuki onna":"yukionna","yuki_onna":"yukionna"};
  function norm(m) {
    var k = String(m || '').trim().toLowerCase();
    if (ALIASES[k]) return ALIASES[k];
    return MODES.indexOf(k) > -1 ? k : 'normal';
  }
  function bgUrlFor(mode) {
    var id = norm(mode);
    return ASSET_BASE + encodeURIComponent(id) + '/bg-home';
  }
  function readAndSync(key) {
    var k = key || 'aisaya_theme';
    try {
      if (w.Android && typeof w.Android.getTheme === 'function') {
        var nv = norm(w.Android.getTheme());
        try { localStorage.setItem(k, nv); } catch (e2) {}
        return nv;
      }
    } catch (e) {}
    try { return norm(localStorage.getItem(k)); } catch (e) { return 'normal'; }
  }
  w.AISAYA_THEMES = { modes: MODES, aliases: ALIASES, assetBase: ASSET_BASE, norm: norm, bgUrlFor: bgUrlFor, readAndSync: readAndSync };
})(window);
