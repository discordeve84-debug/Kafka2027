# Prompt: Update "AI Saya" ke versi 2.4 (build debug) — judul Home jadi "KAFKA"

Kamu adalah developer Android (Kotlin + Jetpack Compose). Update aplikasi ke **versi 2.4** dan buat **build debug** (APK debug) untuk dites. Perubahan hanya satu: **teks judul di header layar Home** diganti dari "AI Saya" menjadi **"KAFKA"**. Jangan ubah bagian lain (slider gambar, hitung mundur, Terakhir dibuka, Mulai chat, drawer, chat, persona, security, pengaturan, 9Router, Termux). Semua perbaikan versi 2.3 (hitung mundur berdasarkan selisih hari kalender, gambar header 16:9, dll.) harus tetap utuh.

## File acuan (saya unggah bersama prompt ini)
- `home_kafka_v2_4.html` — hasil jadi layar Home. Ikuti tampilan judul di file ini.
- `preview_home_v2_4.png` — gambar hasil jadinya (canvas 803 x 1785 px, setara 360 dp lebar).
- Gambar asli: `pose_1.png`, `pose_2.png`, `gambar_samping_1.png`, `gambar_samping_2.png` (sudah dipakai sejak 2.3, tidak berubah).

## Perubahan 1 — teks judul header Home
- Ganti teks "AI Saya" menjadi **KAFKA** (huruf kapital semua). Gunakan string resource, mis. `home_title`, jangan ditulis langsung di kode.
- Gaya (dari HTML, canvas 803 px = 360 dp, skala 0,448):
  - Font serif (Playfair Display jika ada di proyek, jika tidak `FontFamily.Serif`), berat normal.
  - Ukuran 44 px ≈ **20 sp**; jarak antarhuruf (letter spacing) 5 px ≈ **2 sp**.
  - Warna `#FFD9EF`; bayangan teks merah muda `rgba(255,80,190,.55)` dengan blur ±14 px (≈ 6 dp).
  - Posisi tidak berubah: kiri 150 px (≈ 67 dp), sejajar vertikal dengan tombol hamburger dan chip 9Router. Satu baris, tidak dipotong.
- Yang **tidak** diubah kecuali saya minta: nama aplikasi di launcher (`app_name`), judul di drawer, dan teks lain yang memuat "AI Saya".

## Perubahan 2 — versi dan build debug
- `versionName` = **"2.4"**, `versionCode` naik 1 dari nilai sekarang.
- Pastikan build type **debug** bisa dibangun tanpa error: `./gradlew assembleDebug`. Keluaran: `app/build/outputs/apk/debug/app-debug.apk`.
- Jangan menulis password, API key, atau keystore di kode. Build debug memakai debug keystore bawaan Android.
- Jangan mengubah konfigurasi release (minify, signing) dan jangan menghapus dependensi.

## Hasil yang harus benar
- Header Home menampilkan **KAFKA** (bukan "AI Saya"), serupa dengan `preview_home_v2_4.png`.
- Hitung mundur pada 2 Desember 2026 tetap: Ulang tahun (9 Juli 2027) = **219** hari, Tahun baru (1 Januari 2027) = **30** hari. Unit test hitungan dari versi 2.3 tetap lulus.
- Layar Home di ukuran 360 x 640 dan 360 x 800 dp tidak ada yang bergeser atau terpotong.

## Yang harus dijaga
- Tampilkan seluruh kode file yang berubah, lengkap (bukan potongan).
- Setelah selesai, tulis ringkas: file apa saja yang berubah, dan perintah build debug yang dipakai.
