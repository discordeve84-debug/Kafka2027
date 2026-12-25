# Prompt: Menu Mode Theme Aplikasi Kafka (Part 1 dan Part 2)

Kamu adalah developer Android dan WebView. Ganti menu Mode Theme di aplikasi Kafka dengan versi baru. Jangan mengubah fitur lain.

## Sumber file
Folder Drive "Mode theme 9":
https://drive.google.com/drive/folders/1C0Ua87bQ6CpihulJHj-aqhP4Zr6sek4Q

- `Theme-v2-cardsheet-fix-semua-gambar.html`: tampilan menu Mode Theme
- Folder `Part 1` (26 tema) dan `Part 2` (15 tema). Setiap tema punya file HTML sendiri.

Jika ada file yang tidak bisa dibuka, **berhenti dan minta filenya**. Jangan membuat pengganti sendiri.

## 1. Menu Mode Theme
- Pakai `Theme-v2-cardsheet-fix-semua-gambar.html` sebagai menu. Pertahankan desain, gambar, dan animasinya.
- Sambungkan setiap card ke file HTML tema yang sesuai.
- Jika ada tema tanpa card, tambahkan card dengan gaya yang sama. Jika ada card tanpa file, laporkan.

## 2. Daftar tema (41)
**Part 1:** Acheron, Akademi, Aphrodite, Bikini, Cyber soldier, Hachisaku, Imperial Elegance, Kafka, Maid, Manajer, Medea, Naga, Natal, Nikah 1, Nikah 2, Normal, Nun, Penyihir, Polisi, Qipao, Raiden shogun, Ramielle, Sapi, Suster, Tomboy, Yukata.

**Part 2:** Arlechino, Black crimson elegance, Columbina, Crimson elegance, Fatal command, Gothic nun, Nocturnal obssesion, Office lady, Office temptations, Pure elegance, Seductive elegance, Shadow operative, Tactical officer, Tsaritsa, Winter queen.

## 3. Alur saat tema dipilih (wajib)
1. Pengguna mengetuk satu card tema.
2. Simpan pilihan secara sinkron (`SharedPreferences.commit()`) dan pastikan berhasil.
3. **Aplikasi menutup sendiri** (`finishAndRemoveTask()`), tanpa perlu menekan tombol apa pun.
4. Saat pengguna membuka aplikasi lagi, splash screen berjalan seperti biasa, lalu aplikasi tampil dengan **tema yang dipilih sudah diterapkan**.

- Terapkan HTML tema terpilih ke semua menu tanpa kecuali, sebelum halaman ditampilkan, agar tema lama tidak berkedip.
- Warna UI mengikuti tema dengan rasio 60-30-10.
- Card tema aktif diberi tanda.
- Jika file tema gagal dimuat, pakai `Normal` dan tampilkan pesan.

## 4. Hapus yang lama
- Cadangkan proyek, lalu hapus menu tema lama, tema lama, dan aset yang tidak dipakai.
- Jika tema tersimpan sudah tidak ada, pakai `Normal`.

## 5. Performa (wajib)
Total tema sekitar 1,6 GB (31-64 MB per file).

- Pisahkan media base64 di dalam HTML menjadi file aset biasa, tanpa menurunkan kualitas tanpa izin.
- Muat hanya satu tema aktif.
- Jangan memuat file tema penuh untuk pratinjau card.
- Jika APK terlalu besar, usulkan tema diunduh saat pertama dipilih (aplikasi menutup setelah unduhan selesai), dan minta persetujuan dulu.

## 6. Pengujian
Coba semua 41 tema di perangkat asli: pilih, pastikan aplikasi menutup, buka lagi, dan cek temanya sudah diterapkan di semua menu.

## Hasil
1. Kode yang diperbarui.
2. APK debug 4.2.7, atau langkah build.
3. Daftar file yang dihapus dan ditambah, serta hasil uji tiap tema.
