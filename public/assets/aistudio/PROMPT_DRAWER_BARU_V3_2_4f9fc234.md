# Prompt: navigation drawer baru edge-to-edge, dibuka lewat tombol love (versi debug 3.2, revisi: gambar tidak lonjong)

Salin teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya".

---

Ubah navigation drawer di apk "AI Saya" sesuai gambar baru. Naikkan versi debug ke **3.2**. Jangan mengubah desain menu lain. Laporkan penyebab, file yang diubah, dan hasil tiap poin.

## File yang dilampirkan
- `drawer_baru.webp` (784x1672): gambar drawer baru. **Jangan diedit, jangan diberi overlay gelap/gradasi, jangan diganti latarnya.**
- `drawer_isi_bawah.webp` (784x8): strip warna tepi bawah gambar, hanya untuk mengisi sisa ruang di bawah gambar pada layar yang lebih tinggi dari 9:16 (lihat bagian 2).
- `drawer_asli_penuh.webp` (941x1672): gambar asli utuh (cadangan, hanya untuk acuan).
- `navigation_drawer_v3_2.html`: contoh yang sudah jadi (pratinjau, sudah diperbaiki tidak lonjong; ada tombol rasio layar dan "Tampilkan area sentuh"). Tiru posisi dan perilakunya.

Taruh `drawer_baru.webp` dan `drawer_isi_bawah.webp` di `app/src/main/res/drawable-nodpi/`. Hapus gambar latar drawer lama dari kode (jangan dipakai lagi).

## Masalah yang diperbaiki (dari rekaman layar dan pratinjau)
1. **Drawer tidak sampai ke atas.** Ada strip hitam di area status bar. Drawer harus dimulai dari tepi paling atas layar (y = 0) sampai tepi paling bawah (edge-to-edge).
2. **Drawer terbuka dengan geser dari tepi layar.** Harus dibuka **hanya lewat tombol di pojok kiri atas**.
3. **Ikon tombol itu masih tiga garis (hamburger).** Ganti jadi **ikon love (hati)**.
4. **Gambar drawer tampil lonjong** (ikon dan teks terlihat sempit dan memanjang ke atas). Penyebab: gambar diregangkan (`FillBounds`) ke sheet yang lebih sempit dari rasio aslinya. Gambar harus selalu ditampilkan dengan **rasio asli 784:1672**, tidak boleh diregangkan ke arah mana pun.

## 1. Edge-to-edge
- Di `MainActivity`: panggil `enableEdgeToEdge()` (atau `WindowCompat.setDecorFitsSystemWindows(window, false)`), status bar dan navigation bar transparan, ikon status bar terang.
- Di `ModalNavigationDrawer`, sheet drawer:
  - `ModalDrawerSheet(windowInsets = WindowInsets(0, 0, 0, 0), drawerShape = RectangleShape, drawerContainerColor = Color.Transparent, drawerTonalElevation = 0.dp)`
  - Tidak ada `statusBarsPadding()`, `systemBarsPadding()`, atau `padding` dari `Scaffold` pada sheet itu.
  - Tinggi sheet `fillMaxHeight()` tanpa potongan di atas dan bawah.
- Lebar drawer = **83,3% lebar layar** (sama dengan gambar: 784 dari 941). Hitung dari `LocalConfiguration.current.screenWidthDp`, jangan angka dp tetap.
- Cek juga layar dengan poni/kamera lubang (display cutout): `layoutInDisplayCutoutMode = shortEdges`.
- Hapus semua latar hitam/`Box` pengisi di belakang status bar yang membuat strip hitam.

