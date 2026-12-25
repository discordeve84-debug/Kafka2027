# Prompt: jawaban chat biasa dan roleplay tanpa tanda `*` dan singkat

Kamu bekerja di proyek Android "AI Saya" (Kotlin, Compose). Ada dua tempat jawaban AI tampil: **Chat biasa** (lewat 9Router) dan **Roleplay** (`RoleplayScreen.kt`). Permintaan pengguna:

1. Jawaban di kedua menu **tidak boleh mengandung tanda `*`** (bintang).
2. Jawaban **intinya saja**: ringkas, tanpa basa-basi.

Perubahan ini hanya untuk teks jawaban. Jangan mengubah tampilan layar, warna, atau menu lain.

## Langkah 0: baca dulu
Baca kode yang ada sebelum mengubah: tempat system prompt dibuat untuk chat biasa dan roleplay, tempat permintaan ke model dikirim di tiap menu (`max_tokens`, `temperature`) dengan klien yang sudah dipakai menu itu, dan tempat teks jawaban ditampilkan (termasuk streaming kalau ada). Jangan menebak nama fungsi; kalau tidak ketemu, katakan apa yang tidak ketemu.

## Tugas

### A. Lewat system prompt (cara utama)
Tambahkan aturan berikut di **akhir** system prompt, tanpa menghapus isi yang sudah ada.

Chat biasa:
```
Aturan format jawaban:
- Jawab langsung ke intinya, singkat dan jelas. Tanpa pembukaan, basa-basi, atau pengulangan pertanyaan.
- Jangan pernah memakai tanda bintang (*) untuk alasan apa pun: tidak untuk tebal, miring, daftar, atau aksi.
- Untuk daftar pakai angka (1. 2. 3.) atau tanda hubung (-). Jangan memakai heading atau tabel kecuali diminta.
- Bahasa Indonesia, kecuali pengguna memakai bahasa lain.
```

Roleplay:
```
Aturan format balasan:
- Balas singkat: 2-4 kalimat, hanya inti adegan dan ucapan karakter. Tanpa narasi panjang dan tanpa pengulangan.
- Jangan pernah memakai tanda bintang (*). Aksi dan perasaan ditulis sebagai kalimat biasa atau dalam tanda kurung ( ), bukan dengan *aksi*.
- Tetap dalam karakter dan tetap di dalam aturan konten yang sudah ada di system prompt.
```

### B. Lewat kode (pengaman, karena model sering melanggar)
Buat satu fungsi murni, mis. `fun bersihkanBintang(teks: String): String`, lalu pakai di **semua** tempat jawaban ditampilkan dan disimpan di riwayat, untuk Chat biasa dan Roleplay.
- Hapus `*` dan `**` yang membungkus teks (`*aksi*` menjadi `aksi`, `**tebal**` menjadi `tebal`).
- Awal baris berformat `* item` diubah menjadi `- item`.
- Jangan ubah `*` di dalam blok kode (``` ... ``` dan `...`) karena bisa berarti perkalian atau pointer. Di luar kode, hapus semua `*` yang tersisa.
- **Streaming**: kalau jawaban datang bertahap, bintang bisa terbelah antar potongan. Bersihkan teks yang sudah terkumpul setiap kali ditampilkan (jangan tiap potongan sendiri), atau tahan satu karakter `*` di ujung sampai potongan berikutnya datang.
- Tulis uji unit: `*mengangguk*`, `**penting**`, `* butir`, `2 * 3` di luar kode, teks dalam blok kode, dan bintang yang terbelah antar potongan.

### C. Singkat dari sisi permintaan
- Turunkan `max_tokens` bawaan: chat biasa 400, roleplay 200 (kalau nilainya sudah lebih kecil, biarkan). Pastikan pengguna masih bisa mengubahnya jika sudah ada pengaturannya; jangan menambah layar pengaturan baru.
- Kalau jawaban terpotong karena `max_tokens`, potong di akhir kalimat terakhir yang utuh, jangan di tengah kata.

## Batasan
- Jangan menghapus atau melemahkan aturan konten yang sudah ada di system prompt roleplay (karakter dewasa, tanpa konten seksual eksplisit, tanpa ancaman nyata).
- Jangan mengubah isi yang sudah tersimpan di riwayat lama; pembersihan hanya berlaku saat menampilkan dan menyimpan jawaban baru.
- Jangan menambah atau mengganti klien API, server, atau endpoint; pakai yang sudah ada di tiap menu.
- Jangan menyentuh Home, Statistik, Security, Pengaturan, atau GitHub.
- Jangan mengirim ulang riwayat percakapan yang sudah dibersihkan ke model dengan cara yang mengubah konteksnya tanpa sengaja; kirim teks asli atau yang sudah dibersihkan, tapi pilih satu dan konsisten.

## Selesai bila
1. Jawaban baru di Chat biasa dan Roleplay tidak memuat `*` di luar blok kode, termasuk saat streaming.
2. Jawaban lebih ringkas dan langsung ke inti.
3. Uji unit untuk `bersihkanBintang` lulus dan build berhasil.
4. Statistik token tetap mencatat pemakaian seperti sebelumnya.

Di akhir, tulis ringkasan pendek: file yang diubah, apa yang belum bisa diuji, dan keputusan yang kamu ambil sendiri.
