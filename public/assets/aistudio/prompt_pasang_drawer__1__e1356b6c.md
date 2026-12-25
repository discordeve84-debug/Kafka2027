# PROMPT: Ganti Navigation Drawer lama dengan yang baru + naikkan ke debug version 2.7

Kamu sedang mengerjakan aplikasi Android "AI Saya" (tema succubus/dark-fantasy; memakai 9Router, folder Hermes di Termux, OpenCode Web). Kerjakan dua hal: (A) ganti navigation drawer lama dengan desain baru, (B) naikkan versi ke debug 2.7. Jangan ubah fitur lain.

## Langkah 0 — Pelajari proyek dulu
1. Cari tahu stack-nya (Kotlin XML / Jetpack Compose / Flutter / React Native / WebView murni) dan cari kode drawer lama (cari: DrawerLayout, ModalNavigationDrawer, NavigationView, Drawer(, nav_header, menu_drawer).
2. Catat daftar tujuan menu yang sudah ada dan route/aksinya. Pertahankan perilakunya.

## A. Ganti drawer
File desain: `navigation_drawer_neon_9x16.html` (self-contained; semua gambar sudah tertanam).
Jalankan dalam **mode aplikasi** dengan menambah `?app&top=<tinggi status bar dalam dp>` pada URL, contoh `file:///android_asset/drawer/navigation_drawer_neon_9x16.html?app&top=37`. Mode ini hanya menampilkan drawer (tanpa status bar/halaman palsu), latar transparan, scrim gelap di sisi kanan, dan tinggi menyesuaikan layar.

1. Salin file HTML ke `app/src/main/assets/drawer/` (atau folder asset setara di stack-mu).
2. Buat WebView transparan **selebar dan setinggi layar**, diletakkan di atas konten (overlay) saat drawer dibuka, bukan di dalam kolom sempit:
   - `webView.setBackgroundColor(Color.TRANSPARENT)`, `settings.javaScriptEnabled = true`, `allowFileAccess = true`
   - tidak ada scroll/overscroll; matikan long-press.
3. Pasang jembatan JavaScript bernama `Android`:
   - `@JavascriptInterface fun navigate(key: String)` — dipanggil saat menu diketuk. Kunci: `home, chat, persona, statistik, security, file, router, opencode, pengaturan`. Petakan ke tujuan lama (Home→layar Home, Chat→Chat, Persona→Persona, statistik→Statistik token, security→Security, file→File Hermes, router→Dashboard 9Router, opencode→OpenCode Web, pengaturan→Pengaturan).
   - `@JavascriptInterface fun closeDrawer()` — dipanggil saat tombol X / ketuk area gelap / geser ke kiri; sembunyikan overlay (jalankan di UI thread).
4. Saat drawer dibuka (tombol hamburger), tampilkan overlay lalu panggil lewat `evaluateJavascript`:
   - `Drawer.open()`
   - `Drawer.setActive('<kunci-layar-aktif>')`
   - `Drawer.setStatus('on' | 'starting' | 'off')` sesuai status 9Router nyata
   - `Drawer.setToken(<token terpakai hari ini>, <limit harian>)` memakai data bar token yang sudah ada
   Muat ulang status/token setiap kali dibuka. Tombol Back harus menutup drawer dulu.
5. Hapus drawer lama (layout, menu XML, header, style, string yang tidak terpakai) dan **bottom navigation bar sudah tidak dipakai** — navigasi hanya lewat tombol hamburger.
6. Tinggi status bar: ambil dari window insets, kirim ke parameter `top` (dp).

## B. Naikkan versi ke debug 2.7
1. Temukan tempat versi didefinisikan (`build.gradle(.kts)` → `versionName`/`versionCode`, atau `pubspec.yaml`, atau `package.json`/`app.json`).
2. Set `versionName = "2.7"` dan naikkan `versionCode` +1 dari nilai sekarang.
3. Untuk build debug, beri sufiks: `debug { versionNameSuffix = "-debug" }` sehingga tampil `2.7-debug`.
4. Tampilkan teks kecil "Versi 2.7 (debug)" di menu Pengaturan (bagian bawah) bila belum ada; ambil dari `BuildConfig.VERSION_NAME` agar tidak ditulis manual.
5. Jika ada changelog/README, tambahkan baris: "2.7 — Navigation drawer baru (neon 9:16)".

## Verifikasi (wajib)
- Build debug berhasil: `./gradlew assembleDebug` (atau perintah setara) tanpa error.
- Hamburger membuka drawer; X, ketuk area gelap, geser kiri, dan Back menutupnya.
- Tiap dari 8 menu + Pengaturan membuka layar yang benar; item aktif menyala sesuai layar.
- Bar "Sisa token" menunjukkan persentase nyata (uji 100%, 38%, 0%); status 9Router berubah sesuai kondisi.
- Tidak ada sisa bottom navigation bar atau drawer lama; versi di Pengaturan = 2.7-debug.
Laporkan file yang diubah dan hasil tiap poin verifikasi.
