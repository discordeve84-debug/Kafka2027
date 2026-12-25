# Prompt 2.1 — Layar PENGATURAN

Tempel isi file ini ke chat AI Studio Gemini (proyek "AI Saya", Kotlin + Jetpack Compose).
Sebelum kirim, unggah juga 2 file zip aset: **Pengaturan.zip** (di dalamnya ada `pengaturan_succubus.zip` dan `demo_pengaturan.html`) dan **Loading.zip** (bar limit token memakai gambar bar dari sana).

---

## Tugas

Ganti tampilan layar **Pengaturan** sesuai desain baru, lalu naikkan versi aplikasi ke **2.1**.
Ubah hanya layar Pengaturan dan versi. Jangan ubah layar lain.
Nilai yang sudah tersimpan pengguna (alamat 9Router, API key, nama model, folder Hermes, limit token, pilihan lokasi) **jangan ditimpa**. Angka di `demo_pengaturan.html` (contoh `kafka-assistant`, `api-key-contoh`) hanya contoh, jangan dijadikan nilai awal.

## Versi

- `versionName = "2.1"`
- `versionCode` dinaikkan 1 angka dari yang sekarang
- Tulisan **"Versi 2.1"** di paling bawah layar harus dibaca dari BuildConfig atau PackageInfo, jangan ditulis manual (di desain contoh masih tertulis 1.9, itu salah).

## Aset

1. Dari `pengaturan_succubus.zip`, salin ke `res/drawable`:
   - `latar_pengaturan_tanpa_gelap.png` (1080×2400) — gambar latar. **Ini yang dipakai.**
2. Dari `Loading.zip` → `loading_baru_succubus.zip` → `aset/`, salin ke `res/drawable`:
   - `bar_loading_bingkai.png` dan `bar_loading_isi_penuh.png` (1200×300, untuk bar limit token)
3. File lain di zip (`pengaturan_1/2/3.png`, `kartu_*.png`, `kolom_9router_hermes.png`, `tombol_*.png`, `latar_pengaturan.png`) hanya contoh tampilan, teksnya sudah menempel. **Jangan dipakai di aplikasi.** Buat semuanya dengan Compose.
4. `demo_pengaturan.html` adalah acuan ukuran, warna, dan perilaku. Baca kodenya. Jangan dimasukkan ke aplikasi.

## Latar dan header

- **Latar** (tetap di tempat, tidak ikut tergulir): `latar_pengaturan_tanpa_gelap.png` memenuhi layar (crop, posisi 58% dari kiri, rata atas), ditimpa lapisan gelap gradasi dari atas ke bawah: `#12060f` transparansi 64% → 84% (di 35% tinggi) → 92%.
- **Header** (tinggi 64dp, latar `#12060f`, garis bawah `#5a2d52`): ikon menu (buka navigation drawer) + tulisan "Pengaturan" (Crimson Text Bold 25sp, `#ff8cc6`).
- **Header ikut tergulir.** Ia bagian dari isi yang digulir, jadi menghilang ke atas saat layar digulir ke bawah. **Jangan dibuat menempel (fixed/sticky).**

## Isi, dari atas ke bawah

Lebar konten maksimal 400dp, padding kiri-kanan 18dp, jarak antar kartu 12dp. Kartu: latar `#1f0e1c` transparansi 82%, garis `#5a2d52`, sudut 20dp, padding 14dp.

1. **Kartu "Limit token hari ini"**
   - Judul (ikon bar + teks 14,5sp bold) dan di kanan lencana persen sisa (contoh "38%", latar `#5b1a45`).
   - **Bar limit** (lebar penuh, rasio 4:1): gambar `bar_loading_bingkai` di bawah, `bar_loading_isi_penuh` di atasnya dipotong dari kiri. Lebar isi terlihat = (250 + 820 × sisa) / 1200 dari lebar gambar, dengan sisa = (limit − terpakai) / limit, nilai 0 sampai 1. Kalau sisa hampir 0 (di bawah 0,4%), isi tidak digambar. Potongan lurus tegak sudah cukup.
   - Baris angka: sisa token besar (Crimson Text Bold 27sp, contoh "37.600") + "sisa dari 100.000 token" (12sp).
   - Kolom **"Limit token per hari"**: hanya angka, tampil dengan titik ribuan, maksimal 12 digit, satuan "token" di kanan. Bar dan persen langsung berubah saat angka diubah. Disimpan otomatis.
