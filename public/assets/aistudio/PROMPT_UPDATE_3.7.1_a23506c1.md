# Prompt: update ke versi 3.7.1 — menu Security (scan error lengkap) + menu Statistik token (harian/mingguan/bulanan)

Salin semua teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya". Lampirkan `security.html` dan `statistik_token.html` (gambar sudah tertanam, tidak butuh internet). Folder `webp/` hanya aset terpisah (opsional).

---

Kamu mengerjakan apk Android "AI Saya" (9Router, folder Hermes di Termux, OpenCode Web). Tugas: (A) pasang dua halaman HTML baru **Security** dan **Statistik token**, (B) isi keduanya dengan data nyata lewat jembatan JavaScript, (C) naikkan versi ke **3.7.1**. Jangan mengubah desain kedua HTML, jangan menyentuh fitur lain, dan laporkan file yang diubah. Cari dulu stack proyek (Compose, XML/View, atau Flutter) dan ikuti pola layar yang sudah ada.

## A. Pasang halaman
1. Salin ke `app/src/main/assets/menu/security.html` dan `statistik_token.html`.
2. Setiap menu = layar berisi **satu WebView** yang memuat `file:///android_asset/menu/<nama>.html`. Pengaturan WebView sama seperti drawer (anti-zoom): `javaScriptEnabled`, `allowFileAccess`, `domStorageEnabled`, `setSupportZoom(false)`, `builtInZoomControls=false`, `useWideViewPort=true`, `loadWithOverviewMode=false`, `textZoom=100`, `setInitialScale(0)`, latar transparan, `LAYER_TYPE_HARDWARE`. Buat WebView sekali dan pakai ulang antar kunjungan bila memungkinkan.
3. HTML punya header sendiri (tombol hamburger + judul). Jika layar sudah punya app bar native, muat dengan `?embed=1` (header HTML disembunyikan). Dengan header HTML, tombol hamburger memanggil `Android.openDrawer()`.
4. Hubungkan navigation drawer: `security` membuka layar Security, `statistik` membuka layar Statistik token. Kartu statistik di Pengaturan juga menuju layar Statistik token. Nama menu persis: **Security** dan **Statistik token**.
5. Jembatan (`addJavascriptInterface(..., "Android")`), semua method dijalankan di main thread lewat `Handler(Looper.getMainLooper())`:
```kotlin
@JavascriptInterface fun openDrawer()                       // buka navigation drawer
@JavascriptInterface fun startScan()                        // tombol "Mulai pindai"/"Pindai ulang" ditekan
@JavascriptInterface fun scanDone(status: String)           // 'aman' | 'waspada' | 'bahaya' (opsional: simpan hasil terakhir)
@JavascriptInterface fun copyText(text: String)             // salin laporan ke clipboard
@JavascriptInterface fun requestStats(tab: String, offset: Int) // tab: harian|mingguan|bulanan; offset 0=sekarang, -1=sebelumnya
```
6. Kirim data ke HTML hanya lewat `webView.post { webView.evaluateJavascript(js, null) }`; bentuk string JSON memakai `org.json.JSONObject` (jangan merangkai manual). Jangan memanggil saat drawer sedang bergeser.
7. Saat berjalan di aplikasi, label "DATA CONTOH" otomatis hilang karena `Android.startScan`/`requestStats` ada. Di browser biasa halaman memakai data contoh.

## B1. Security: pemindai error aplikasi yang lengkap
Buat `SecurityScanner` (Kotlin, `Dispatchers.IO`, tiap pemeriksaan ber-timeout 8 detik, satu pemeriksaan gagal tidak boleh menghentikan yang lain; exception dicatat dan dilaporkan sebagai temuan). Saat `startScan()` dipanggil:
```js
Security.begin()                                       // reset UI, mulai animasi
Security.update('koneksi','run','Memeriksa: Koneksi 9Router…')
Security.setCheck('koneksi',{status:'aman',temuan:['9Router merespons dalam 182 ms'],saran:''})   // status: 'aman'|'waspada'|'bahaya'
Security.progress(0.375,'…')                           // 0..1
Security.finish()                                      // hitung ringkasan & tampilkan hasil
```
Urutan kunci (harus persis): `konfigurasi, koneksi, hermes, layanan, izin, kunci, integritas, log`. Isi `temuan` = kalimat pendek bahasa Indonesia yang menjelaskan hasil nyata; `saran` hanya bila status bukan aman. Panggil `Security.setLast("3 Des 2026, 17.23")` saat layar dibuka bila ada hasil sebelumnya yang tersimpan.

