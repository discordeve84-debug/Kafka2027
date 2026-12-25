# Ganti nama menu jadi Persona, dan jangan sambung ulang saat memilih sifat

## 1. Ganti nama
Ganti semua teks yang terlihat pengguna "Personality" menjadi "Persona": menu navigasi, judul layar, tombol atau pintasan di layar lain, dan pesan notifikasi/snackbar (contoh: "Persona aktif: Tsundere • Robot"). Nama kelas, rute, dan kunci DataStore JANGAN diubah, supaya pilihan yang tersimpan tidak hilang.

## 2. Sambung ulang saat memilih sifat
Masalah: setelah memilih sifat di menu ini, aplikasi menghubungkan ulang ke 9Router dan lama.

Memilih sifat, mengganti gaya bicara, "Pakai sifat ini", dan "Kembali ke netral" hanya boleh menyimpan pilihan. Tindakan itu TIDAK boleh:
- mengirim perintah start/stop ke Termux,
- memulai ulang foreground service atau watchdog,
- mengubah status koneksi menjadi "Memeriksa" atau "Menyalakan",
- membuat Activity atau ViewModel dibuat ulang.

Telusuri alur sebenarnya (termasuk ON_START/ON_STOP di MainActivity, `navigateToTab`, dan `checkRouterStatus`) dan jelaskan penyebab yang kamu temukan. Kalau tidak menemukan penyebabnya, katakan terus terang, jangan menebak.

Selain itu: di `checkRouterStatus`, jika status sekarang sudah Terhubung, periksa diam-diam tanpa mengubah status ke "Memeriksa". Ubah status hanya jika pemeriksaan gagal.

Tambahkan satu baris di Log Debug setiap kali persona disimpan ("Persona disimpan: ...").

## Aturan
Jangan ubah fitur lain. Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`. Naikkan versionCode 1 angka dan pastikan `assembleDebug` berhasil. Sebutkan file yang diubah.
