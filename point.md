# Catatan Perubahan AI Saya

## v3.8.1
- **Slider HTML WebView di Menu Home**:
  - Memasang slider HTML (`home_banner_slide.html` 16:9 di atas *Hitung mundur* dan `home_side_slide.html` 9:16 di samping kanan *Terakhir dibuka* + *Horoskop*) memakai PNG resolusi asli tertanam agar tampil tajam, tanpa buram, dan tetap presisi pada posisi masing-masing.
  - Menyertakan interaksi geser/swipe halus, ketuk titik indikator, auto-advance (5 dtk banner / 6,5 dtk kartu kanan), jeda saat navigation drawer dibuka atau *reduce motion* aktif, serta pemotongan sudut membulat 18dp dan bingkai pink.
- **Menu Pengaturan (Horoskop & Latar Kedua)**:
  - Menambahkan kartu ungu **Horoskop** tepat setelah *Limit token roleplay hari ini* dan sebelum bagian *Chat biasa (9Router)*.
  - Menyediakan 12 tombol zodiak (Aries hingga Pisces) dalam grid 4 kolom; pilihan zodiak langsung tersimpan ke penyimpanan aplikasi (`SettingsRepository`).
  - Menambahkan tajuk bagian *Chat biasa (9Router)* dan memperbarui latar belakang Pengaturan sesuai desain latar kedua (`drawer_bg`).
- **Menu Home (Non-Scroll, Horoskop & Chip Sejajar)**:
  - Menghapus scroll di Home dengan penyesuaian proporsional rasio 16:9 dan 9:16 agar selalu muat satu layar di berbagai ukuran HP tanpa memotong gambar.
  - Mengecilkan kartu **Terakhir dibuka** dengan 2 chip *Sebelumnya* sejajar satu baris dan menaruh kartu **Horoskop** (default Leo jika belum dipilih, mengetuknya langsung membuka Pengaturan > Horoskop) di bawahnya dengan 3 persentase harian deterministik (Cinta, Karier, Uang dalam rentang 40–99%).
- **Keamanan & Privasi**: Tidak ada API key maupun password yang ditulis pada kode atau catatan.