| Kunci | Yang diperiksa | Aman / Waspada / Bahaya |
|---|---|---|
| `konfigurasi` | URL 9Router valid (skema http/https, host, port), API key terisi, nama model terisi dan ada di daftar model 9Router bila tersedia | semua ok / model tidak ditemukan / URL atau API key kosong |
| `koneksi` | `GET <9router>/v1/models` (atau health) dengan API key; ukur latensi; TLS valid bila https; cek key diterima (bukan 401/403) | <1500 ms / 1500–5000 ms atau cleartext HTTP ke host non-lokal / gagal atau 401/403 |
| `hermes` | folder Hermes ada, bisa dibaca dan ditulis (tulis lalu hapus file uji), ruang kosong, ukuran log. Ingat batas Android: `/data/data/com.termux/...` umumnya tidak bisa dibaca aplikasi lain; gunakan Storage Access Framework/izin folder yang dipilih | ok dan ruang >500 MB / ruang <500 MB / tidak ada atau tidak bisa diakses |
| `layanan` | OpenCode Web & Termux: port (mis. 4096) terbuka? hanya di 127.0.0.1 atau 0.0.0.0? meminta kata sandi/token? proses hidup? | hidup + aman / hidup tapi mendengarkan semua alamat / bisa diakses tanpa kata sandi dari jaringan |
| `izin` | `PackageManager` izin yang diminta: bandingkan dengan daftar yang diperlukan (INTERNET, notifikasi, akses folder); tandai izin berbahaya yang tidak perlu (lokasi, kontak, SMS, `MANAGE_EXTERNAL_STORAGE`, `REQUEST_INSTALL_PACKAGES`) | hanya perlu / ada 1–2 berlebih / izin sangat sensitif tidak perlu |
| `kunci` | API key & rahasia disimpan di Android Keystore / `EncryptedSharedPreferences`? atau teks biasa di SharedPreferences/file/log? `allowBackup` aktif? `usesCleartextTraffic`? | terenkripsi / `allowBackup=true` atau cleartext aktif / kunci teks biasa atau tercetak di log |
| `integritas` | tanda tangan APK sesuai, `FLAG_DEBUGGABLE`, perangkat root (su, test-keys), emulator, WebView `setJavaScriptEnabled` + `addJavascriptInterface` hanya untuk halaman lokal, `allowUniversalAccessFromFileURLs=false`, versi library utama | semua ok / build debug atau library lama / tanda tangan tidak cocok, root, atau WebView memuat URL luar dengan jembatan |
| `log` | crash terakhir (uncaught exception handler menyimpan ke file), ANR (`ApplicationExitInfo` 24 jam), exception terbanyak dari log aplikasi (`logcat -d --pid` atau log internal) | tidak ada / ada exception berulang / ada crash atau ANR |

Aturan:
- Status keseluruhan = yang terburuk (bahaya > waspada > aman). HTML menghitungnya sendiri.
- Jangan pernah menampilkan API key/rahasia di `temuan` (samarkan: `sk-…abcd`).
- Pemindaian bersifat baca-saja; satu-satunya tulis ialah file uji kecil di folder Hermes yang langsung dihapus.
- Tambahkan penangkap crash global (`Thread.setDefaultUncaughtExceptionHandler`) yang menulis ringkasan ke file internal agar pemeriksaan `log` punya data.
- Bila pengguna keluar layar saat memindai, batalkan coroutine dan panggil `Security.reset()` saat layar dibuka lagi.
- Simpan hasil terakhir (waktu + status) di DataStore.