## 2. Gambar drawer apa adanya, rasio asli (tidak lonjong)
- **Jangan menampilkan gambar langsung di sheet yang ukurannya mengikuti layar** (`fillMaxSize()` + `FillBounds`, atau `background-size: 100% 100%` pada sheet). Itu yang membuat gambar lonjong, karena sheet berrasio lebih sempit dari gambar.
- Buat satu `Box` di dalam sheet: `Box(Modifier.fillMaxWidth().aspectRatio(784f / 1672f).align(Alignment.TopStart))`. Di dalamnya `Image(painterResource(R.drawable.drawer_baru), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)`. `FillBounds` aman di sini karena kotaknya sudah berrasio sama dengan gambar (tidak ada peregangan).
- Semua area sentuh (bagian 3) dan tombol X dipasang **di dalam Box gambar itu**, persennya dari Box gambar, bukan dari sheet.
- Layar acuan pengguna: rasio **9:16** (screenshot 941x1672). Di layar ini tinggi Box gambar = tinggi layar, pas, tanpa sisa.
- Layar **lebih tinggi** dari 9:16 (misalnya 9:19,5 atau 9:20): tinggi Box gambar lebih pendek dari sheet. Tempel Box gambar di atas, lalu isi sisa di bawahnya dengan `Image(R.drawable.drawer_isi_bawah, contentScale = FillBounds)` setinggi sisa itu, ditambah gradasi hitam dari 35% sampai 92% (lihat contoh HTML, kelas `.fill`). Jangan meregangkan gambar utama untuk menutup sisa itu. Sisa ini hanya ruang gelap, tidak ada menu di sana.
- Layar **lebih pendek** dari 9:16: bagian bawah gambar terpotong. Laporkan sebagai catatan, jangan diregangkan.
- Seluruh tampilan menu (judul MENU, ALAT, ikon, teks, tombol Home yang menyala, kotak "Sisa token", tombol Pengaturan, tombol X) **sudah ada di gambar**. Jangan gambar ulang menu dengan komponen lain di atasnya.
- Decode gambar sekali, di background (Coil `size` sesuai tampilan, `Dispatchers.IO`), supaya buka drawer tidak patah.

## 3. Area sentuh di atas gambar
Karena menu sudah ada di gambar, buat area sentuh transparan (`Box` + `clickable`, tanpa warna) tepat di atas tiap item. Ukuran dan posisi **dalam persen dari lebar/tinggi Box gambar** (bukan dp tetap):

| Item | Kiri | Atas | Lebar | Tinggi | Aksi |
|---|---|---|---|---|---|
| Home | 3,83% | 36,78% | 92,73% | 5,38% | buka Home |
| Chat | 3,83% | 42,46% | 92,73% | 5,20% | buka Chat |
| Persona | 3,83% | 47,85% | 92,73% | 5,08% | buka Persona |
| Statistik token | 3,83% | 53,11% | 92,73% | 5,02% | buka Statistik token |
| Security | 3,83% | 58,31% | 92,73% | 5,08% | buka Security |
| File Hermes | 3,83% | 66,39% | 92,73% | 5,08% | buka File Hermes |
| Dashboard 9Router | 3,83% | 71,47% | 92,73% | 4,67% | buka Dashboard 9Router |
| OpenCode Web | 3,83% | 76,26% | 92,73% | 4,49% | buka OpenCode Web |
| Pengaturan | 5,36% | 92,28% | 88,65% | 5,62% | buka Pengaturan |
| Tombol X | 87,12% | 4,78% | 11,48% | 5,38% | tutup drawer |

- Tiap area sentuh minimal 48 dp tingginya di layar asli (sudah terpenuhi dengan angka di atas).
- Beri efek tekan tipis (`indication` putih transparan 12%, bentuk kapsul). Jangan ubah warna lain.
- Setelah memilih menu, tutup drawer lalu pindah halaman (transisi 250 ms, sama seperti menu lain).
- Kotak "Sisa token" tidak bisa diklik. Di gambar, bar dan teks selalu 100%. Agar tetap menunjukkan token asli: tutup bagian bar yang kosong dari kanan dengan kotak berwarna sama dengan latar bar (ambil warna dari gambar), dan timpa teks persen dengan teks asli (font, ukuran, dan warna sama). Kalau sulit dibuat rapi, tetap tampilkan gambar apa adanya dan laporkan sebagai catatan.

## 4. Buka drawer hanya lewat tombol
- `ModalNavigationDrawer(gesturesEnabled = false, ...)`. Tidak boleh ada geser dari tepi kiri untuk membuka.
- Drawer dibuka hanya dengan menekan tombol love di pojok kiri atas (`drawerState.open()` di coroutine).
- Drawer ditutup lewat: tombol X, ketuk area gelap di luar drawer (scrim), atau tombol Kembali sistem (`BackHandler`). Geser untuk menutup tidak perlu.
- Pastikan geser dari tepi layar (gesture kembali sistem) tidak membuka drawer.
- Scrim: hitam 60%. Animasi buka/tutup 250 ms, `CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)`, lewat `graphicsLayer`/translasi saja.

