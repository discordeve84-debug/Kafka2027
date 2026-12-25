# Prompt AI Studio: Home baru + header geser (versi 1.7)

Tempel seluruh isi di bawah garis ini ke AI Studio. Kirim dulu gambar-gambar yang tercantum di bagian "Aset" (satu per satu, karena AI Studio tidak menerima zip), baru kirim prompt ini.

---

Ganti seluruh layar **Home** aplikasi "AI Saya" dengan desain baru berikut. Fitur lain (Chat, Persona, Statistik, Security, File Hermes, drawer, koneksi 9Router/Termux) JANGAN diubah. Naikkan versionCode dan ubah versionName menjadi 1.7.

Gambar `home_pose_1.png` adalah contoh tampilan akhir yang harus ditiru. Gambar `home_atur_waktu.png` adalah contoh tampilan dialog pengaturan hitung mundur. Keduanya hanya referensi, jangan dipakai sebagai gambar di aplikasi.

## 1. Aset

Taruh semua gambar di `res/drawable-nodpi` (nama huruf kecil dengan garis bawah). Gambar di folder `ikon/` diberi awalan `ikon_`, dan gambar di folder `pose/` diberi awalan `pose_`.

Dipakai langsung:
- `pose_1.png`, `pose_2.png` (16:9, bersih tanpa teks): gambar header
- `ikon_ultah.png`, `ikon_tahunbaru.png`, `ikon_atur.png` (96x96, ikon pink transparan): ikon kartu hitung mundur dan tombol pensil
- `tombol_chat`, `tombol_personality`, `tombol_statistik`, `tombol_security`, `tombol_folder`, `tombol_dashboard`, `tombol_kode`, `tombol_pengaturan` (.png, 177x168): tombol akses cepat, ikon sudah menyatu di gambar
- `status_9router.png`: label status 9Router saat aktif

Jangan dipakai sebagai gambar:
- `kartu_ulang_tahun.png` dan `kartu_tahun_baru.png`: angka dan teksnya sudah menyatu di gambar (contoh saja). Kartu harus digambar dengan Compose supaya angkanya hidup.
- `header_pose_1.png` dan `header_pose_2.png`: ada tulisan "Selamat sore" yang menyatu. Pakai `pose_1` dan `pose_2` saja.

Catatan: sudut gambar `tombol_*.png` berwarna putih (tidak transparan). Potong tiap tombol dengan `clip(RoundedCornerShape(30))` (persen) atau bentuk bersudut membulat yang sama dengan gambar, supaya sudut putihnya tidak terlihat di latar gelap.

## 2. Gaya umum

- Latar layar: `#180815`. Aksen pink: `#FF5CAB`. Teks utama putih kemerahmudaan.
- Judul "AI Saya" dan angka besar pakai font serif (`FontFamily.Serif` cukup). Teks lain pakai sans-serif.
- Margin kiri-kanan sekitar 12dp. Isi layar bisa digulir, tombol "Mulai chat" tetap menempel di bawah.

## 3. Susunan dari atas ke bawah

1. **Bilah atas**: ikon hamburger di kiri (membuka drawer yang sudah ada), teks "AI Saya" (serif, pink muda `#FF7DB8`), dan di kanan label status 9Router. Saat 9Router aktif pakai `status_9router.png`. Saat tidak aktif gambar kapsul yang sama dengan titik abu-abu (tanpa gambar).
2. **Header geser** (bagian 4).
3. **Judul "Hitung mundur"** (tebal), lalu dua kartu berdampingan (bagian 5).
4. **Judul "Akses cepat"** (tebal), lalu 8 tombol (bagian 6).
5. **Tombol "Mulai chat"** di bawah (bagian 7).

## 4. Header yang bisa digeser

- Pakai `HorizontalPager` dengan 2 halaman: `pose_1` lalu `pose_2`. Geser ke kiri atau kanan berpindah gambar dengan efek snap (berhenti pas di satu gambar).
- Gambar rasio 16:9, `ContentScale.Crop`, sudut membulat sekitar 20dp, garis tepi pink `#FF5CAB` 1,5dp dengan sedikit cahaya (glow) pink.
- Di pojok kanan atas ada kotak teks tetap (tidak ikut bergeser), latar `#1A0615` transparansi sekitar 72%, sudut 9dp, teks rata kanan:
  - Baris 1 (serif, tebal, 13sp): "Selamat pagi" / "Selamat siang" / "Selamat sore" / "Selamat malam" sesuai jam perangkat. Jam < 11 pagi, < 15 siang, < 18 sore, selain itu malam.
  - Baris 2 (9sp): "Mau mengerjakan apa?"
