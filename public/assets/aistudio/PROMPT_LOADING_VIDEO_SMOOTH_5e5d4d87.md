# Prompt: loading screen kosong/hitam sebelum video + semua animasi menu harus smooth

Salin teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya". Berdasarkan rekaman layar `1002822834.mp4` (13 detik, 1080x2400).

---

Perbaiki dua masalah di apk "AI Saya" (versi debug 2.9; cukup naikkan `versionCode` +1, nama versi tetap). Jangan mengubah desain/tata letak. Laporkan penyebab tiap masalah, file yang diubah, dan hasil ukur sebelum/sesudah.

## Temuan dari rekaman layar (waktu dari awal rekaman)
| Waktu | Yang terlihat | Masalah |
|---|---|---|
| 0,0–0,25 s | Launcher HP | normal |
| 0,27–1,5 s | Layar ungu gelap hampir kosong (hanya satu titik kecil) | **~1,2 detik kosong** sebelum UI loading muncul |
| 1,53–2,2 s | UI loading sudah tampil, tapi kotak video **hitam polos** | **~0,65 detik hitam**: video belum tampil |
| 2,2–4,0 s | Video mulai, tapi hanya ~14 pembaruan gambar/detik; ada diam ~0,9 detik sekitar detik 3,3 | **patah-patah / macet** saat awal |
| 4–10 s | Video + bar progres berjalan, ~40–50 pembaruan/detik | cukup lancar |

Target: dari ikon ditekan sampai video terlihat berjalan tidak ada layar kosong atau hitam sama sekali, dan tidak ada macet lebih dari satu frame (16 ms @60 Hz) selama animasi loading.

## Masalah 1: ada beberapa detik yang harusnya menampilkan video malah kosong/hitam
1. **Layar kosong 1,2 detik di awal (cold start).**
   - Buat tema aplikasi/`Theme.App.Starting` (SplashScreen API `androidx.core:core-splashscreen`) dengan `windowBackground` = warna latar loading (ungu gelap `#12060f`, sama persis dengan latar layar loading) dan ikon aplikasi. Windows awal harus langsung berwarna itu, bukan putih/hitam/transparan.
   - Pindahkan pekerjaan berat dari `Application.onCreate`/`Activity.onCreate` (inisialisasi 9Router, baca pengaturan, DB, WebView) ke coroutine di `Dispatchers.Default/IO`, setelah frame pertama tergambar. Tampilkan layar loading secepatnya (layout ringan, tanpa menunggu data). Gunakan `splashScreen.setKeepOnScreenCondition` hanya bila perlu dan singkat.
2. **Kotak video hitam sebelum video siap.**
   - Tampilkan **gambar poster** (frame pertama video, `loading_poster.webp`, ukuran sama dengan kotak video) di belakang pemutar sampai frame pertama video benar-benar dirender; baru sembunyikan poster. Media3: `PlayerView.setShutterBackgroundColor(Color.TRANSPARENT)`, `setKeepContentOnPlayerReset(true)`, dan dengarkan `Player.Listener.onRenderedFirstFrame` untuk menyembunyikan poster. `<video>` di WebView: pakai atribut `poster`, `preload="auto"`, `muted`, `playsinline`, `autoplay`, lalu sembunyikan poster pada event `playing`/`loadeddata`.
   - Siapkan pemutar lebih awal: buat `ExoPlayer`, `setMediaItem`, `prepare()` dan `playWhenReady = true` secepat mungkin (saat layar loading dibuat, bukan setelah selesai layout), dari file lokal di `assets/` atau `res/raw/`. Jangan men-stream dari jaringan.
   - Pakai `SurfaceView` tanpa `setZOrderOnTop` dan jangan dianimasikan skala/alpha; bila perlu animasi alpha pakai `TextureView`. Hindari menampilkan/menyembunyikan pemutar berulang (re-attach surface membuat kotak hitam).
   - Pastikan video di-encode H.264 baseline/main, ≤1080p, keyframe tiap ≤1 detik (`-g 30`), `-movflags +faststart`, supaya frame pertama cepat tersedia. Jika video lebih dari 8 MB, kecilkan bitrate (target 2–4 Mbps).
