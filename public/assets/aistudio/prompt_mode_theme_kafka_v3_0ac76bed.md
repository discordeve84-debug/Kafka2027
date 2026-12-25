# Prompt: Menu Mode Theme Aplikasi Kafka (Part 1 dan Part 2)

Kamu adalah developer Android dan WebView. Ganti menu Mode Theme di aplikasi Kafka dengan versi baru. Jangan mengubah fitur lain.

## Sumber file
Folder Drive "Mode theme 9":
https://drive.google.com/drive/folders/1C0Ua87bQ6CpihulJHj-aqhP4Zr6sek4Q

- `Theme-v2-cardsheet-fix-semua-gambar.html`: tampilan menu Mode Theme
- `Part 1` (26 tema): https://drive.google.com/drive/folders/1iU0VoWOMMa-7rtllW2ygEaVMYBQedxwI
- `Part 2` (15 tema): https://drive.google.com/drive/folders/16lJWPROgkiLA6oNtOSDHnvCdfdLHqsPa

Setiap tema punya file HTML sendiri.

Jika ada file yang tidak bisa dibuka, **berhenti dan minta filenya**. Jangan membuat pengganti sendiri.

## 1. Menu Mode Theme
- Pakai `Theme-v2-cardsheet-fix-semua-gambar.html` sebagai menu. Pertahankan desain, gambar, dan animasinya.
- Sambungkan setiap card ke file HTML tema yang sesuai.
- Jika ada tema tanpa card, tambahkan card dengan gaya yang sama. Jika ada card tanpa file, laporkan.

## 2. Daftar tema (41)
**Part 1:** Acheron, Akademi, Aphrodite, Bikini, Cyber soldier, Hachisaku, Imperial Elegance, Kafka, Maid, Manajer, Medea, Naga, Natal, Nikah 1, Nikah 2, Normal, Nun, Penyihir, Polisi, Qipao, Raiden shogun, Ramielle, Sapi, Suster, Tomboy, Yukata.

**Part 2:** Arlechino, Black crimson elegance, Columbina, Crimson elegance, Fatal command, Gothic nun, Nocturnal obssesion, Office lady, Office temptations, Pure elegance, Seductive elegance, Shadow operative, Tactical officer, Tsaritsa, Winter queen.

## 3. Alur saat memilih tema (wajib)
1. Pengguna mengetuk card tema. Card hanya **ditandai terpilih**. Tema belum diterapkan dan aplikasi **tidak boleh menutup**.
2. Di **paling bawah menu Theme** ada tombol **"Pakai theme ini"** yang menempel tetap (sticky), tidak menutupi card terakhir. Tombol nonaktif jika belum ada tema lain yang dipilih.
3. Pengguna masih bisa berganti pilihan sebelum menekan tombol. Keluar dari menu tanpa menekan tombol berarti tema tidak berubah.
4. Setelah tombol ditekan, simpan pilihan secara sinkron (`SharedPreferences.commit()`), lalu **aplikasi menutup sendiri** (`finishAndRemoveTask()`).
5. Saat aplikasi dibuka lagi, splash screen berjalan, lalu tema yang dipilih **sudah diterapkan**.

Hapus semua kode yang menerapkan tema atau menutup aplikasi langsung saat card diketuk, termasuk yang ada di dalam JavaScript menu.

- Terapkan HTML tema terpilih ke semua menu tanpa kecuali, sebelum halaman ditampilkan, agar tema lama tidak berkedip.
- Warna UI mengikuti tema dengan rasio 60-30-10.
- Card tema aktif diberi tanda.
- Jika file tema gagal dimuat, pakai `Normal` dan tampilkan pesan.

## 4. Ganti seluruh HTML tema lama
- Cadangkan proyek terlebih dahulu.
- Hapus **semua** HTML tema lama di proyek, termasuk menu tema lama, beserta aset dan kode yang merujuk ke sana. Tidak boleh ada yang tersisa atau dipakai sebagai cadangan.
- Ganti seluruhnya dengan file dari Part 1 dan Part 2, meskipun ada nama file yang sama.
- File di Google Drive **jangan** diubah atau dihapus.
- Jika tema tersimpan sudah tidak ada, pakai `Normal` yang baru.

## 5. Performa (wajib)
Total tema sekitar 1,6 GB (31-64 MB per file).

- Pisahkan media base64 di dalam HTML menjadi file aset biasa, tanpa menurunkan kualitas tanpa izin.
- Muat hanya satu tema aktif.
- Jangan memuat file tema penuh untuk pratinjau card.
- Jika APK terlalu besar, usulkan tema diunduh saat pertama dipilih (aplikasi menutup setelah unduhan selesai), dan minta persetujuan dulu.

## 6. Pengujian
Coba semua 41 tema di perangkat asli: ketuk card (aplikasi tetap terbuka), tekan "Pakai theme ini", pastikan aplikasi menutup, buka lagi, dan cek temanya sudah diterapkan di semua menu.

## Hasil
1. Kode yang diperbarui.
2. APK debug 4.2.7, atau langkah build.
3. Daftar file yang dihapus dan ditambah, serta hasil uji tiap tema.
