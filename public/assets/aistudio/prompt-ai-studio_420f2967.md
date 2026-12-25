# Prompt: Aplikasi Android "AI Saya"

Buat aplikasi Android native dengan **Kotlin + Jetpack Compose (Material 3)** bernama **AI Saya**.
Semua teks antarmuka berbahasa Indonesia. Aplikasi ini terhubung ke server **9Router** yang
berjalan di HP yang sama (Termux). Jangan memakai Gemini SDK, Firebase, atau backend lain.

## Navigasi
Bottom navigation dengan 3 menu: **Home**, **Chat**, **Pengaturan**.

## Desain (tema gelap magenta)
| Token | Warna |
|---|---|
| Latar | #140E14 |
| Kartu | #241822 |
| Garis tepi | #43273A |
| Utama (tombol, bubble pengguna) | #D6246E |
| Aksen teks | #F48FC0 |
| Teks | #FFF1F7 |
| Teks redup | #B99AAB |
| Latar banner | #5A1238 |

- Layar acuan 360 x 800 dp, padding samping 20 dp, jarak antar kartu 12 dp.
- Radius: kartu 16 dp, banner 20 dp, tombol dan kolom input berbentuk pil.
- Judul layar 22 sp tebal, subjudul 13 sp redup, isi 13-15 sp.

## 1. Home
Home harus bersih: hanya model karakter dan tombol penting, tanpa kartu lain.
1. Header: "AI Saya" / "Asisten pribadi di HP Anda".
2. Pil status kecil: "9Router terhubung" / "Tidak terhubung" (cek GET {alamat}/models saat dibuka,
   ketuk untuk cek ulang; jika gagal tampilkan "Buka Termux, ketik ai, pilih 1 atau 2").
3. Model karakter: gambar terlampir **model_home.png** mengisi sisa ruang di tengah,
   skala Fit (utuh, tidak terpotong), latar gradasi dari #140E14 ke #5A1238, sudut 20 dp.
   Pakai file gambar itu apa adanya sebagai resource; jangan membuat atau mengubah gambarnya.
   Beri efek naik-turun halus. Sediakan opsi ganti gambar dari galeri.
4. Tombol **Mulai chat** (pindah ke Chat).
5. Tombol **Buka file Hermes** (daftar file; ketuk file untuk melampirkannya ke Chat).

## 2. Chat
- Header "Chat" dengan nama model aktif sebagai subjudul, serta tombol **Chat baru**.
- Bubble pengguna di kanan (warna utama), bubble AI di kiri (warna kartu).
- Teks bisa disalin. Tampilkan indikator saat menunggu jawaban dan tombol batal.
- Bawah: tombol **+ File** (menampilkan daftar file Folder Hermes, ada pencarian),
  kolom "Tulis pesan...", tombol **Kirim**. File terpilih tampil sebagai chip yang bisa dihapus.
- Jika pesan pengguna menyebut nama file yang ada di folder (misalnya "buka file laporan.txt"),
  lampirkan file itu otomatis dan tampilkan chip-nya sebelum dikirim.
- Riwayat chat disimpan lokal.

## 3. Pengaturan
- Alamat 9Router (default http://127.0.0.1:20128/v1)
- API key (input tersembunyi, simpan terenkripsi, JANGAN ditulis di dalam kode)
- Nama model (default gemini/gemini-4-hydrogen), plus tombol ambil daftar model dari GET /models
- Pilih / ganti Folder Hermes
- Tombol **Simpan & tes koneksi**
- Tombol **Dashboard 9Router** (WebView http://127.0.0.1:20128/dashboard)
- Tombol **OpenCode Web** (WebView http://127.0.0.1:4096)

## Akses Folder Hermes
- Gunakan Storage Access Framework (ACTION_OPEN_DOCUMENT_TREE). Pengguna memilih folder
  "Hermes" di penyimpanan internal. Simpan izin dengan takePersistableUriPermission.
- JANGAN meminta izin MANAGE_EXTERNAL_STORAGE.
- Hanya membaca file; tidak mengubah atau menghapus.
- Muat ulang daftar file setiap kali daftar dibuka.

## Cara mengirim file ke AI
- Teks (.txt .md .csv .json .xml .html .log .py .js .kt .java .sh): baca sebagai UTF-8,
  sisipkan ke pesan dengan penanda nama file. Batas 100.000 karakter; beri tahu jika dipotong.
- Gambar (.jpg .jpeg .png .webp): perkecil (sisi terpanjang 1600 px), kirim sebagai
  image_url berformat data URL base64.
- PDF: ubah maksimal 5 halaman pertama menjadi gambar dengan PdfRenderer, kirim seperti
  gambar; beri tahu jika halaman lain tidak ikut.
- Jenis lain (docx, xlsx, zip, dll.): tampilkan "Jenis file belum didukung".

## Koneksi API (format OpenAI)
- POST {alamat}/chat/completions
- Header: Authorization: Bearer {apiKey}, Content-Type: application/json
- Body: {"model": "...", "messages": [...], "stream": false}
- Jawaban ada di choices[0].message.content. Jika server tetap mengirim SSE (baris "data:"),
  gabungkan choices[0].delta.content.
- Timeout baca 180 detik. Tampilkan pesan error asli dari server.

## Wajib secara teknis
- Izin INTERNET.
- Network security config: izinkan cleartext HTTP hanya untuk 127.0.0.1 dan localhost.
- WebView: JavaScript dan DOM storage aktif, upload file (onShowFileChooser),
  dialog HTTP Basic Auth (onReceivedHttpAuthRequest), tombol back dan muat ulang.
- Tangani semua error tanpa crash.
