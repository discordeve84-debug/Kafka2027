# Prompt: update versi debug ke 3.7.2 (perbaikan background navigation drawer)

Salin semua teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya". Lampirkan `navigation_drawer.html` (gambar sudah tertanam, tidak butuh internet) dan `drawer_header.webp` (cadangan, opsional).

---

Kamu mengerjakan apk Android "AI Saya" (9Router, folder Hermes di Termux, OpenCode Web). Tugas: (A) naikkan versi debug ke **3.7.2**, (B) perbaiki background navigation drawer agar memakai gambar baru yang benar-benar tampil. Jangan mengubah fitur lain, jangan mengubah desain halaman Security dan Statistik token, dan laporkan file yang diubah. Ikuti stack proyek yang ada (Compose, XML/View, atau Flutter).

## A. Naik ke versi 3.7.2 (debug)
1. `app/build.gradle(.kts)`: `versionName = "3.7.2"`, `versionCode` = nilai sekarang +1, dan `buildTypes.debug { versionNameSuffix = "-debug" }` (hasil terbaca **3.7.2-debug**). Flutter: `version: 3.7.2+<build+1>`; Node/web: `"version": "3.7.2"`.
2. Semua teks versi di layar (Pengaturan, Tentang, log debug) harus membaca `BuildConfig.VERSION_NAME`. Cari sisa teks lama: `grep -rn "3\.7\.1" .`
3. Tambahkan ke CHANGELOG/point.md: `3.7.2: perbaikan background navigation drawer (gambar tertanam di HTML, cache WebView dibersihkan saat versi berubah)`.

## B. Perbaiki background navigation drawer
Masalah: setelah gambar diganti, background drawer tidak berubah di apk. Penyebab yang mungkin: HTML lama masih dimuat dari cache WebView atau dari salinan assets lain, atau `drawer_header.webp` terpisah tidak ditemukan.

1. Timpa `app/src/main/assets/menu/navigation_drawer.html` dengan file terlampir. Gambar sudah tertanam sebagai `data:image/webp;base64`, jadi tidak bergantung pada file lain.
2. Cari dan hapus semua salinan lama drawer di proyek: `grep -rn "navigation_drawer\|drawer_header" app/src` dan pastikan hanya ada satu HTML drawer yang dimuat. Jika `drawer_header.webp` lama masih ada di assets, timpa dengan file terlampir atau hapus bila tidak dipakai.
3. Muat dengan URL berversi supaya cache tidak dipakai: `file:///android_asset/menu/navigation_drawer.html?v=${BuildConfig.VERSION_NAME}`.
4. Simpan versi terakhir di DataStore/SharedPreferences. Bila `versionName` berbeda dari yang tersimpan, panggil sekali `webView.clearCache(true)` sebelum memuat, lalu simpan versi baru.
5. Pastikan WebView drawer memakai pengaturan yang sama seperti halaman lain: `javaScriptEnabled`, `allowFileAccess`, `domStorageEnabled`, `setSupportZoom(false)`, `textZoom=100`, latar transparan, `LAYER_TYPE_HARDWARE`.
6. Jangan menaruh warna latar solid di atas WebView drawer (pada layout, Compose, atau Fragment) karena akan menutupi gambar.
7. Jembatan dan API tidak berubah: `Android.onMenuSelected(id, target)`, `Drawer.setToken(used, limit)`, `setActiveMenu(id)`.

## Uji
- [ ] Versi tampil **3.7.2-debug**; `./gradlew assembleDebug` sukses.
- [ ] Buka drawer: background memakai gambar baru di seluruh drawer, menu tetap terbaca.
- [ ] Setelah memasang di atas versi 3.7.1, gambar langsung berubah tanpa perlu hapus data aplikasi.
- [ ] Menu terpilih mendapat sorotan; menu aktif benar setelah tombol back.
- [ ] Bar Sisa token masih sama dengan angka di Statistik token.
- [ ] Tidak ada zoom, tidak terpotong status bar atau navigation bar, tidak ada latar putih saat memuat.

Laporkan: file yang diubah, lokasi salinan drawer lama yang dihapus, dan bagian yang tidak bisa diperiksa di perangkat.
