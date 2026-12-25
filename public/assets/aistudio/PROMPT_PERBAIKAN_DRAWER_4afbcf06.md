# Prompt perbaikan: drawer muncul sendiri di Home + animasinya patah-patah

Salin semua teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya". Ganti dulu file `navigation_drawer_app.html` di `assets/drawer/` dengan versi terbaru yang dilampirkan (lebih ringan, 192 KB dari 309 KB).

---

Ada dua bug pada navigation drawer baru (WebView dengan `navigation_drawer_app.html`). Perbaiki keduanya tanpa mengubah desain atau menu lain, lalu laporkan penyebabnya dan file yang diubah. Versi tetap 2.9: cukup naikkan `versionCode` +1 (nama versi tetap "2.9-debug").

## Bug 1: drawer muncul sendiri di Home setelah loading selesai, padahal hamburger belum ditekan
Drawer hanya boleh terbuka karena (a) hamburger ditekan, (b) geser dari tepi kiri, atau (c) pengguna memintanya. Cari semua yang bisa membukanya sendiri, dan hapus atau beri syarat:
1. Panggilan `openDrawer(...)`, `drawerState.open()`, `drawerState.snapTo(Open)`, `Scaffold` + `DrawerValue.Open`, `isDrawerOpen = true` di `onCreate`, `onResume`, `onPageFinished`, `LaunchedEffect(Unit)`, `LaunchedEffect(token/status)`, `observe`/`collect`, atau callback selesai-loading apa pun. Jangan ada yang membuka drawer di sana.
2. Status awal drawer harus tertutup: `rememberDrawerState(DrawerValue.Closed)` (Compose) / `closeDrawer(GravityCompat.START, false)` setelah layout (View). Jika status drawer disimpan (`rememberSaveable`, `savedInstanceState`, DataStore), jangan memulihkan status "terbuka" saat aplikasi dibuka ulang.
3. Fitur "Terakhir dibuka" (menu yang dipakai sebelum aplikasi dimatikan): pastikan drawer tidak ikut disimpan atau dipulihkan sebagai "menu terakhir". Yang dipulihkan hanya layar tujuan (Home/Chat/Persona/dst).
4. WebView drawer tidak boleh ditempatkan di atas konten Home sebagai tampilan biasa/overlay. Ia harus **di dalam wadah drawer native** (lebar 278dp, di sisi kiri) sehingga tersembunyi selama drawer tertutup. Jika sekarang WebView-nya langsung ada di layout Home (FrameLayout/Box di atas Home), pindahkan ke dalam drawer. Jika terpaksa memakai overlay, set `visibility = GONE` sampai hamburger ditekan.
5. Pastikan callback dari HTML `Android.navigate(key)` hanya menavigasi dan menutup drawer. `Android.closeDrawer()` hanya menutup. Tidak ada callback yang membuka.
6. Panggilan `Drawer.setToken(...)`, `Drawer.setStatus(...)`, `Drawer.setActive(...)` hanya memperbarui isi, bukan membuka drawer (fungsi `Drawer.open()` di HTML memang tidak melakukan apa-apa).
7. Tambahkan log sementara tiap kali drawer berubah status (`Log.d("Drawer","open dari: "+Throwable().stackTrace[1])`), jalankan aplikasi, dan laporkan siapa pembuka drawer tersebut.

## Bug 2: animasi drawer patah-patah
Penyebab umum WebView di dalam drawer. Terapkan semuanya:
1. Buat WebView **sekali saja** dan pakai ulang (jangan dibuat ulang tiap drawer dibuka, jangan di dalam `AndroidView(factory=...)` yang ikut recomposition). Muat HTML saat aplikasi mulai (pra-muat) supaya sudah siap sebelum drawer pertama kali dibuka. Di Compose simpan di `remember` pada level Activity/ViewModel.
2. Aktifkan akselerasi hardware: `android:hardwareAccelerated="true"` di `<application>`/`<activity>`, dan `webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)`. Jangan `LAYER_TYPE_SOFTWARE`.
3. Jangan memanggil `evaluateJavascript` (setToken/setStatus) saat drawer sedang bergeser. Panggil sebelum drawer dibuka atau saat statusnya sudah menetap (`onDrawerOpened`/`DrawerValue.Open` tercapai); gunakan `snapshotFlow` / `DrawerListener.onDrawerStateChanged(STATE_IDLE)`.
4. Jangan menjalankan animasi lain bersamaan dengan geser drawer (animasi di Home, countdown yang update tiap detik di komposisi yang sama, rekomposisi besar). Hentikan pembaruan UI berat di Home saat drawer bergeser.
5. Wadah drawer tidak boleh memakai `elevation` besar, `shadow`, `blur`, `RenderEffect`, atau `graphicsLayer` pada konten di belakangnya. Scrim cukup warna polos.
6. Jangan menaruh WebView di dalam `ScrollView`/`LazyColumn`/`verticalScroll`. Biarkan WebView mengisi drawer langsung (HTML sudah tidak butuh scroll).
7. Periksa dengan "Profile GPU rendering"/Perfetto bila masih patah; laporkan hasilnya (frame yang melewati 16 ms).

HTML terbaru sudah meringankan dirinya: efek blur/mask/drop-shadow yang berat sudah dimasukkan ke dalam gambar, ukuran file turun sekitar 40%.

## Uji
- [ ] Buka aplikasi sampai Home selesai loading: drawer **tidak** muncul sendiri. Ulangi 5 kali, juga setelah aplikasi dimatikan dari recent apps lalu dibuka lagi.
- [ ] Putar layar/ganti tema, drawer tetap tertutup.
- [ ] Tekan hamburger: drawer bergeser mulus (tanpa patah) pada pembukaan pertama dan kedua.
- [ ] Menu, tombol X, geser tutup, dan bar Sisa token masih berfungsi.
- [ ] `./gradlew assembleDebug` sukses.
