# Prompt AI Studio: versi 1.9 (perbaiki hitung mundur + izin lokasi)

Tempel seluruh isi di bawah garis ini ke AI Studio (chat baru, tanpa lampiran).

---

Kerjakan dua bagian di bawah ini. Tampilan dan fitur lain, termasuk koneksi 9Router/Termux, JANGAN diubah. Naikkan versionCode dan ubah versionName menjadi 1.9.

## Bagian A: perbaiki hitung mundur (kartu di layar Home)

### Masalah

Dari layar HP pada 1 Desember 2026 pukul 23:14:
- Kartu "Tahun baru" menampilkan tanggal **1 Desember 2027** dan **364 hari**. Seharusnya **1 Januari 2027** dan **30 hari**.
- Kartu "Ulang tahun" menampilkan **9 Juli 2027** (219 hari). Kalau pengguna belum pernah menyimpan tanggalnya sendiri, seharusnya tampil "Contoh: 14 Februari 2027" (74 hari).

Selisih hari dan jam sudah cocok dengan tanggal yang tampil, jadi yang salah adalah **tanggal yang tersimpan atau terbaca** (bulannya salah, kemungkinan karena bulan mulai dari 0 bercampur dengan bulan mulai dari 1).

### Aturan yang harus dipakai

1. Simpan tiap hitung mundur sebagai lima angka bulat terpisah: hari (1-31), bulan (**1-12**), jam (0-23), menit (0-59), dan nama. Jangan simpan sebagai milidetik atau objek `Calendar`.
2. Pakai `java.time` (`LocalDateTime`, `ZoneId.systemDefault()`). Jangan pakai `Calendar` atau `Date` lama, karena bulannya mulai dari 0 dan itu sumber salah bulan.
3. Mencari kejadian berikutnya:
   - `target = LocalDateTime.of(tahunIni, bulan, hari, jam, menit)`
   - Kalau `target` sudah lewat atau sama dengan sekarang, pakai tahun depan.
   - Untuk 29 Februari: kalau tahun itu bukan kabisat, pakai 28 Februari.
4. Sisa waktu: `Duration.between(sekarang, target)`. Hari = total detik / 86400, lalu sisa jam, menit, detik. Tampilkan `JJ : MM : DD` dua digit.
5. Teks tanggal: format "d MMMM yyyy" dengan `Locale("id", "ID")`, tahunnya tahun target. Awalan "Contoh: " hanya untuk kartu Ulang tahun yang belum pernah disimpan pengguna.
6. Nilai bawaan: Ulang tahun = 14 Februari 00.00 (belum disimpan, jadi pakai "Contoh: "), Tahun baru = 1 Januari 00.00.
7. Pemilih tanggal di bottom sheet: ubah hasilnya ke bulan 1-12 dengan benar, dan tampilkan nama bulan Bahasa Indonesia.
8. Segarkan tiap detik, dan berhenti saat aplikasi tidak tampil.
9. Data lama yang sudah tersimpan dengan bulan salah (misalnya Tahun baru = Desember) harus diperbaiki sekali saja: kembalikan Tahun baru ke bawaan 1 Januari. Jangan menghapus hitung mundur yang memang diisi pengguna dengan benar.

### Uji yang harus lolos

Tulis sebagai unit test, atau hitung manual lalu laporkan hasilnya di akhir jawaban. Anggap sekarang = 1 Desember 2026 pukul 23:14:36:
- Tahun baru bawaan: "1 Januari 2027", **30 hari**, `00 : 45 : 24`
- Ulang tahun bawaan: "Contoh: 14 Februari 2027", **74 hari**, `00 : 45 : 24`
- Anggap sekarang = 31 Desember 2026 pukul 23:59:59: Tahun baru = 0 hari, `00 : 00 : 01`
- Anggap sekarang = 1 Januari 2027 pukul 00:00:00: Tahun baru pindah ke 1 Januari 2028 (365 hari)

## Bagian B: hubungkan izin lokasi (pengguna memilih Perkiraan atau Akurat)

Tujuan: menghubungkan izin lokasi ke aplikasi dengan data sesedikit mungkin. Belum ada fitur lain yang memakai lokasi, jadi cukup izin, pengambilan lokasi, dan tampilan statusnya.

### Izin di manifest

Tambahkan `ACCESS_COARSE_LOCATION` dan `ACCESS_FINE_LOCATION`. JANGAN menambah `ACCESS_BACKGROUND_LOCATION` dan jangan membuat layanan latar belakang.

### Bagian "Lokasi" di layar Pengaturan

Pilihan satu dari tiga (radio), bawaan **Mati**, dengan penjelasan satu baris di bawah tiap pilihan:
- **Mati**: aplikasi tidak memakai lokasi dan tidak meminta izin.
- **Perkiraan**: sekitar kota. Lebih privat dan hemat baterai.
- **Akurat**: titik yang tepat (memakai GPS). Lebih boros baterai.

