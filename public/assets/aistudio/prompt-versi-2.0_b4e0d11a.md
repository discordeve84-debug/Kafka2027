# Prompt versi 2.0 (tempel ke AI Studio)

Ubah aplikasi "AI Saya" (Kotlin + Jetpack Compose) dari versi 1.9 ke 2.0. Jangan ubah fitur lain. Ikuti gambar di mockup/mockup_menu_v2.html.

## 1. Layar Home
- Header gambar geser + sapaan: tetap seperti sekarang.
- Hitung mundur (Ulang tahun 9 Juli, Tahun baru 1 Januari): perbaiki. Pakai java.time (ZonedDateTime + ChronoUnit) dengan zona waktu HP. Target = tanggal berikutnya yang belum lewat (kalau sudah lewat, pakai tahun depan). Tampilan: angka hari besar, tulisan "hari lagi", di bawahnya jam:menit:detik yang jalan tiap 1 detik, di bawahnya tanggal. Tombol pensil tetap untuk ubah tanggal.
- HAPUS bagian "Akses cepat" (grid 4x2).
- Di tempatnya, buat satu baris 2 kotak:
  - KIRI "Terakhir dipakai": tampilkan menu terakhir yang dibuka sebelum aplikasi ditutup (ikon + nama, contoh Chat). Simpan nama menu di DataStore tiap pindah menu. Kalau ditekan, langsung buka menu itu. Kalau belum ada data, tampilkan Chat.
  - KANAN: 2 gambar yang bisa digeser (HorizontalPager, 2 halaman, titik penunjuk di bawah, geser kiri/kanan seperti header). Halaman 1 = slider_kanan_1.jpg, halaman 2 = slider_kanan_2.jpg. Rasio kotak 471:438, sudut membulat, garis pink.
- Tombol "Mulai chat" di bawah tetap.

## 2. Layar loading
- Pill "9Router terhubung" hilang saat bar loading di bawah video sudah 100%. Ruang pill tetap (jangan geser layout).

## 3. Pengaturan (sederhanakan, hanya ini)
1. Bar pemakaian token hari ini
2. Limit token per hari (angka bisa diubah)
3. Statistik pemakaian
4. Alamat 9Router
5. API key 9Router (disembunyikan, ada tombol mata; jangan ditulis ke log)
6. Nama model
7. Folder Hermes
8. Saklar "Matikan 9Router saat keluar"
9. Lokasi: Mati / Perkiraan / Akurat + status Aktif + tombol Cek lokasi (seperti sekarang)
10. Log debug Termux
Hapus pengaturan lain yang tidak ada di daftar ini.

## Aset
Salin isi folder aset/ ke res/drawable-nodpi (nama huruf kecil, tanpa spasi). Aset baru: slider_kanan_1.jpg, slider_kanan_2.jpg. Sisanya aset lama yang masih dipakai.
