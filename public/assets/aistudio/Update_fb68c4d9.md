Perbarui aplikasi "AI Saya" yang sudah ada. Jangan ubah fungsi dan tampilan lain, dan jangan hapus .github/workflows/apk.yml serta folder unduh. Semua teks bahasa Indonesia.

Saya melampirkan 2 file zip berisi aset PNG. Pakai gambarnya apa adanya, jangan membuat gambar baru.

Jika zip tidak bisa dibuka, BERHENTI dan beri tahu saya.



NAMA APLIKASI BARU: NAMA_BARU



## 0. Pencatatan token (dasar untuk bagian 1 dan 2)

- Ambil "usage" dari respons /chat/completions: prompt_tokens, completion_tokens, total_tokens.

  Jika server mengirim SSE, ambil usage dari potongan terakhir.

- Jika usage tidak ada, perkirakan (jumlah karakter / 4) dan tandai sebagai "perkiraan".

- Simpan tiap pemakaian di tabel Room baru: waktu, model, prompt, completion, total, perkiraan.

- Naikkan versi database dengan Migration yang benar. JANGAN pakai

  fallbackToDestructiveMigration; riwayat chat lama tidak boleh hilang.

- Menghapus chat tidak menghapus catatan token.



## 1. Bar limit token harian (di Pengaturan, bagian atas)

- Kolom "Limit token per hari" (default 100000, bisa diubah, disimpan).

- Bar menunjukkan SISA token hari ini: penuh = belum terpakai, kosong = habis.

  Reset otomatis pukul 00.00 waktu HP.

- Susun dari 3 layer berukuran sama (1200 x 300, rasio 4:1), ditumpuk dengan urutan:

  1) layer_latar.png  2) layer_isi.png  3) layer_bingkai.png

- Potong (clip) layer_isi dari kanan. Isi penuh berada di x = 251 sampai 1069 dari lebar 1200.

  Tepi kanan yang terlihat = lebar * (251 + 818 * sisa) / 1200, dengan sisa antara 0 dan 1.

  Jangan meregangkan atau mengecilkan gambarnya. Beri animasi halus.

- Jika sisa = 0, tampilkan bar_kosong.png.

- bar_penuh.png dan bar_setengah.png hanya acuan tampilan.

- Di bawah bar: "Terpakai X dari Y token (Z%)".

- Saat 80% terpakai tampilkan peringatan. Saat habis, minta konfirmasi sebelum mengirim

  pesan ("Limit harian habis. Tetap kirim?").



## 2. Statistik pemakaian

- Tombol "Statistik pemakaian" di bawah bar, membuka layar baru dengan tombol kembali.

- Tiga tab: Harian, Mingguan, Bulanan, dengan tombol periode sebelumnya / berikutnya.

- Tiap tab: Total token, Rata-rata, Tertinggi, dan grafik batang:

  Harian = per 3 jam (00.00 sampai 21.00), rata-rata per 3 jam.

  Mingguan = Senin sampai Minggu, rata-rata per hari.

  Bulanan = per tanggal sesuai jumlah hari bulan itu, rata-rata per hari.

- Gambar kartu dan grafik dengan Compose dari DATA ASLI. File stats_*.png dan template_*.png

  hanya acuan desain; angka di stats_*.png adalah contoh dan TIDAK boleh dipakai.

- Warna: latar #170A14, kartu #261022, batang #D6246E, batang tertinggi #FF8BC4,

  teks #FFF1F7. Sudut kartu terpotong (cut corner) seperti pada gambar.

- Jika belum ada data: "Belum ada pemakaian".

- Beri keterangan kecil: "Hanya menghitung chat di aplikasi ini".



## 3. Ikon aplikasi

- Adaptive icon: foreground dari ikon_foreground.png, background dari ikon_background.png

  (keduanya 432 x 432, taruh di drawable-xxxhdpi).

- Ikon lama / cadangan (mipmap biasa dan bulat): buat ukurannya dari ikon_512.png.

- Ganti semua ikon bawaan lama, termasuk mipmap-anydpi-v26.



## 4. Nama aplikasi

- Ubah app_name di strings.xml menjadi NAMA APLIKASI BARU di atas. Ganti juga judul di Home,

  judul notifikasi, dan teks lain yang menyebut "AI Saya".

- JANGAN ubah applicationId / package.



## Versi

- versionCode 3, versionName "1.2". Tampilkan "Versi 1.2" di bagian bawah Pengaturan.

- Setelah selesai, sebutkan file yang diubah dan pastikan assembleDebug berhasil.