## B2. Statistik token: hitung pemakaian harian, mingguan, bulanan
1. **Pencatatan.** Buat tabel Room/SQLite `token_usage(id, ts_millis, model, prompt_tokens, completion_tokens, total_tokens, estimasi BOOLEAN)`. Catat satu baris di titik tunggal setelah tiap respons 9Router selesai (chat, persona, dll). Ambil dari `usage.prompt_tokens`, `usage.completion_tokens`, `usage.total_tokens`. Untuk streaming kirim `stream_options: {"include_usage": true}` agar dapat usage di chunk terakhir. Bila usage tidak ada: perkirakan `ceil(jumlah_karakter/4)` dan set `estimasi=true`. Jangan menghitung dua kali saat retry.
2. **Agregasi** (zona waktu perangkat, hari ganti pukul 00.00, minggu mulai **Senin**):
   - `harian` (offset 0 = hari ini, -1 = kemarin, …): array **24** angka, token per jam 00–23.
   - `mingguan`: array **7** angka (Senin–Minggu) untuk minggu ke-`offset`.
   - `bulanan`: array berpanjang **jumlah hari bulan itu** (28–31), token per tanggal.
3. **Kirim ke HTML** saat `requestStats(tab, offset)` dipanggil (di background, lalu `post`):
```js
Stats.setData('harian', 0, {
  values:[0,0,0, ... 24 angka],           // total_tokens per slot
  input: 45910, output: 25825,            // jumlah prompt_tokens dan completion_tokens periode itu
  prevTotal: 57800,                       // total periode sebelumnya (untuk ▲/▼ %), boleh 0
  models:[{name:'gpt-5.5',tokens:37302},{name:'claude-sonnet-5-5',tokens:23673}],
  estimasi:false                          // true bila ada baris estimasi
});
Stats.setLimit(100000);                   // limit token harian dari Pengaturan (0 = tanpa limit)
```
   Halaman menghitung total, rata-rata, tertinggi, persen limit, dan grafik sendiri. Kirim ulang `Stats.refresh()` setelah ada pemakaian baru bila layar sedang terbuka.
4. **Konsistensi:** bar "Sisa token" di drawer/Home/Pengaturan harus memakai total hari ini dari tabel yang sama dan `Drawer.setToken(used, limit)`.
5. Simpan data minimal 13 bulan; sediakan pembersihan di Pengaturan bila sudah ada tombolnya (jangan menambah UI baru).
6. Zona waktu/DST: hitung batas hari dengan `java.time.ZoneId.systemDefault()`, bukan menambah 86.400.000 ms.

## C. Naik ke versi 3.7.1
1. `app/build.gradle(.kts)`: `versionName = "3.7.1"`, `versionCode` = nilai sekarang +1, `buildTypes.debug { versionNameSuffix = "-debug" }` bila belum ada (hasil terbaca **3.7.1-debug**). Flutter: `version: 3.7.1+<build+1>`; Node/web: `"version": "3.7.1"`.
2. Ubah semua teks versi yang tampil di layar (mis. Pengaturan/log debug/tentang) agar mengambil dari `BuildConfig.VERSION_NAME`; cari teks lama dengan `grep -rn "2\.[0-9]" --include=*.kt --include=*.xml --include=*.dart`.
3. Tambahkan ke CHANGELOG/point.md: `3.7.1: menu Security (pindai error 8 kategori) dan Statistik token (harian/mingguan/bulanan)`.

## Uji
- [ ] Drawer → Security membuka halaman; "Mulai pindai" menjalankan 8 pemeriksaan berurutan dengan progres; hasil tampil, tiap item bisa dibuka; "Salin laporan" menyalin teks.
- [ ] Skenario uji: matikan 9Router → `koneksi` bahaya; kosongkan API key → `konfigurasi` bahaya; folder Hermes tidak ada → `hermes` bahaya; paksa exception → muncul di `log`.
- [ ] Kirim 3 chat → Statistik token: total hari ini bertambah sesuai usage 9Router; batang jam sekarang naik; tab Mingguan dan Bulanan menjumlahkan hari yang sama; panah ‹ › berpindah periode; "Tabel" menampilkan angka yang sama dengan grafik.
- [ ] Angka di Statistik = angka bar "Sisa token" di drawer/Home.
- [ ] Ganti tanggal perangkat ke lewat tengah malam: total harian kembali 0 dan hari kemarin terarsip.
- [ ] Tidak ada zoom, tidak ada patah-patah saat berpindah menu; latar tidak putih saat memuat.
- [ ] Versi tampil 3.7.1-debug; `./gradlew assembleDebug` sukses.
Laporkan: file yang diubah, bagian yang tidak bisa diperiksa di perangkat, dan temuan Security nyata pada build ini.
