# Prompt: navigation drawer baru edge-to-edge, dibuka lewat tombol love (versi debug 3.2, revisi 2: pas di HP 1080x2400)

Salin teks di bawah garis ke agent yang mengerjakan kode apk "AI Saya".

---

Ubah navigation drawer di apk "AI Saya" sesuai gambar baru. Naikkan versi debug ke **3.2**. Jangan mengubah desain halaman lain. Laporkan penyebab, file yang diubah, dan hasil tiap poin.

## File yang dilampirkan
- `drawer_baru_900x2400.webp` (900x2400): gambar drawer baru, **ukuran persis untuk HP pengguna (1080x2400, drawer lebar 900 px)**. Jangan diedit, jangan diberi overlay gelap/gradasi, jangan diregangkan.
- `navigation_drawer_v3_2.html`: contoh yang sudah jadi (pratinjau). Tiru posisi dan perilakunya. Ada tombol rasio layar dan "Tampilkan area sentuh".

Taruh gambar di `app/src/main/res/drawable-nodpi/drawer_baru_900x2400.webp`. Hapus semua gambar latar drawer lama dari kode.

## Masalah yang diperbaiki (dari screenshot HP pengguna 1080x2400)
1. **Ada ruang kosong gelap di bawah gambar** (sekitar 20% tinggi). Penyebab: gambar lama berrasio 9:16, sedangkan layar HP 9:20.
2. **Jam dan ikon status bar dobel** (jam "18:54" tergambar di gambar tertimpa jam asli "9:52"). Penyebab: gambar lama adalah tangkapan layar yang membawa status bar.
3. **Gambar sempat lonjong** (versi sebelumnya diregangkan). Gambar tidak boleh diregangkan ke arah mana pun.
4. Drawer tidak sampai ke atas (strip hitam di status bar), dibuka dengan geser dari tepi, tombol masih tiga garis. Semua diperbaiki di bawah.

Gambar baru sudah dibuat khusus: ikon status bar dihapus dari gambar, tinggi diperpanjang jadi 900x2400 dengan jarak antar-baris menu sedikit lebih lega (rasio ikon dan teks tetap asli, tidak diregangkan). **Kamu tidak perlu mengedit gambar.**

## 1. Edge-to-edge
- Di `MainActivity`: `enableEdgeToEdge()` (atau `WindowCompat.setDecorFitsSystemWindows(window, false)`), status bar dan navigation bar transparan, ikon status bar terang.
- Di `ModalNavigationDrawer`, sheet drawer:
  - `ModalDrawerSheet(windowInsets = WindowInsets(0, 0, 0, 0), drawerShape = RectangleShape, drawerContainerColor = Color(0xFF12060F), drawerTonalElevation = 0.dp)`
  - Tidak ada `statusBarsPadding()`, `systemBarsPadding()`, atau `padding` dari `Scaffold` pada sheet itu.
  - Tinggi sheet `fillMaxHeight()`, dari tepi paling atas (y = 0) sampai paling bawah.
- Lebar drawer = **83,33% lebar layar** (900 dari 1080). Hitung dari `LocalConfiguration.current.screenWidthDp`, jangan angka dp tetap.
- Layar dengan poni/kamera lubang: `layoutInDisplayCutoutMode = shortEdges`.
- Hapus semua latar hitam/`Box` pengisi di belakang status bar yang membuat strip hitam.
- Status bar asli HP tampil di atas gambar (jam asli, sinyal, baterai). Di gambar sudah tidak ada jam atau ikon tergambar, jadi tidak akan dobel.

## 2. Gambar drawer, rasio asli 3:8 (tidak lonjong, tidak ada ruang kosong)
- Di dalam sheet, buat satu Box: `Box(Modifier.fillMaxWidth().aspectRatio(900f / 2400f).align(Alignment.BottomStart))`, dan beri sheet `Modifier.clipToBounds()`.
- Di dalam Box itu: `Image(painterResource(R.drawable.drawer_baru_900x2400), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)`. `FillBounds` aman karena Box sudah berrasio sama dengan gambar.
- **Jangan** menaruh gambar langsung di sheet dengan `fillMaxSize()` + `FillBounds`, dan jangan pakai `Crop`/`Fit` pada sheet. Itu yang menyebabkan lonjong atau ruang kosong.
- Di HP 1080x2400 (9:20) Box pas penuh sheet: tidak ada sisa atas atau bawah.
- Layar lebih pendek dari 9:20 (misalnya 9:19,5): bagian atas gambar terpotong sedikit (hanya rambut paling atas), menu tetap utuh. Layar lebih tinggi dari 9:20: sisa di atas Box diisi warna `#12060F`. Laporkan rasio layar yang dipakai uji.
- Seluruh tampilan menu (judul MENU, ALAT, ikon, teks, tombol Home yang menyala, kotak "Sisa token", tombol Pengaturan, tombol X) **sudah ada di gambar**. Jangan gambar ulang menu dengan komponen lain.
- Decode gambar sekali, di background (Coil `size` sesuai tampilan, `Dispatchers.IO`), supaya buka drawer tidak patah.

## 3. Area sentuh di atas gambar
Buat area sentuh transparan (`Box` + `clickable`, tanpa warna) di dalam Box gambar, posisi dan ukuran **dalam persen dari lebar/tinggi Box gambar** (bukan dp tetap):

