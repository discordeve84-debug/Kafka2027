# Prompt untuk agent (Hermes / OpenCode / Claude Code): ganti Navigation Drawer + naik ke debug 2.9

Salin semua teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya".
File yang dilampirkan: `navigation_drawer_app.html` (wajib, sudah berisi gambar di dalamnya), `drawer_hero.webp` dan `drawer_bg.webp` (opsional, hanya cadangan/aset terpisah).

---

Kamu mengerjakan apk Android "AI Saya". Tugasmu ada 3: (A) ganti navigation drawer lama dengan yang baru, (B) perbaiki bug drawer yang tampil ter-zoom saat hamburger ditekan, (C) naikkan versi menjadi debug 2.9. Kerjakan berurutan, jangan mengubah hal lain, dan laporkan file apa saja yang kamu ubah.

## 0. Persiapan
1. Cari tahu stack proyek (Kotlin + Compose, Kotlin + XML/View, Flutter, atau WebView penuh). Cari implementasi drawer yang ada: `ModalNavigationDrawer`, `DrawerLayout`, `NavigationView`, `Drawer(` di Flutter, atau komponen custom. Cari juga tombol hamburger yang membukanya.
2. Buat cadangan: salin file drawer lama ke `*.bak` atau cabang git baru `drawer-neon-v2.9`. Jangan menghapus drawer lama sampai yang baru berjalan.

## A. Pasang drawer baru
Drawer baru adalah satu file HTML mandiri: `navigation_drawer_app.html` (gambar sudah tertanam, tidak butuh internet). Ia ditampilkan di dalam WebView yang mengisi isi drawer.

1. Salin ke `app/src/main/assets/drawer/navigation_drawer_app.html` (Flutter: `assets/drawer/` dan daftarkan di `pubspec.yaml`). Dua file `.webp` boleh ikut disalin ke folder yang sama, tidak dipakai HTML.
2. Isi drawer = **satu WebView** yang memuat `file:///android_asset/drawer/navigation_drawer_app.html`. Ganti isi drawer lama (daftar menu, header, tombol Pengaturan, bar token) dengan WebView ini. Semua tampilan menu kini ada di HTML.
3. Ukuran drawer: lebar tetap **278dp**, tinggi **match_parent** (mulai di bawah status bar seperti drawer lama). Jangan `wrap_content`, jangan memberi `scaleX/scaleY`, `pivot`, atau animasi skala pada drawer atau WebView.
4. Pengaturan WebView (ini kunci anti-zoom, lihat bagian B):
```kotlin
webView.apply {
  setBackgroundColor(Color.TRANSPARENT)
  overScrollMode = View.OVER_SCROLL_NEVER
  isVerticalScrollBarEnabled = false; isHorizontalScrollBarEnabled = false
  settings.apply {
    javaScriptEnabled = true
    allowFileAccess = true
    domStorageEnabled = true
    setSupportZoom(false)
    builtInZoomControls = false
    displayZoomControls = false
    useWideViewPort = true          // hormati <meta viewport> di HTML
    loadWithOverviewMode = false
    textZoom = 100                  // cegah pembesaran teks mengikuti font sistem
    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
  }
  setInitialScale(0)                // 0 = jangan memaksa skala awal
  loadUrl("file:///android_asset/drawer/navigation_drawer_app.html")
}
```
5. Jembatan ke aplikasi:
```kotlin
class DrawerBridge(val onNavigate:(String)->Unit, val onClose:()->Unit) {
  @JavascriptInterface fun navigate(key:String) = Handler(Looper.getMainLooper()).post { onNavigate(key) }
  @JavascriptInterface fun closeDrawer() = Handler(Looper.getMainLooper()).post { onClose() }
}
webView.addJavascriptInterface(DrawerBridge(::handleNav, ::closeDrawer), "Android")
```
   - `key` yang dikirim HTML: `home, chat, persona, statistik, security, file, router, opencode, pengaturan`. Petakan ke layar/aksi yang sudah ada: `file` = folder Hermes, `router` = dashboard 9Router, `opencode` = OpenCode Web, `statistik` = statistik token. Setelah navigasi, tutup drawer.
   - Tombol X di HTML memanggil `Android.closeDrawer()`: tutup drawer native.
