# Prompt: video loading harus 10 detik penuh, ada suara, mulus, tanpa kedip hitam (versi debug 3.1)

Salin teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya".

---

Perbaiki layar loading video di apk "AI Saya". Hasil versi 3.0 di preview AI Studio masih salah. Jangan mengubah desain/tata letak menu. Laporkan penyebab, file yang diubah, dan hasil cek tiap poin.

## Gejala dari pengguna (setelah versi 3.0)
1. Video **patah-patah** di preview AI Studio.
2. Video **dipotong**, padahal aslinya **10 detik**.
3. Video **tidak ada suaranya**.
4. Layar **kedip hitam** (muncul hitam sebentar-sebentar).

## Fakta video asli (sudah diperiksa)
- File asli: `1002811505.mp4`
- Durasi **10,144 detik**, 304 frame, 30 fps
- Ukuran 1920x1080 (landscape), H.264 High, B-frame 2, keyframe tiap 2 detik
- **Ada audio**: AAC stereo 32 kHz, suaranya terdengar (volume rata-rata sekitar -28 dB, puncak -4,5 dB)

Versi 3.0 mengganti `video_loading.mp4` dengan hasil encode ulang. Periksa apakah encode itu membuang audio (`-an`), memotong durasi (`-t`/`-to`/`-ss`), atau player-nya dibisukan (`volume = 0f`, `isMuted`, atribut `muted`). Perbaiki sesuai temuan.

## Target hasil
- Video diputar **penuh 10,144 detik** dari frame pertama sampai frame terakhir. Tidak boleh dipotong, dipercepat, atau dilewati.
- **Suara terdengar** (volume player 1.0).
- **Tidak ada layar hitam/kedip** dari awal sampai akhir.
- Gerakan video **mulus** (tidak patah-patah).
- Versi debug jadi **3.1**.

## Langkah 1: ganti file video (WAJIB)
Pakai file `video_loading.mp4` yang sudah disiapkan pengguna (sudah ada audio, durasi 10,144 detik). Timpa:
- `app/src/main/res/raw/video_loading.mp4`
- `app/src/main/res/drawable-nodpi/loading_poster.webp` (frame pertama video itu)

Jangan encode ulang lagi. Kalau terpaksa encode ulang, pakai perintah ini persis (audio tetap ada, durasi tidak dipotong):

```
ffmpeg -i 1002811505.mp4 \
  -c:v libx264 -profile:v main -level 4.0 -preset slow -crf 22 \
  -maxrate 3500k -bufsize 7000k -bf 0 -g 30 -keyint_min 30 -sc_threshold 0 \
  -r 30 -vf "scale=1280:720" -pix_fmt yuv420p \
  -c:a aac -b:a 128k -ar 48000 -ac 2 \
  -movflags +faststart video_loading.mp4
```

Setelah itu cek dengan `ffprobe`. Harus: durasi 10,14 detik, ada stream video **dan** stream audio, `has_b_frames=0`, ukuran sekitar 3 MB.

Pastikan hanya ada **satu** file `video_loading.*` di `res/raw/` dan tidak ada salinan lama di `assets/` atau folder lain yang masih dipakai.

## Langkah 2: video harus diputar penuh 10 detik
- Layar loading **tidak boleh selesai/pindah** sebelum video selesai: tunggu `Player.STATE_ENDED` (`Player.Listener.onPlaybackStateChanged`).
- Hapus semua timer/`delay`/`withTimeout` yang memotong loading lebih cepat dari durasi video. Kalau aplikasi sudah siap sebelum video selesai, **tetap tunggu video selesai**.
- Pengaman: kalau video gagal diputar atau macet, baru lanjut setelah maksimal 12 detik supaya aplikasi tidak terkunci.
- Kalau aplikasi belum siap saat video selesai, tahan frame terakhir (jangan hitam, jangan mengulang dari awal).
- Bar progres loading ikut posisi video: progres = `player.currentPosition / player.duration`. Jangan pakai timer terpisah yang bisa selesai lebih dulu.
- Jangan ada `seekTo()`, `ClippingConfiguration`, `setClipEndPositionMs`, atau kecepatan putar selain 1.0.

## Langkah 3: suara
- Jangan ada `volume = 0f`, `player.isMuted`, `setVolume(0f)`, atau atribut `muted`. Set `player.volume = 1f`.
- Pasang `AudioAttributes` (`USAGE_MEDIA`, `AUDIO_CONTENT_TYPE_MOVIE`) dengan `setAudioAttributes(attrs, true)` supaya fokus audio benar.
- Jangan nonaktifkan track audio (`TRACK_TYPE_AUDIO` di `trackSelectionParameters`).
- Kalau video diputar lewat `<video>` di WebView: hapus atribut `muted`, dan `settings.mediaPlaybackRequiresUserGesture = false`.
- Kalau preview AI Studio berjalan di browser dan memblokir suara otomatis (aturan autoplay browser): mulai putar tanpa suara, lalu **nyalakan suara pada sentuhan/ketukan pertama** pengguna di layar. Jangan menambah tombol atau mengubah desain; cukup aktifkan suara saat ada sentuhan pertama. Di HP asli, suara harus langsung bunyi tanpa sentuhan.
- Laporkan apakah perangkat/preview menghasilkan suara. Kalau tidak bisa diuji di sini, tulis jelas "suara belum bisa diuji" dan cara mengujinya.