| Item | Kiri | Atas | Lebar | Tinggi | Aksi |
|---|---|---|---|---|---|
| Home | 3,83% | 29,2% | 92,73% | 5,3% | buka Home |
| Chat | 3,83% | 34,91% | 92,73% | 5,66% | buka Chat |
| Persona | 3,83% | 41,07% | 92,73% | 5,38% | buka Persona |
| Statistik token | 3,83% | 46,86% | 92,73% | 5,33% | buka Statistik token |
| Security | 3,83% | 52,74% | 92,73% | 5,42% | buka Security |
| File Hermes | 3,83% | 62,2% | 92,73% | 5,62% | buka File Hermes |
| Dashboard 9Router | 3,83% | 68,37% | 92,73% | 4,95% | buka Dashboard 9Router |
| OpenCode Web | 3,83% | 73,87% | 92,73% | 4,95% | buka OpenCode Web |
| Pengaturan | 5,36% | 89,69% | 88,65% | 5,29% | buka Pengaturan |
| Tutup | 87,12% | 3,82% | 11,48% | 4,3% | tutup drawer |

- Tinggi tiap area minimal 48 dp. Di HP 1080x2400 angka di atas sudah sekitar 46 sampai 50 dp; jika kurang dari 48 dp, perbesar ke atas dan bawah sampai 48 dp (jangan menutupi baris tetangga).
- Efek tekan tipis (`indication` putih transparan 12%, bentuk kapsul). Jangan ubah warna lain.
- Setelah memilih menu, tutup drawer lalu pindah halaman (transisi 250 ms, sama seperti menu lain).
- Kotak "Sisa token" tidak bisa diklik. Di gambar, bar dan teks tertulis 100%. Agar menunjukkan token asli: tutup bagian bar yang kosong dari kanan dengan kotak berwarna sama dengan latar bar (ambil warna dari gambar) dan timpa teks persen dengan teks asli (font, ukuran, warna sama). Kalau sulit dibuat rapi, tampilkan gambar apa adanya dan laporkan sebagai catatan.

## 4. Buka drawer hanya lewat tombol
- `ModalNavigationDrawer(gesturesEnabled = false, ...)`. Tidak boleh ada geser dari tepi kiri untuk membuka.
- Dibuka hanya dengan menekan tombol love di pojok kiri atas (`drawerState.open()` di coroutine).
- Ditutup lewat: tombol X, ketuk area gelap di luar drawer (scrim), atau tombol Kembali sistem (`BackHandler`).
- Pastikan geser dari tepi layar (gesture kembali sistem) tidak membuka drawer.
- Scrim: hitam 60%. Animasi buka/tutup 250 ms, `CubicBezierEasing(0.2f, 0.8f, 0.2f, 1.0f)`, lewat `graphicsLayer`/translasi saja.

## 5. Ikon love menggantikan tiga garis
- Ganti `Icons.Default.Menu` (tiga garis) di **semua** top bar (Home, Chat, Persona, Statistik token, Security, Pengaturan, File Hermes, dan lainnya) dengan ikon hati outline.
- Pakai `Icons.Outlined.FavoriteBorder` atau vektor hati sendiri (stroke 2 dp, tanpa isi), warna pink `#FF3FB8`, cahaya neon tipis. Latar tombol bulat pink transparan 12%.
- Ukuran dan posisi tombol sama seperti tombol tiga garis sebelumnya (tidak menggeser judul "KAFKA" atau "Pengaturan").
- Hapus sisa ikon tiga garis di kode (`Icons.Default.Menu`, `Icons.Rounded.Menu`, vektor `ic_menu`, dan sejenisnya).
- `contentDescription` = "Buka menu".

## 6. Versi 3.2
- `app/build.gradle.kts`: `versionCode = 23`, `versionName = "3.2"` (build debug terbaca `3.2-debug`).
- Perbarui tes yang mengecek versi (`ExampleRobolectricTest.kt` dan lainnya): `VERSION_CODE = 23`, `VERSION_NAME = "3.2-debug"`.
- Perbarui teks versi di Pengaturan/Tentang jadi "Versi 3.2-debug".

## Hal yang tidak boleh berubah
- Isi gambar drawer (tanpa overlay tambahan, tanpa blur, tanpa diregangkan).
- Desain halaman lain, layar loading (versi 3.1), video loading.
- Perilaku buka halaman dari menu.

## Uji penerimaan (centang semua sebelum lapor selesai)
- [ ] Drawer mulai dari tepi paling atas sampai paling bawah, **tidak ada ruang kosong gelap di bawah**, tidak ada strip hitam di atas.
- [ ] **Hanya satu jam** terlihat (jam asli HP); tidak ada jam atau ikon status yang tergambar di gambar.
- [ ] Gambar **tidak lonjong**: lingkaran ikon tetap bulat, teks tidak sempit (bandingkan dengan pratinjau HTML).
- [ ] Lebar drawer 83,33% layar; sisa layar gelap (scrim) menampilkan halaman di belakangnya.
- [ ] Geser dari tepi kiri layar **tidak** membuka drawer.
- [ ] Tombol love membuka drawer; tombol X, scrim, dan tombol Kembali menutupnya.
- [ ] Semua 9 item menu membuka halaman yang benar; area sentuh pas di atas tulisan menu masing-masing.
- [ ] Tidak ada ikon tiga garis tersisa di aplikasi.
- [ ] Buka/tutup drawer mulus (tanpa patah, tanpa kedip hitam).
- [ ] `./gradlew assembleDebug` sukses, `versionCode = 23`, `versionName = "3.2-debug"`.

## Laporan akhir
Tulis ringkas: (1) penyebab ruang kosong dan jam dobel, (2) file yang diubah, (3) hasil tiap centang (sebutkan rasio layar uji), (4) hal yang belum bisa diuji di environment ini (HP asli, kamera lubang) beserta cara mengujinya.
