# Prompt: Update aplikasi ke 3.8.2-debug

Perbarui aplikasi Android saya dari **3.8.1-debug** ke **3.8.2-debug**. Referensi tampilan dan perilaku: `pengaturan_v3.8.2.html`. HTML itu mockup, terapkan di kode asli aplikasi. Jangan ubah fitur atau tampilan lain.

## 1. Teks di halaman Pengaturan
| Lama | Baru |
|---|---|
| `Chat biasa (9Router)` | `9Router` |
| `Alamat 9Router` | `Endpoint` |

Nilai default Endpoint: `http://127.0.0.1:20128/v1`. Nilai yang sudah disimpan pengguna tetap dipakai (jangan ganti key penyimpanannya).

## 2. Dashboard mengikuti Endpoint
Buat **satu fungsi bersama** `openDashboard(endpoint)`, dipakai oleh:
- tombol **Dashboard 9Router** di Pengaturan
- menu **Dashboard 9Router** di Navigation drawer

Hapus semua URL dashboard yang ditulis langsung (hardcode). Drawer membaca Endpoint yang tersimpan.

Urutan kerja:
1. **Rapikan:** buang spasi, tambahkan `http://` bila tidak ada, ubah `localhost` menjadi `127.0.0.1`, buang `/` di akhir, pastikan berakhiran `/v1`.
2. **Validasi format:** hanya `http` atau `https`. Jika salah, tampilkan `Endpoint tidak valid. Contoh: http://127.0.0.1:20128/v1` dan berhenti.
3. **Cek server:** `GET {endpoint}/models` dengan header `Authorization: Bearer {API key}`, timeout 5 detik, di background thread.
   - `200`: buka dashboard.
   - `401` / `403`: buka dashboard, tampilkan `API key ditolak, periksa API key`.
   - Status lain: jangan buka, tampilkan `Endpoint salah (HTTP {kode})`.
   - Gagal koneksi atau timeout: jangan buka, tampilkan `9Router tidak merespons di {endpoint}`.
4. **URL dashboard:** Endpoint tanpa `/v1`, ditambah `/dashboard`. Contoh: `http://127.0.0.1:20128/v1` menjadi `http://127.0.0.1:20128/dashboard`.

Selama pengecekan, tampilkan indikator `Memeriksa endpoint` dan abaikan ketukan ganda.

Aturan `localhost` ke `127.0.0.1` juga berlaku untuk **Simpan & tes koneksi** dan chat, karena aplikasi saat ini menolak `localhost` (`CLEARTEXT communication to localhost not permitted`).

Jika Pengaturan memakai WebView, sediakan bridge `Android.openDashboard(endpoint)`.

## 3. Versi
- `versionName` menjadi `3.8.2` (tampil `Versi 3.8.2-debug`)
- Naikkan `versionCode` sebanyak 1

## Uji sebelum selesai
- [ ] Endpoint benar: dashboard terbuka dari Pengaturan dan dari drawer
- [ ] Ganti port ke yang salah: dashboard tidak terbuka, muncul pesan
- [ ] Isi `localhost:20128`: otomatis menjadi `http://127.0.0.1:20128/v1`
- [ ] Server dimatikan: muncul pesan tidak merespons
- [ ] Versi tampil `3.8.2-debug`
