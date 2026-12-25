# Prompt 2.1 — Layar LOADING

Tempel isi file ini ke chat AI Studio Gemini (proyek "AI Saya", Kotlin + Jetpack Compose).
Sebelum kirim, unggah juga file zip aset: **Loading.zip** (di dalamnya ada `loading_baru_succubus.zip`, `loading_9router.mp4`, dan `demo_loading.html`).

---

## Tugas

Buat ulang layar **Loading** (layar saat 9Router dijalankan) sesuai desain baru, lalu naikkan versi aplikasi ke **2.1**.
Ubah hanya layar Loading dan versi. Jangan ubah layar lain. Aturan kapan Loading selesai dan pindah ke Home **tidak diubah**, pakai logika yang sudah ada.

## Versi

- `versionName = "2.1"`
- `versionCode` dinaikkan 1 angka dari yang sekarang

## Aset

1. Ekstrak `loading_baru_succubus.zip`. Isinya:
   - `video_loading.mp4` — video 16:9 (1920×1080), 10 detik, ada suara. **Ini yang dipakai.** Taruh di `res/raw/video_loading.mp4`.
   - `aset/bar_loading_bingkai.png` (1200×300) — bingkai bar (sayap, permata, ekor). Taruh di `res/drawable`.
   - `aset/bar_loading_isi_penuh.png` (1200×300) — isi bar yang penuh. Taruh di `res/drawable`.
   - `aset/bar_loading_0 / 28 / 60 / 100.png` — contoh bar di 0%, 28%, 60%, 100% (acuan saja, tidak dipakai di aplikasi).
   - `aset/*.svg` — versi SVG yang sama (tidak perlu).
   - `loading_9router_layar_penuh.mp4` — versi video layar penuh (tidak dipakai di desain ini).
2. `loading_9router.mp4` di luar zip sama dengan versi layar penuh. Tidak dipakai.
3. `demo_loading.html` adalah acuan ukuran, warna, dan perilaku. Buka dan baca kodenya. Jangan dimasukkan ke aplikasi.

## Urutan tampilan (di tengah layar, atas ke bawah, jarak 22dp)

Latar: gradasi radial dari tengah `#4a1440` → `#1b0916` → `#12060f`. Lebar konten maksimal 400dp, padding 18dp.

1. **Pil "9Router loading..."**
   - Garis 2dp `#2f8f6a`, sudut bulat penuh, teks 17sp `#e8fff4`, titik hijau `#3ddc97` bercahaya di kiri.
   - Titik di belakang kata berganti tiap 0,4 detik: `.` → `..` → `...` (tulisannya "9Router loading" + 1 sampai 3 titik).
   - **Pil ini hilang langsung saat bar mencapai 100%.** Pudar 0,6 detik lalu tidak terlihat (bukan hilang saat video berakhir, bukan menunggu apa pun).
2. **Kotak video 16:9**
   - Garis 3dp `#ff5cab`, sudut 22dp, cahaya pink, isi video memenuhi kotak (crop).
   - Video diputar otomatis dengan **suara menyala** (jangan di-mute), tanpa loop selama loading berjalan.
   - Kalau video dijeda (misal pengguna menekan kotak), tampilkan tombol putar bulat 64dp di tengah (latar gelap transparan, garis `#ff5cab`). Menekan kotak video bergantian memutar dan menjeda.
3. **Bar loading** (lebar penuh, rasio 4:1)
   - Susun bertumpuk: gambar `bar_loading_bingkai` di bawah, lalu `bar_loading_isi_penuh` di atasnya dipotong dari kiri sampai batas progres.
   - Isi terlihat dari x = 256 sampai x = 256 + 806 × progres (angka dalam skala gambar 1200×300).
   - Ujung potongan miring (garis dari atas-kanan ke bawah-kiri, selisih 22 satuan ke kiri-kanan dari batas), lalu gambar garis putih tipis di ujung itu (tebal 3, transparan 80%).
   - Di 0% isi tidak digambar. Di 100% isi penuh dan garis putih tidak ada.
4. **Teks persen** di bawah bar: "Memuat Kafka... 0%" sampai "Memuat Kafka... 100%" (17sp, warna `#e9c6da`). Angka bulat.
5. **Tombol "Putar ulang"** (garis 2dp `#6e2352`, sudut 24dp, teks `#ffd0e6`). Tersembunyi, muncul hanya setelah video selesai diputar. Menekan memutar video dari awal.

## Cara progres dihitung

Progres bar mengikuti **detik putar video**, bukan timer terpisah. Titik-titik tetap (detik → progres), di antaranya dihitung lurus (interpolasi linear):

| Detik | 0 | 0,6 | 2,2 | 3,6 | 5,2 | 6,6 | 7,6 | 8,2 |
|---|---|---|---|---|---|---|---|---|
| Progres | 0% | 10% | 34% | 52% | 70% | 86% | 97% | 100% |

- Setelah detik 8,2 progres tetap 100% sampai video selesai (video 10,1 detik).
- Perbarui bar tiap frame (pakai `LaunchedEffect` yang membaca `player.currentPosition` terus-menerus, jangan hanya tiap detik).
- Saat video selesai, paksa progres 100%.

## Selesai kalau

- Tampilan mirip desain di `demo_loading.html`
- Pil "9Router loading..." **hilang tepat saat tulisan menunjukkan 100%**
- Bar dan persen naik halus mengikuti video, suara video terdengar
- Setelah loading selesai, aplikasi pindah ke Home seperti sebelumnya
- Aplikasi ter-build tanpa error dengan versi 2.1

Setelah selesai, tolong tulis ringkasan perubahan dalam bahasa Indonesia sederhana.