Di bawahnya tampil:
- teks status: "Belum diizinkan" / "Aktif" / "Diblokir, buka pengaturan HP"
- baris "Lokasi: <nama tempat>" (atau "belum diketahui")
- tombol "Cek lokasi" (aktif hanya kalau mode bukan Mati) untuk mengambil ulang lokasi
- satu kalimat privasi: "Lokasi hanya dipakai di HP ini dan tidak dikirim ke mana pun."

Simpan hanya pilihan modenya di penyimpanan pengaturan yang sudah dipakai aplikasi.

### Cara meminta izin

1. Izin diminta HANYA saat pengguna memilih Perkiraan atau Akurat, bukan saat aplikasi dibuka.
2. Sebelum dialog izin bawaan Android, tampilkan dialog penjelasan singkat dalam Bahasa Indonesia: "Lokasi hanya dipakai di HP ini untuk mengetahui posisimu. Tidak dikirim ke mana pun."
3. Perkiraan: minta `ACCESS_COARSE_LOCATION` saja. Akurat: minta `ACCESS_FINE_LOCATION` dan `ACCESS_COARSE_LOCATION` bersamaan. Pakai `rememberLauncherForActivityResult(RequestMultiplePermissions())`.
4. Kalau ditolak: pilihan kembali ke Mati dan tampil pesan singkat "Izin lokasi ditolak". Kalau ditolak permanen (sistem tidak menampilkan dialog lagi): tampilkan tombol "Buka pengaturan HP" (`ACTION_APPLICATION_DETAILS_SETTINGS`).
5. Kalau layanan lokasi di HP mati: tampil pesan "Nyalakan lokasi di HP".
6. Android 12 ke atas: pengguna bisa memberi hanya lokasi perkiraan walaupun memilih Akurat. Cek `checkSelfPermission` untuk `ACCESS_FINE_LOCATION`. Kalau hanya perkiraan yang diberi, tampilkan "Android hanya memberi lokasi perkiraan" dan perlakukan sebagai mode Perkiraan.
7. Kalau pengguna mencabut izin lewat pengaturan Android, saat layar Pengaturan dibuka lagi mode otomatis kembali ke Mati.
8. Aplikasi tidak boleh crash di semua kondisi di atas.

### Cara mengambil lokasi

- Pakai `LocationManager` bawaan Android (tanpa dependensi Google Play). Ambil lokasi **satu kali** saat mode dipilih, saat layar Pengaturan dibuka, dan saat tombol "Cek lokasi" ditekan. Tidak ada pelacakan terus-menerus.
- Perkiraan memakai penyedia jaringan (`NETWORK_PROVIDER`). Akurat memakai `GPS_PROVIDER`, dan kalau GPS tidak memberi hasil dalam waktu singkat, pakai jaringan sebagai cadangan. Pakai `getCurrentLocation` (API 30 ke atas) atau `requestSingleUpdate` untuk versi Android yang lebih lama.
- Batas waktu 15 detik. Kalau gagal, tampilkan "Lokasi tidak ditemukan, coba lagi di tempat terbuka".
- Nama tempat dari `Geocoder`, dijalankan di thread latar. Kalau gagal, tampilkan koordinat: dibulatkan 2 desimal untuk Perkiraan, 5 desimal untuk Akurat. Hasil boleh kosong.
- Buat satu kelas terpisah `LocationHelper` dengan fungsi `isGranted(mode)` dan `getLocationOnce()` (mengembalikan lintang, bujur, akurasi, mode, atau galat), supaya nanti mudah dipakai fitur lain. Jangan memakainya di tempat lain dulu.

### Privasi

Jangan menyimpan koordinat ke penyimpanan, jangan menulisnya ke log, dan jangan mengirimnya ke 9Router, model AI, pesan chat, atau server mana pun. Yang disimpan hanya pilihan mode. Nama tempat cukup di memori. Kalau menu Security menampilkan status izin, tambahkan baris "Lokasi: Mati / Perkiraan / Akurat".

### Uji (laporkan hasilnya di akhir jawaban)

- Pilih Perkiraan: dialog penjelasan lalu dialog izin muncul, izinkan, nama tempat tampil.
- Pilih Akurat: izin yang diminta mencakup lokasi tepat, nama tempat atau koordinat tampil.
- Tolak izin: pilihan kembali ke Mati, tidak crash.
- Matikan lokasi di HP lalu pilih mode: muncul pesan, tidak crash.
- Pilih Mati: tidak ada permintaan izin dan tombol "Cek lokasi" tidak aktif.

## Di akhir jawaban

Sebutkan file yang diubah, hasil uji hitung mundur dan uji lokasi, serta asumsi yang kamu ambil.