## Langkah 4: hilangkan kedip hitam
Penyebab yang paling mungkin, cek satu per satu:
1. **Player dibuat ulang** saat rekomposisi (ExoPlayer dibuat di dalam composable tanpa `remember`, atau `key` berubah). Buat **satu** `ExoPlayer` saja, simpan dengan `remember` + `DisposableEffect` (release hanya saat layar loading benar-benar hilang), atau simpan di ViewModel.
2. **`PlayerView` dibuat ulang** (`AndroidView` dengan `update` yang membuat view baru, atau tampil/sembunyi berulang). Buat `PlayerView` di `factory` sekali saja. Jangan toggle `visibility`/`if (...)` pada pemutar.
3. **`SurfaceView` bermasalah dengan animasi.** Kalau container pemutar kena `AnimatedVisibility`, `Crossfade`, `alpha`, `scale`, `clip`, atau transisi NavHost, `SurfaceView` bisa berkedip hitam. Ganti ke **`TextureView`** (`app:surface_type="texture_view"` atau `PlayerView` dengan `TextureView`) dan matikan animasi alpha/scale pada container itu.
4. **Poster dan video bertukar kasar.** Poster `loading_poster.webp` harus tepat di bawah pemutar dengan ukuran/`ContentScale` yang sama. Sembunyikan poster **tanpa animasi** hanya setelah `onRenderedFirstFrame`. Atur `setShutterBackgroundColor(Color.TRANSPARENT)` dan `setKeepContentOnPlayerReset(true)`.
5. **Latar di belakang pemutar** harus ungu gelap `#12060F` (sama dengan splash), bukan hitam/transparan ke hitam. Cek `windowBackground` di `Theme.App.Starting` dan tema utama.
6. **Pindah dari splash ke layar loading** tidak boleh ada frame kosong. `installSplashScreen()` tetap dipakai; jangan ada `setKeepOnScreenCondition` yang lama.
7. **Pindah dari loading ke Home** setelah video selesai: tahan frame terakhir, lalu pindah dengan transisi 250 ms yang sama seperti menu lain. Jangan melepas pemutar sebelum transisi selesai.

## Langkah 5: mulus (tidak patah-patah)
- Mulai `prepare()` + `playWhenReady = true` secepat mungkin, dari file lokal `res/raw/`.
- Jangan ada kerja berat di main thread selama video berjalan. Tetap tunda pekerjaan berat (WebView drawer, 9Router/Termux, Room/DataStore, pra-decode gambar) sampai **setelah `onRenderedFirstFrame`**. Kalau masih patah, tunda lagi sampai **video selesai**, karena loading memang menunggu 10 detik.
- Pakai `ExoPlayer.Builder` dengan decoder hardware (default). Jangan paksa decoder software.
- Bar progres dan titik berdenyut tetap lewat `graphicsLayer`/Canvas, tanpa rekomposisi tiap frame.
- Jangan ada `RenderEffect`, blur, atau bayangan besar di atas video.
- Kalau preview AI Studio memang lambat karena emulator tanpa GPU, jelaskan ini di laporan, dan pastikan video 720p (sudah disiapkan) supaya ringan.

## Langkah 6: versi 3.1
- `app/build.gradle.kts`: `versionCode = 22`, `versionName = "3.1"` (build debug harus terbaca `3.1-debug`).
- Perbarui `app/src/test/java/com/example/ExampleRobolectricTest.kt` dan tes lain yang mengecek versi (`VERSION_CODE = 22`, `VERSION_NAME = "3.1-debug"`).
- Perbarui teks versi di aplikasi kalau ada (Pengaturan/Tentang) agar menampilkan 3.1.

## Uji penerimaan (centang semua sebelum lapor selesai)
- [ ] `ffprobe` video di `res/raw`: durasi 10,14 detik, ada audio AAC, ada video H.264 Main.
- [ ] Layar loading baru selesai **setelah** `STATE_ENDED` (sekitar 10 detik), bukan lebih cepat.
- [ ] Posisi terakhir pemutar saat selesai sekitar 10.144 ms (catat di log).
- [ ] Volume player 1.0, tidak ada kode yang membisukan.
- [ ] Tidak ada layar hitam: splash, poster, video, frame terakhir, lalu Home.
- [ ] Hanya satu `ExoPlayer` dan satu `PlayerView` yang dibuat selama loading (cek dengan log).
- [ ] Bar progres berjalan sinkron dengan video sampai 100% di akhir video.
- [ ] `./gradlew assembleDebug` sukses, `versionCode = 22`, `versionName = "3.1-debug"`.
- [ ] Desain dan tata letak semua menu tidak berubah.

## Laporan akhir
Tulis ringkas: (1) penyebab tiap gejala (patah, terpotong, bisu, kedip), (2) file yang diubah, (3) hasil tiap centang di atas, (4) hal yang belum bisa diuji di environment ini (misalnya suara di perangkat asli, atau `adb`) beserta cara pengguna mengujinya.