## 5. Ikon love menggantikan tiga garis
- Ganti ikon `Icons.Default.Menu` (tiga garis) di **semua** top bar (Home, Chat, Persona, Statistik token, Security, Pengaturan, File Hermes, dan lainnya) dengan ikon hati outline.
- Pakai `Icons.Outlined.FavoriteBorder` atau vektor hati sendiri (stroke 2 dp, tanpa isi), warna pink `#FF3FB8`, dengan cahaya neon tipis (sama seperti ikon neon di drawer). Latar tombol bulat pink transparan 12%.
- Ukuran tombol dan posisi sama seperti tombol tiga garis sebelumnya (tidak menggeser judul "KAFKA" atau "Pengaturan").
- Cari dan hapus sisa ikon tiga garis di kode (`Icons.Default.Menu`, `Icons.Rounded.Menu`, vektor `ic_menu`, dan sejenisnya).
- `contentDescription` = "Buka menu".

## 6. Versi 3.2
- `app/build.gradle.kts`: `versionCode = 23`, `versionName = "3.2"` (build debug terbaca `3.2-debug`).
- Perbarui tes yang mengecek versi (`ExampleRobolectricTest.kt` dan lainnya): `VERSION_CODE = 23`, `VERSION_NAME = "3.2-debug"`.
- Perbarui teks versi di Pengaturan/Tentang jadi 3.2 (contoh: "Versi 3.2-debug").

## Hal yang tidak boleh berubah
- Gambar drawer (isi, warna, latar). Tidak ada overlay tambahan, tidak ada blur.
- Desain halaman lain, layar loading (versi 3.1), dan video loading.
- Perilaku buka halaman dari menu.

## Catatan tentang gambar
Gambar `drawer_baru.webp` adalah tangkapan layar, jadi di bagian paling atas gambar ada jam "18:54" dan ikon baterai/sinyal yang ikut tergambar. Pakai gambar apa adanya sesuai permintaan pengguna. Status bar asli HP akan tampil di posisi yang sama. Laporkan apakah jam di gambar dan jam asli terlihat bertumpuk. Jangan mengedit gambar sendiri; cukup laporkan, pengguna yang memutuskan.

## Uji penerimaan (centang semua sebelum lapor selesai)
- [ ] Drawer terbuka mulai dari tepi paling atas sampai paling bawah layar, tidak ada strip hitam di atas atau bawah.
- [ ] Lebar drawer 83,3% layar; sisa layar gelap (scrim) menampilkan halaman di belakangnya.
- [ ] Gambar tampil persis seperti `drawer_baru.webp`, **tidak lonjong** (lingkaran ikon tetap bulat, teks tidak sempit; bandingkan dengan pratinjau HTML), tanpa tambahan latar.
- [ ] Di layar lebih tinggi dari 9:16, sisa di bawah gambar gelap dan menyatu, menu tidak bergeser dan tidak diregangkan.
- [ ] Geser dari tepi kiri layar **tidak** membuka drawer.
- [ ] Tombol love di kiri atas membuka drawer; tombol X, scrim, dan tombol Kembali menutupnya.
- [ ] Semua 9 item menu membuka halaman yang benar; tombol X menutup.
- [ ] Tidak ada ikon tiga garis tersisa di aplikasi.
- [ ] Buka/tutup drawer mulus (tanpa patah, tanpa kedip hitam).
- [ ] `./gradlew assembleDebug` sukses, `versionCode = 23`, `versionName = "3.2-debug"`.

## Laporan akhir
Tulis ringkas: (1) penyebab strip hitam di atas, (2) file yang diubah, (3) hasil tiap centang (sebutkan rasio layar yang dipakai untuk uji), (4) hal yang belum bisa diuji di environment ini (misalnya di HP asli atau dengan kamera lubang) beserta cara mengujinya.
