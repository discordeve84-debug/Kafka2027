# Perbaiki jarak antara kolom chat dan keyboard

Masalah: di layar Chat, saat keyboard muncul, ada ruang kosong antara kolom "Tulis pesan" dan keyboard.

Kemungkinan penyebab: di `MainActivity.kt`, konten Scaffold sudah diberi `.padding(innerPadding)` (termasuk tinggi navigasi bawah), lalu `ChatScreen.kt` menambah `.imePadding()` lagi, sehingga tinggi navigasi bawah terhitung dua kali.

Perbaikan:
- Di `MainActivity.kt`, pada `Row` isi Scaffold, tambahkan `.consumeWindowInsets(innerPadding)` tepat setelah `.padding(innerPadding)` (import `androidx.compose.foundation.layout.consumeWindowInsets`).
- Pertahankan `.imePadding()` di ChatScreen.

Hasil yang diharapkan: saat keyboard terbuka, kolom chat menempel tepat di atas keyboard (hanya jarak kecil bawaan desain). Saat keyboard tertutup, tampilan sama seperti sekarang.

Jangan ubah fitur lain. Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`. Naikkan versionCode 1 angka dan pastikan `assembleDebug` berhasil.