3. Bila video berakhir sebelum loading selesai: ulang (`repeatMode = REPEAT_MODE_ALL`) dan tahan frame terakhir, jangan kosong.

## Masalah 2: semua animasi menu harus smooth (60 fps, atau 90/120 Hz mengikuti layar)
Berlaku untuk: layar loading (bar progres, teks "9Router loading/terhubung"), perpindahan antar menu (Home, Chat, Persona, Statistik token, Security, Pengaturan), geser header/gambar di Home, hitung mundur, bar token, buka/tutup navigation drawer.
1. **Pindahkan kerja berat dari main thread:** I/O, JSON, hitung statistik, cek keamanan, panggilan jaringan 9Router, baca file Hermes, decode gambar. Gunakan coroutine/`Dispatchers.IO`. Tidak boleh ada kerja > 8 ms di main thread selama animasi.
2. **Macet ~0,9 detik di awal loading:** kemungkinan besar karena inisialisasi bersamaan (WebView drawer, pemeriksaan 9Router, memuat gambar besar). Urutkan: (a) tampilkan loading + video, (b) setelah `onRenderedFirstFrame` atau `Looper.myQueue().addIdleHandler { ... }` baru buat/pra-muat WebView drawer dan data lain. Jangan membuat WebView di saat video mulai.
3. **Animasi hanya pada properti murah:** `translationX/Y`, `alpha`, `scale` (Compose: `Modifier.graphicsLayer { }`; View: `ViewPropertyAnimator` dengan `withLayer()`). Jangan menganimasikan ukuran/padding/margin yang memicu layout ulang tiap frame. Jangan `blur`/`RenderEffect`/bayangan besar pada elemen yang bergerak.
4. **Transisi antar menu seragam:** fade + geser pendek, 220–280 ms, easing `FastOutSlowIn`/`cubic-bezier(.2,.8,.2,1)`; tidak ada animasi yang berbeda-beda durasinya. Aktifkan `reduce motion` sesuai pengaturan sistem.
5. **Bar progres/token:** `animateFloatAsState`/`ValueAnimator` dengan interpolator linear untuk bar loading; jangan memperbarui tiap milidetik lewat state yang merekomposisi seluruh layar. Hitung mundur: perbarui hanya teksnya (komposable/`TextView` kecil sendiri) sekali per detik, bukan seluruh kartu Home.
6. **Gambar:** decode sesuai ukuran tampilan (Coil/Glide dengan `size`), di background, simpan di cache; jangan men-decode gambar penuh 941x1672 di main thread. Pra-muat gambar header Home dan dua gambar geser sebelum layar Home tampil.
7. **Compose:** pakai `remember`/`derivedStateOf`, lambda stabil, kunci item yang benar, hindari rekomposisi layar penuh. **View:** hindari hierarki layout dalam, nested weights, overdraw (`Show GPU overdraw`).
8. **Navigation drawer (WebView):** ikuti `PROMPT_PERBAIKAN_DRAWER.md`: dibuat sekali, `LAYER_TYPE_HARDWARE`, tidak ada `evaluateJavascript` saat bergeser.

## Ukur dan laporkan
- Sebelum dan sesudah, ukur: `adb shell dumpsys gfxinfo <package> framestats` (atau "Profile GPU rendering"/Perfetto), cold start: `adb shell am start -W <package>/<activity>` (catat TotalTime/WaitTime). Laporkan persen "janky frames" untuk: loading, pindah menu, geser header Home, buka/tutup drawer. Target janky < 5% dan cold start sampai UI loading tampil < 400 ms.
- Rekam layar ulang pada skenario yang sama (buka dari launcher sampai Home) dan pastikan tidak ada layar kosong/hitam di antara.

## Uji penerimaan
- [ ] Dari ikon ditekan: langsung muncul latar ungu + loading, tidak ada layar kosong.
- [ ] Kotak video tidak pernah hitam; poster tampil lalu video menggantikan tanpa kedip.
- [ ] Video berjalan mulus sejak detik pertama, tidak ada macet > 1 frame.
- [ ] Semua perpindahan menu dan geser/animasi smooth di layar 60 Hz dan 90/120 Hz.
- [ ] Build debug sukses (`./gradlew assembleDebug`); `versionCode` +1.