6. Dorong data dari aplikasi ke HTML (panggil saat drawer dibuka dan saat datanya berubah):
```kotlin
webView.evaluateJavascript("Drawer.setActive('chat')", null)               // menu yang disorot
webView.evaluateJavascript("Drawer.setToken($used,$limit)", null)           // bar Sisa token (dipakai, batas harian)
webView.evaluateJavascript("Drawer.setStatus('on')", null)                  // 'on' | 'starting' | 'off'
```
   Gunakan nilai yang sama dengan bar token di Pengaturan/Home. Sebelum halaman selesai dimuat, simpan nilainya dan kirim di `onPageFinished`.
7. Hamburger tetap tombol native yang membuka drawer (`drawerState.open()` / `openDrawer(GravityCompat.START)`). Bottom navigation bar sudah dihapus sebelumnya; pastikan tidak muncul lagi.
8. Setelah berjalan, hapus kode drawer lama yang sudah tidak dipakai.

## B. Bug: drawer ter-zoom saat hamburger dibuka
Cari dan perbaiki penyebabnya. Periksa berurutan:
1. Apakah drawer lama/baru memakai `Image`/`ImageView` dengan `ContentScale.Crop`/`centerCrop`/`scaleType` yang memperbesar gambar? Untuk drawer baru tidak ada ImageView: semuanya di WebView.
2. Apakah ada animasi `graphicsLayer { scaleX/scaleY }`, `Modifier.scale`, `animateContentSize`, atau `ViewPropertyAnimator.scale` pada drawer, scrim, atau konten di belakangnya saat drawer terbuka? Hapus. Drawer harus hanya bergeser (translasi), tanpa skala.
3. Apakah lebar drawer ditentukan lewat `fillMaxWidth()`/`match_parent` sehingga ikut melebar, atau lewat dp yang dikalikan densitas dua kali? Tetapkan tepat 278dp.
4. Apakah WebView memakai `useWideViewPort=false` / `initialScale` / font sistem besar (`textZoom`)? Pakai pengaturan di A.4. HTML sudah memakai `<meta viewport ... maximum-scale=1,user-scalable=no>` dan menskalakan dirinya sendiri sesuai lebar WebView, jadi jangan menambah skala lain.
5. Uji dengan ukuran font sistem "Besar" dan "Display size" besar: tampilan tidak boleh berubah.
Tambahkan log sementara di `onPageFinished`: `evaluateJavascript("innerWidth+'x'+innerHeight+' dpr='+devicePixelRatio")` dan laporkan hasilnya. Normalnya lebarnya sekitar 278 (CSS px) dan tingginya sekitar 760.

## C. Naik ke debug version 2.9
1. Android Gradle: di `app/build.gradle(.kts)` set `versionName = "2.9"` dan naikkan `versionCode` +1 dari nilai sekarang. Di `buildTypes { debug { versionNameSuffix = "-debug" } }` (jika belum ada). Hasilnya terbaca "2.9-debug".
   - Flutter: `pubspec.yaml` → `version: 2.9.0+<build+1>`. Proyek Node/web: `package.json` → `"version": "2.9.0"`.
2. Jika aplikasi menampilkan versi/debug di layar (mis. di Pengaturan, bagian log debug Termux, atau tentang), ubah teksnya menjadi **Debug 2.9**. Ambil dari `BuildConfig.VERSION_NAME`, jangan menulis ulang manual. Cari string lama dengan `grep -rn "2\.[0-9]" --include=*.kt --include=*.xml --include=*.dart`.
3. Jika ada file catatan perubahan (CHANGELOG/point.md), tambahkan baris: `2.9-debug: navigation drawer neon baru (WebView), perbaikan drawer ter-zoom`.

## Uji sebelum selesai
- [ ] Hamburger membuka drawer tanpa zoom, ukuran sama seperti drawer lama (278dp, mulai di bawah status bar).
- [ ] Semua 9 item mengarah ke layar yang benar; Home/Chat/Persona/Statistik/Security tersorot sesuai layar aktif.
- [ ] "Sisa token" mengikuti nilai token harian yang sebenarnya; 0 = bar kosong.
- [ ] Tombol X, ketuk area gelap, dan geser ke kiri menutup drawer.
- [ ] Tidak ada layar putih saat drawer dibuka pertama kali (latar WebView transparan).
- [ ] Versi tampil 2.9-debug. Build debug sukses (`./gradlew assembleDebug`).
Laporkan: file yang diubah, hasil log `innerWidth x innerHeight`, dan penyebab zoom yang ditemukan.