2. **Kartu "Statistik pemakaian"**
   - Judul (ikon batang + teks). **Jangan tampilkan lencana "data contoh"**, pakai data pemakaian token yang sebenarnya.
   - Tiga tombol pilihan: **Harian** | **Mingguan** | **Bulanan** (yang aktif gradasi `#f0519b` ke `#b8127a`).
   - Tiga angka: **Total**, **Rata-rata**, **Tertinggi**. Label rata-rata: "Rata-rata / 3 jam" untuk Harian, "Rata-rata / hari" untuk Mingguan dan Bulanan.
   - Grafik batang (tinggi 104dp): Harian 8 batang per 3 jam (label 00, 03, 06, 09, 12, 15, 18, 21), Mingguan 7 batang (Sen sampai Min), Bulanan 30 batang (label tiap 5 hari dan hari terakhir). Batang `#d6246f`, batang tertinggi `#ff8cc6`.
3. **Kolom 9Router dan Hermes** (tanpa kartu, label 13sp di atas tiap kolom; kolom tinggi 48dp, sudut 16dp, garis `#5a2d52`, garis jadi `#ff5cab` saat difokus)
   - **Alamat 9Router** (isi yang tersimpan, awal `http://127.0.0.1:20128`)
   - **API key 9Router** (disamarkan titik-titik, ikon mata di kanan untuk lihat atau sembunyikan)
   - **Nama model**
   - **Folder Hermes**: kotak menampilkan lokasi folder (kalau kosong "Belum dipilih") + tombol bulat "Pilih" (berubah jadi "Ganti" kalau sudah ada). Menekan membuka pemilih folder Android (Storage Access Framework).
4. **Kartu saklar "Matikan 9Router saat keluar"** (jarak atas 18dp)
   - Ikon power bulat 48dp, judul 15sp, keterangan 12,5sp: "Server tetap aktif di latar belakang dengan pembaruan status persisten di bar notifikasi."
   - Saklar di kanan (aktif: `#b8127a`, garis `#ff5cab`). Disimpan.
5. **Bagian "Lokasi"** (judul 15sp, lalu kartu)
   - Tiga pilihan radio (hanya satu aktif):
     - **Mati** — aplikasi tidak memakai lokasi dan tidak meminta izin.
     - **Perkiraan** — sekitar kota. Lebih privat dan hemat baterai. (izin `ACCESS_COARSE_LOCATION`)
     - **Akurat** — titik yang tepat (memakai GPS). Lebih boros baterai. (izin `ACCESS_FINE_LOCATION`)
   - Minta izin Android hanya saat pengguna memilih Perkiraan atau Akurat. Kalau izin ditolak, kembalikan ke Mati dan beri pesan singkat.
   - Di bawahnya: ikon pin + "Aktif" (hijau `#4ee6a8`) atau "Nonaktif" (abu `#a8869b`); teks "Lokasi: Kecamatan, Kota" (tampil hanya saat tidak Mati; pakai hasil lokasi sebenarnya).
   - Tombol bulat **"Cek lokasi"**: saat ditekan tulisan jadi "Lokasi: mencari…" dengan pemutar kecil, lalu tampilkan hasil. Redup dan tidak jalan kalau pilihan Mati.
   - Catatan kecil: "Lokasi hanya dipakai di HP ini dan tidak dikirim ke mana pun."
6. **4 tombol bulat** (tinggi 48dp, lebar penuh, jarak 10dp, jarak atas 18dp)
   - **Simpan & tes koneksi** — gradasi pink `#ff4fa8` ke `#c2185b`, teks putih bold, ikon centang. Menyimpan semua kolom dan menguji koneksi ke alamat 9Router, tampilkan hasilnya (berhasil atau gagal) lewat pesan singkat.
   - **Dashboard 9Router** — membuka dashboard 9Router (sama seperti menu yang sudah ada).
   - **OpenCode Web** — membuka OpenCode Web (sama seperti menu yang sudah ada).
   - **Log Debug Termux** — membuka log debug Termux (sama seperti yang sudah ada).
7. **"Versi 2.1"** di tengah paling bawah (12,5sp, warna `#b895aa`).

## Selesai kalau

- Tampilan mirip `pengaturan_1.png`, `pengaturan_2.png`, `pengaturan_3.png` (gambar contoh)
- Header ikut tergulir dan hilang saat digulir ke bawah
- Bar dan persen limit token berubah saat limit diubah; semua nilai tetap tersimpan setelah aplikasi ditutup
- Pilihan lokasi meminta izin yang benar dan "Cek lokasi" jalan
- "Versi 2.1" tampil di bawah, aplikasi ter-build tanpa error

Setelah selesai, tolong tulis ringkasan perubahan dalam bahasa Indonesia sederhana.
