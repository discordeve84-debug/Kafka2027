# Prompt: update ke versi 3.7.3 (drawer pas 1 layar dan tidak bisa digulir, wajah karakter tetap terlihat)

Salin semua teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya". Lampirkan hanya `navigation_drawer.html` (gambar sudah tertanam di dalamnya). `drawer_header.webp` adalah cadangan, lampirkan hanya bila diminta.

---

Kamu mengerjakan apk Android "AI Saya" (9Router, folder Hermes di Termux, OpenCode Web). Tugas: (A) naikkan versi ke **3.7.3**, (B) ganti tampilan navigation drawer dengan `navigation_drawer.html` terlampir. Jangan mengubah fitur lain, jangan mengubah halaman Security dan Statistik token, dan laporkan file yang diubah. Ikuti stack proyek yang ada (Compose, XML/View, atau Flutter).

## A. Naik ke versi 3.7.3
1. `versionName = "3.7.3"` dan `versionCode` = nilai sekarang +1. Build debug tetap memakai akhiran `-debug` (terbaca 3.7.3-debug). Flutter: `version: 3.7.3+<build+1>`; Node/web: `"version": "3.7.3"`.
2. Semua teks versi di layar (Pengaturan, Tentang, log debug) membaca `BuildConfig.VERSION_NAME`. Cari sisa teks lama: `grep -rn "3\.7\.2\|3\.7\.1" .`
3. Tambahkan ke CHANGELOG: `3.7.3: drawer pas 1 layar dan tidak bisa digulir, wajah karakter tetap terlihat di bagian atas`.

## B. Ganti navigation drawer
1. Timpa `app/src/main/assets/menu/navigation_drawer.html` dengan file terlampir. Hapus semua salinan drawer lama di proyek: `grep -rn "navigation_drawer\|drawer_header" app/src`. Hanya satu HTML drawer yang boleh dimuat.
2. Gambar background tertanam sebagai `data:image/webp;base64` di HTML, jadi tidak butuh file lain. Jangan menaruh warna latar solid di atas WebView drawer.
3. Muat dengan URL berversi: `file:///android_asset/menu/navigation_drawer.html?v=${BuildConfig.VERSION_NAME}`. Simpan versi terakhir di SharedPreferences/DataStore; bila `versionName` berubah, panggil sekali `webView.clearCache(true)` sebelum memuat, lalu simpan versi baru.
4. Pengaturan WebView drawer sama seperti halaman lain: `javaScriptEnabled`, `allowFileAccess`, `domStorageEnabled`, `setSupportZoom(false)`, `textZoom=100`, latar transparan, `LAYER_TYPE_HARDWARE`. Tambahan agar drawer tidak bisa digulir: `isVerticalScrollBarEnabled=false`, `isHorizontalScrollBarEnabled=false`, `overScrollMode=OVER_SCROLL_NEVER`. Tinggi WebView `match_parent` (penuh dari atas layar sampai bawah, mengikuti safe area) dan tanpa padding tambahan yang mengecilkan tinggi.
5. Drawer **tidak boleh bisa digulir**: semua menu, kartu Sisa token, dan Pengaturan harus terlihat sekaligus. HTML sudah mengatur ini sendiri (`overflow:hidden`, ukuran menu mengecil otomatis di layar pendek). Jangan menambahkan scroll, `ScrollView`, atau tinggi tetap dari sisi native. Jangan mengubah ukuran menu secara manual di sisi native. Ukuran tombol, huruf, dan jarak di HTML memakai satuan `vh` agar menyesuaikan tinggi layar.

## Isi menu (nama persis)
- Grup MENU: Home, Chat, Persona, Statistik token, Security.
- Grup ALAT: File Hermes, Dashboard 9Router, OpenCode Web.
- Bawah: kartu **Sisa token** (bar persen) dan tombol **Pengaturan**.
- id: `home, chat, persona, stat, security, hermes, router, opencode, settings`.

## Jembatan (tidak berubah)
- `Android.onMenuSelected(id, target)` dipanggil saat menu dipilih. Arahkan tiap `id` ke layar yang sesuai.
- `Drawer.setToken(used, limit)` atau `setTokenPercent(0..100)` mengisi bar Sisa token dari data yang sama dengan Statistik token.
- `setActiveMenu(id)` / `Drawer.setActive(id)` dipanggil setiap layar berganti, termasuk saat tombol back, agar sorotan mengikuti layar yang sedang dibuka.

## Uji
- [ ] Versi tampil **3.7.3**; build sukses (`./gradlew assembleDebug`).
- [ ] Buka drawer: seluruh menu, kartu Sisa token, dan tombol Pengaturan terlihat sekaligus; menggeser jari di dalam drawer tidak menggulir apa pun, termasuk di HP berlayar pendek (sekitar 640 dp) dan tinggi (sekitar 900 dp).
- [ ] Wajah karakter terlihat penuh di bagian atas, tidak tertutup menu atau tombol X.
- [ ] Menu yang dipilih mendapat sorotan; menu aktif benar setelah tombol back.
- [ ] Setelah memasang di atas versi sebelumnya, tampilan baru langsung muncul tanpa hapus data aplikasi.
- [ ] Tidak ada zoom, tidak terpotong status bar atau navigation bar, tidak ada latar putih saat memuat.

Laporkan: file yang diubah, lokasi salinan drawer lama yang dihapus, dan bagian yang tidak bisa diperiksa di perangkat.
