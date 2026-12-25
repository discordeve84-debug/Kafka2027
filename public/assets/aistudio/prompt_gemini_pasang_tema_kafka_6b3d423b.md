# Prompt: Pasang Tema Kafka dari Gambar atau ZIP

Kamu adalah developer Android dan WebView. Buat aplikasi Kafka **memasang sendiri** gambar tema ke HTML, tanpa saya mengedit HTML secara manual.

## Sumber
https://drive.google.com/drive/folders/1PE8FFY4RPw44jQfGrJB7umtIUFXooKkw

- `Gambar/<nama tema>/`: gambar PNG per menu
- `Zip file gambar/<nama tema>.zip`: gambar tema dalam ZIP
- `Html kosong/<nama tema>.html`: template HTML
- Tema awal: Natal, Naga, Sapi, Yukata, Nikah 1

Kamu mungkin tidak bisa membuka link Drive. Jika begitu, **berhenti dan minta saya mengunggah file** (mulai dari `Natal.zip`). Jangan mengarang isi file.

## Aturan penting
- File HTML sekitar 40 MB. **Jangan membaca atau menulis ulang seluruh isinya** di chat.
- Tulis kode atau skrip yang memproses file tersebut.
- File di `Html kosong` mungkin masih berisi gambar base64 lama. Periksa dengan skrip, lalu ganti gambar lama itu.

## Langkah 1: kenali slot gambar
- Daftar isi ZIP dan cari semua tempat gambar di template, termasuk di dalam `iframe srcdoc`.
- Buat tabel pemetaan `nama file -> menu/slot`. Contoh nama file di tema Natal:
  - `Semua menu.png`
  - `Navigation drawer.png`
  - `Kartu disamping terakhir dibuka + horoskop 1.png` dan `2.png`
  - `Kartu diatas hitung mundur 1.png` dan `2.png`
- Tampilkan tabelnya dan **tunggu persetujuan saya** sebelum memasang.

## Langkah 2: pasang otomatis
- Buat `template.html` ringan yang memanggil gambar sebagai file, bukan base64.
- Aplikasi mengekstrak ZIP ke penyimpanan internal, lalu memasang gambar sesuai tabel pemetaan.
- Dukung dua sumber: file ZIP, atau gambar satuan yang dipilih pengguna.
- Tolak path ZIP yang keluar dari folder tujuan.
- Jika ada gambar yang kurang atau namanya salah, tampilkan daftarnya dan jangan menerapkan tema setengah jadi.

## Langkah 3: menu Theme
- Ketuk card hanya menandai pilihan.
- Tombol **"Pakai theme ini"** menempel di paling bawah.
- Setelah ditekan: pasang tema, simpan pilihan, lalu aplikasi menutup sendiri.
- Saat dibuka lagi, tema sudah diterapkan di semua menu.
- Baris tombol demo di bagian atas HTML tidak boleh tampil.

## Urutan kerja
Selesaikan dan uji **Natal** dulu. Setelah saya setujui, lanjutkan ke Naga, Sapi, Yukata, dan Nikah 1.

## Hasil
Kode lengkap, struktur folder, tabel pemetaan, dan cara mengujinya.
