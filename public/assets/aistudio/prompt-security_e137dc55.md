# Tambahkan menu Security (versi 1.3)

Tambahkan menu **Security** ke aplikasi ini. Tampilannya mengikuti 3 gambar mockup yang saya lampirkan: `security_siap.png`, `security_memindai.png`, `security_hasil.png`.

## Aturan penting
- Jangan ubah atau hapus fitur lain (Home, Chat, Pengaturan, statistik token, Termux otomatis, Debug).
- Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`.
- Mockup hanya contoh tampilan. **Semua hasil pindai harus dari pemeriksaan nyata.** Jangan pakai data contoh (misalnya "1 bahaya, 2 waspada"), jangan hasil acak, jangan jeda palsu yang lama, dan jangan mengklaim mendeteksi virus/malware.
- Jangan pernah menampilkan atau mencatat isi API key dan password, termasuk di laporan dan log.
- Pakai file PNG apa adanya (taruh di `res/drawable-nodpi`). Jika ada file yang tidak kamu terima, beri tahu saya, jangan buat gambar pengganti.

## Navigasi
- Navigasi bawah jadi: Home, Chat, **Security**, Pengaturan.
- Ikon tab: `nav_security_aktif.png` dan `nav_security_normal.png`.
- Header: tombol kembali, avatar Kafka yang sudah ada di aplikasi, judul "Security", tombol "Laporan".
- Warna: latar #140E14, kartu #241822, garis #43273A, utama #D6246E, aksen #F48FC0, teks #FFF1F7, teks redup #B99AAB. Aman = hijau, Waspada = kuning, Bahaya = merah.
- Layar harus bisa digulir supaya muat di HP kecil.

## Tiga keadaan layar
1. **Siap:** `loading_ring.png` diam dengan `loading_tengah.png` di tengah, teks "Siap memindai", 5 kartu, tombol "Mulai pindai" dan "Riwayat pindai".
2. **Memindai:** `loading_ring.png` berputar, `loading_tengah.png` tetap diam. Persen dihitung dari jumlah pemeriksaan yang selesai. Status tiap kartu: Menunggu / Memeriksa / Selesai. Tombol "Batalkan pindai" harus benar-benar membatalkan.
3. **Hasil:** tampilkan `status_aman.png`, `status_waspada.png`, atau `status_bahaya.png` sesuai hasil terburuk. Teks ringkasan dihitung dari hasil asli. Tombol "Lihat saran perbaikan" dan "Pindai ulang".

Jika ada item yang gagal diperiksa, tampilkan "Tidak bisa diperiksa" beserta alasannya. Jangan dianggap Aman, dan judul hasil tidak boleh "Aman" jika ada item seperti itu.

## 5 pemeriksaan
**1. Koneksi 9Router** (ikon `sec_jaringan.png`)
- Alamat server di Pengaturan: 127.0.0.1/localhost = Aman. HTTPS ke alamat lain = Waspada. HTTP ke alamat lain = Bahaya.
- Cari alamat IP jaringan lokal HP ini (NetworkInterface, bukan loopback), lalu coba sambungan TCP singkat (timeout 1 detik) ke port 20128 dan 4096 di alamat itu. Jika tersambung = Bahaya ("layanan bisa diakses dari jaringan"). Jika tidak ada jaringan lokal, tulis bahwa bagian ini tidak diperiksa. Hanya periksa HP sendiri, jangan memindai perangkat lain.
- Jika server lokal aktif, panggil GET `/models` TANPA header Authorization. Jika berhasil = Waspada ("aplikasi lain di HP ini bisa memakai 9Router tanpa API key"). Jika server mati = Tidak bisa diperiksa.

**2. API key** (ikon `sec_apikey.png`)
- Baca nilai mentah yang tersimpan di DataStore: diawali "v1:" (terenkripsi Android Keystore) = Aman. Tersimpan sebagai teks biasa = Bahaya. Belum diisi = Aman dengan keterangan "belum ada key".

**3. Izin aplikasi** (ikon `sec_izin.png`)
- Baca daftar izin lewat PackageManager. Izin yang diharapkan: INTERNET, com.termux.permission.RUN_COMMAND, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE, POST_NOTIFICATIONS. Abaikan izin internal berawalan nama paket aplikasi ini.
- Ada izin di luar daftar = Waspada, sebutkan namanya. Selain itu = Aman.
- Di detail, jelaskan bahwa RUN_COMMAND adalah izin kuat karena bisa menjalankan perintah di Termux.

**4. Folder Hermes** (ikon `sec_folder.png`)
- Periksa `contentResolver.persistedUriPermissions`. Hanya satu folder pilihan = Aman. Akses ke akar penyimpanan atau lebih dari satu folder = Waspada. Belum pilih folder = Aman dengan keterangan.
- Di detail, ingatkan bahwa file di penyimpanan bersama bisa dibaca aplikasi lain yang punya izin penyimpanan, jadi jangan simpan password di sana.

**5. Kode aplikasi** (ikon `sec_kode.png`, subjudul "Mode debug dan cadangan data")
- FLAG_DEBUGGABLE aktif = Waspada.
- FLAG_ALLOW_BACKUP aktif = Waspada.

## Perbaikan sekalian
- Di AndroidManifest set `android:allowBackup="false"`.
- Jangan ubah jenis build (tetap debug, karena workflow memakainya). Hasil "mode debug aktif" memang akan muncul, jangan disembunyikan.

## Saran, laporan, riwayat
- "Lihat saran perbaikan": untuk tiap temuan, jelaskan dalam bahasa Indonesia sederhana apa masalahnya dan cara memperbaikinya. Jangan memperbaiki otomatis.
- "Laporan": hasil pindai terakhir (tanggal, status, penjelasan), dengan tombol salin.
- "Riwayat pindai": simpan 20 pindaian terakhir di DataStore (jangan ubah database Room).
- Tulis di bagian bawah laporan: "Pemeriksaan ini hanya mencakup 5 hal di atas, bukan jaminan aplikasi bebas celah."

## Versi dan selesai
- versionCode 4, versionName "1.3".
- Pastikan `assembleDebug` berhasil.
- Setelah selesai, sebutkan file yang diubah dan hal yang tidak bisa kamu kerjakan.