- Di tengah bawah gambar ada indikator titik: halaman aktif berupa kapsul pink `#FF5CAB` lebar 20dp tinggi 7dp, halaman lain berupa lingkaran 7dp putih transparansi sekitar 50%. Ukuran berubah mulus saat berpindah.
- Teks sapaan dan indikator digambar dengan Compose, bukan bagian dari gambar.

## 5. Kartu hitung mundur

Dua kartu sama lebar, sudut 18dp, latar gradien gelap kemerahan, garis tepi pink tipis. Isi tiap kartu dari atas ke bawah:
- Baris atas: ikon (`ikon_ultah` atau `ikon_tahunbaru`) + nama (pink, tebal) dan di kanan `ikon_atur` (pensil kecil, bisa diketuk)
- Angka besar jumlah hari (serif, putih, sekitar 36sp), lalu teks "hari lagi"
- Sisa waktu `JJ : MM : DD` (jam, menit, detik), diperbarui tiap detik
- Teks tanggal kecil, abu-abu pink

Kartu 1, "Ulang tahun": bawaan tanggal 14 Februari, jam 00.00. Selama pengguna belum mengubahnya, teks tanggal berbunyi "Contoh: 14 Februari 2027". Setelah diubah, tulisan "Contoh:" hilang.
Kartu 2, "Tahun baru": bawaan 1 Januari, jam 00.00, teks tanggal "1 Januari 2027" (tahunnya otomatis tahun berikutnya).

Logika: hitung kejadian berikutnya dari tanggal dan jam yang tersimpan. Kalau sudah lewat tahun ini, pakai tahun depan, jadi berulang setiap tahun. Selisih dengan waktu sekarang dipecah menjadi hari, jam, menit, detik.

Mengetuk pensil membuka **bottom sheet** "Atur hitung mundur" (judul serif pink, sudut atas membulat) berisi tiga kolom isian dan satu tombol:
- Nama (teks)
- Tanggal (mis. "14 Februari", ketuk untuk memilih lewat pemilih tanggal; tahun tidak perlu diisi)
- Jam (mis. "00.00", pakai pemilih jam)
- Tombol "Simpan" lebar penuh, gradien pink

Simpan nama, tanggal, dan jam di tempat penyimpanan pengaturan yang sudah dipakai aplikasi, supaya tetap ada setelah aplikasi ditutup. Tiap kartu disimpan terpisah.

## 6. Akses cepat

Grid 4 kolom, 2 baris. Tiap sel: gambar tombol (sekitar 56dp lebar, rasio 177:168) dan nama di bawahnya (13sp, putih). Urutan dan pemetaannya:

| Baris | Nama | Gambar | Tujuan |
|---|---|---|---|
| 1 | Chat | tombol_chat | layar Chat |
| 1 | Persona | tombol_personality | layar Persona |
| 1 | Statistik | tombol_statistik | layar Statistik |
| 1 | Security | tombol_security | layar Security |
| 2 | File Hermes | tombol_folder | layar File Hermes |
| 2 | 9Router | tombol_dashboard | dashboard 9Router (seperti sekarang) |
| 2 | OpenCode | tombol_kode | OpenCode (seperti sekarang) |
| 2 | Pengaturan | tombol_pengaturan | layar Pengaturan |

Pakai tujuan dan fungsi yang sudah ada di aplikasi, jangan bikin yang baru. Beri efek tekan ringan (sedikit mengecil) saat diketuk.

## 7. Tombol "Mulai chat"

Tombol lebar penuh di bawah layar, tinggi sekitar 52dp, sudut 16dp, gradien horizontal dari `#F0509A` ke `#B7157D`, garis tepi pink terang dengan sedikit glow. Isinya ikon gelembung chat putih dan teks "Mulai chat" (putih, tebal). Diketuk menuju layar Chat.

## 8. Catatan teknis

- Pakai Jetpack Compose seperti bagian aplikasi lainnya.
- Gambar `pose_1.png` dan `pose_2.png` besar (sekitar 2,7 MB). Boleh dikonversi ke WebP atau diperkecil lebarnya menjadi sekitar 1200px supaya APK tidak terlalu berat, selama kualitas tetap bagus.
- Kalau ada bagian yang tidak jelas, pilih yang paling mendekati gambar `home_pose_1.png` dan sebutkan asumsimu di akhir jawaban.
