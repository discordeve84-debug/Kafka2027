# Prompt 2.1 — Layar HOME

Tempel isi file ini ke chat AI Studio Gemini (proyek "AI Saya", Kotlin + Jetpack Compose).
Sebelum kirim, unggah juga file zip aset: **Home.zip** (di dalamnya ada `home2_succubus.zip` dan `demo_home.html`).

---

## Tugas

Ganti tampilan layar **Home** sesuai desain baru di bawah, lalu naikkan versi aplikasi ke **2.1**.
Ubah hanya layar Home dan versi. Jangan ubah layar lain (Chat, Persona, Security, Pengaturan, Loading) dan jangan ubah logika koneksi 9Router.

## Versi

- `versionName = "2.1"`
- `versionCode` dinaikkan 1 angka dari yang sekarang
- Jangan tulis angka versi di dalam kode layar. Baca dari BuildConfig atau PackageInfo.

## Aset

1. Ekstrak `home2_succubus.zip`.
2. Salin ke `res/drawable` hanya 4 gambar ini:
   - `header_1.png`, `header_2.png` (972×516, untuk slider header atas)
   - `gambar_samping_1.png`, `gambar_samping_2.png` (470×835, untuk slider kanan bawah)
3. File lain di zip (`kartu_*.png`, `tombol_mulai_chat.png`, `home_halaman_1.png`, `home_halaman_2.png`) hanya contoh tampilan, teksnya sudah menempel di gambar. **Jangan dipakai di aplikasi.** Buat kartu dan tombolnya dengan Compose.
4. `demo_home.html` adalah acuan ukuran, warna, dan perilaku. Buka dan baca kodenya. Jangan dimasukkan ke aplikasi.

## Urutan tampilan dari atas ke bawah

Latar: gradasi radial `#3d0d30` → `#190916` → `#12060f`. Lebar konten maksimal 400dp, padding kiri-kanan 18dp.

1. **Bar atas** (tinggi 64dp): ikon menu (buka navigation drawer), tulisan "AI Saya" (Crimson Text Bold 25sp, warna `#ff8cc6`), di kanan pil kecil "● 9Router" (titik hijau `#4ee6a8`, status koneksi 9Router yang sudah ada).
2. **Header geser** (tinggi 172dp, sudut 18dp, garis 1,5dp `#ff5cab`, sedikit cahaya pink):
   - 2 gambar (`header_1`, `header_2`) bisa digeser kiri-kanan, berhenti pas di tiap gambar (snap).
   - Titik indikator di bawah tengah (yang aktif memanjang dan berwarna `#ff5cab`).
   - Pojok kanan atas: kotak gelap transparan berisi **"Selamat pagi/siang/sore/malam"** (Crimson Text Bold 12sp) dan di bawahnya "Mau mengerjakan apa?" (8,5sp). Pagi sebelum jam 11, siang sebelum 15, sore sebelum 18, selain itu malam.
3. Tulisan **"Hitung mundur"** (13sp, bold).
4. **2 kartu hitung mundur** sejajar (masing-masing tinggi 108dp, sudut 16dp, garis `#8a2b63`):
   - Kartu kiri "Ulang tahun" (ikon kue), kartu kanan "Tahun baru" (ikon bintang).
   - Ikon pensil di pojok kanan atas kartu untuk mengatur.
   - Angka hari besar (Crimson Text Bold 38sp) + kata "hari".
   - Di bawahnya: "10 jam 16 menit 12 detik" (menit dan detik 2 digit), diperbarui **tiap 1 detik**.
   - Paling bawah: tanggal target, contoh "9 Juli 2027". Kalau jam bukan 00:00, tambahkan ", 08:30".
   - Nilai awal: Ulang tahun = **9 Juli 2027** (bulan ke-7, hati-hati salah bulan), Tahun baru = **1 Januari 2027**. Keduanya "ulangi setiap tahun".
   - Aturan: kalau target sudah lewat dan "ulangi setiap tahun" aktif, loncat ke tahun berikutnya. Kalau sudah lewat dan tidak diulang, tampilkan **"Hari ini!"**.
   - Pakai `LocalDateTime` dan `ChronoUnit` dengan bulan 1–12. Jangan pakai bulan 0–11.
5. **Baris bawah**, 2 bagian (tinggi sama 250dp, jarak 10dp):
   - **Kiri: kartu "Terakhir dibuka"** (sudut 16dp, garis `#8a2b63`).
     - Tombol besar berisi menu yang paling terakhir dibuka: kotak ikon 44dp, nama menu (16sp bold), "Lanjutkan ›". Latar gradasi `#b8127a` ke `#4a1038`, garis `#ff5cab`.
     - Tulisan kecil "Sebelumnya", lalu 2 tombol kecil (tinggi 36dp, ikon + nama) untuk 2 menu sebelumnya.
   - **Kanan: slider gambar** `gambar_samping_1` dan `gambar_samping_2`. Tinggi 250dp, rasio lebar:tinggi = 941:1672, sudut 16dp, garis `#ff5cab`, bisa digeser seperti header, ada titik indikator.
6. **Tombol "Mulai chat"** di paling bawah, lebar penuh, tinggi 46dp, sudut 13dp, gradasi `#f0519b` ke `#b8127a`, garis `#ff5cab`, ikon chat + teks bold 14,5sp. Menekan tombol membuka Chat.

Tombol "Akses cepat" 4×2 sudah tidak ada. Jangan dibuat lagi.

## Perilaku "Terakhir dibuka"

- Daftar menu: Chat, Persona, Statistik token, Security, File Hermes, Dashboard 9Router, OpenCode Web, Pengaturan.
- Simpan 3 menu terakhir (yang terbaru paling depan) secara permanen (DataStore atau SharedPreferences), jadi tetap ada setelah aplikasi ditutup.
- Isi awal kalau belum pernah ada: Chat, Persona, Security.
- **Setiap kali menu apa pun dibuka**, dari Home, dari navigation drawer, atau dari mana saja, catat sebagai terbaru. Jangan hanya mencatat saat tombol di Home ditekan.
- Menekan tombol besar atau tombol "Sebelumnya" membuka menu itu dan memindahkannya ke posisi paling depan.

## Mengatur hitung mundur

Menekan ikon pensil membuka bottom sheet "Atur hitung mundur" (latar `#1d0b19`, garis atas `#ff5cab`, sudut atas 24dp):

- Kolom **Nama** (maksimal 24 huruf)
- Kolom **Tanggal** (pemilih tanggal)
- Kolom **Jam** (pemilih jam)
- Kotak centang **"Ulangi setiap tahun"**
- Tombol **Batal** dan **Simpan**. Kalau tanggal kosong, Simpan tidak jalan.

Hasil disimpan permanen dan langsung tampil di kartu.

## Selesai kalau

- Home tampil mirip `home_halaman_1.png` dan `home_halaman_2.png` (gambar contoh)
- Hitung mundur benar (Ulang tahun sekitar 218 hari dari 2 Desember 2026, Tahun baru 29 hari) dan berjalan tiap detik
- "Terakhir dibuka" berubah dan tetap ada setelah aplikasi ditutup lalu dibuka lagi
- Aplikasi ter-build tanpa error dengan versi 2.1

Setelah selesai, tolong tulis ringkasan perubahan dalam bahasa Indonesia sederhana.
