# Prompt: Mode Theme (Normal / Bikini) — Ganti File HTML & Tutup Aplikasi Otomatis

## 1. Peran dan tujuan

Kamu adalah developer Android (WebView) + front-end. Kerjakan fitur **mode Theme** pada aplikasi "AI Saya / Kafka".

Menu **Theme** sudah ada. Sekarang menu itu harus punya **2 mode**:

| Mode | File HTML yang dipakai |
|---|---|
| **Normal** | `Normal.html` |
| **Bikini** | `Bikini_1.html` |

Perilaku yang diinginkan:

1. Pengguna membuka menu **Theme** dan memilih salah satu mode (Normal atau Bikini).
2. Pilihan **disimpan permanen**, lalu **aplikasi menutup dirinya sendiri**.
3. Saat aplikasi **dibuka lagi**, aplikasi memuat **file HTML sesuai mode yang dipilih** (Normal → `Normal.html`, Bikini → `Bikini_1.html`).
4. **Semua menu berubah background-nya, tanpa terkecuali.**

---

## 2. Kondisi file yang ada (hasil audit — jangan diasumsikan ulang)

Kedua file adalah bundle "Gabungan" yang berisi **10 halaman yang sama**, urutannya identik:

| # | Halaman | Path asli di bundle Bikini |
|---|---|---|
| 0 | Demo slide | `Normal/demo_slide.html` |
| 1 | Navigation drawer (berisi menu Theme) | `Normal/navigation_drawer_theme.html` |
| 2 | Pengaturan v3.8.2 | `Normal/Menu/pengaturan_v3.8.2.html` |
| 3 | Chat Kafka (replica) | `Normal/Menu/menu-chat-kafka-replica.html` |
| 4 | Menu sifat / Persona | `Normal/Menu/menu_sifat.html` |
| 5 | GitHub | `Normal/Menu/github.html` |
| 6 | Statistik token roleplay | `Normal/Menu/statistik_token_roleplay_background.html` |
| 7 | Statistik token | `Normal/Menu/statistik_token.html` |
| 8 | Home (horoskop) | `Normal/Menu/home_menu_horoskop_background-kedua.html` |
| 9 | Security | `Normal/Menu/security.html` |

Perbedaan teknis kedua file:

- `Normal.html` (±31 MB): header tab + 10 `<iframe srcdoc="...">` yang sudah dimuat semua, navigasi lewat `showPage(i)`.
- `Bikini_1.html` (±55 MB): header tab + array JS `const pages = [...]` (field `title`, `path`, `html`), iframe dimuat **lazy** saat tab dibuka. Tiap halaman sudah punya **override background bikini** (`#bg`, `#wallpaper`, `body::before`, atau `html,body{background:...!important}`), jadi **tidak perlu menambah CSS background baru** untuk mode Bikini.

Kode Theme yang ada sekarang (di halaman drawer):

- Pilihan disimpan di `localStorage` dengan key **`aisaya_theme`** (`'normal'` atau `'bikini'`).
- Fungsi `window.setTheme(mode)` dan event `theme:change` hanya mengganti variabel CSS `--drawer-bg` di drawer. **Ini tidak cukup**: halaman lain tidak ikut berubah.
- Drawer memanggil `Android.onMenuSelected(id, target)` untuk pindah menu; target menu Theme adalah `theme.html`.

Bridge `Android` yang sudah dipakai halaman lain: `navigate`, `openDrawer`, `openDashboard`, `setHoroscope`, `setRoleplayLimit`, `getGithubInfo`, `getInstalledGithub`, `requestStats`, `requestRoleplayStats`, `startScan`, `scanDone`, `copyText`. **Pertahankan semuanya, jangan diubah atau dihapus.**

---

## 3. Yang harus dikerjakan

### A. Layar Theme (`theme.html`)

- Tampilkan 2 pilihan jelas: **Normal** dan **Bikini**, dengan penanda mode yang sedang aktif (baca dari penyimpanan native, bukan hanya `localStorage`).
- Saat pengguna menekan salah satu mode:
  1. Jika mode **sama** dengan mode aktif → tampilkan pesan "Mode ini sudah aktif", **jangan** menutup aplikasi.
  2. Jika mode **berbeda** → tampilkan pesan singkat ("Tema diubah. Aplikasi akan ditutup, buka lagi untuk menerapkan."), tunggu ±600 ms, lalu panggil `Android.setThemeAndExit(mode)` dengan `mode` = `'normal'` atau `'bikini'`.
- Tetap tulis `localStorage['aisaya_theme'] = mode` (kompatibilitas dengan kode lama) dan tetap kirim event `theme:change`, tetapi **sumber kebenaran adalah penyimpanan native**.
- Fallback jika `window.Android` tidak ada (dibuka di browser untuk uji): simpan ke `localStorage`, tampilkan pesan "Muat ulang halaman untuk menerapkan", jangan error.

### B. Sisi Android (Kotlin)

1. **Penyimpanan native:** `SharedPreferences("aisaya", MODE_PRIVATE)`, key `aisaya_theme`, nilai default `normal`.
2. **Bridge baru** (`@JavascriptInterface`):
   - `getTheme(): String` → mengembalikan `"normal"` atau `"bikini"`.
   - `setThemeAndExit(mode: String)` → validasi `mode` (selain `bikini` dianggap `normal`), simpan dengan **`commit()`** (sinkron, **bukan** `apply()`, supaya data pasti tertulis sebelum proses ditutup), lalu tutup aplikasi sepenuhnya di main thread:
     ```kotlin
     runOnUiThread {
         finishAndRemoveTask()
         // opsional, agar proses benar-benar bersih saat dibuka lagi:
         Handler(Looper.getMainLooper()).postDelayed({ android.os.Process.killProcess(android.os.Process.myPid()) }, 300)
     }
     ```
3. **Saat aplikasi dibuka** (`onCreate`, **sebelum** WebView memuat apa pun): baca `aisaya_theme`, lalu muat **hanya satu** file:
   ```kotlin
   val file = if (mode == "bikini") "Bikini_1.html" else "Normal.html"
   webView.loadUrl("file:///android_asset/$file")
   ```
   - Taruh `Normal.html` dan `Bikini_1.html` di `app/src/main/assets/`.
   - **Jangan** memakai `loadData()` / `loadDataWithBaseURL()` untuk file sebesar ini (batas ukuran, bisa gagal/lambat). Pakai `file:///android_asset/`.
   - **Jangan memuat kedua file sekaligus.**
   - Pastikan `settings.javaScriptEnabled = true`, `settings.domStorageEnabled = true`, `settings.allowFileAccess = true`, dan pertimbangkan `android:largeHeap="true"` di manifest karena ukuran file.
4. Tidak ada animasi/layar splash baru yang mengubah alur lain.

### C. Semua menu harus berubah background (tanpa terkecuali)

Karena yang diganti adalah **file bundle-nya**, pastikan kedua bundle memuat 10 halaman di atas dan masing-masing punya background yang sesuai modenya:

- **Normal** → background asli tiap halaman (`Normal.html`).
- **Bikini** → background bikini tiap halaman (`Bikini_1.html`).

Lakukan audit sebelum selesai: buka tiap halaman 0–9 di **kedua mode** dan pastikan background **berbeda** antara Normal dan Bikini. Halaman yang wajib dicek (jangan ada yang terlewat): Demo slide, Navigation drawer, Pengaturan, Chat Kafka, Persona/Menu sifat, GitHub, Statistik token roleplay, Statistik token, Home horoskop, Security, **serta layar Theme itu sendiri**.

Kalau ada halaman yang background-nya masih sama di kedua mode (atau halaman Theme belum ada di bundle), **perbaiki di bundle yang bersangkutan** (tambahkan override background bikini mengikuti pola yang sudah dipakai, mis. `#bg{...}` atau `body::before{...}`), jangan hanya mengandalkan toggle CSS runtime.

### D. Jika APK memakai file per halaman (bukan bundle)

Gunakan struktur berikut dan satu fungsi `resolve(path)` yang memilih folder berdasarkan mode:

```
assets/Normal/...   (struktur path sama persis seperti kolom "Path asli" di atas)
assets/Bikini/...
```

`Android.onMenuSelected(id, target)` harus membuka `target` dari folder mode aktif. Aturan penutupan aplikasi dan penyimpanan mode **sama persis** seperti bagian A dan B.

---

## 4. Batasan (jangan dilanggar)

- Jangan mengubah desain, teks, atau perilaku lain di luar fitur Theme.
- Jangan menghapus atau mengganti nama file/halaman yang ada.
- Jangan mengubah nama bridge `Android.*` yang sudah ada.
- Jangan memakai `apply()` pada penyimpanan mode sebelum menutup aplikasi; pakai `commit()`.
- Jangan menutup aplikasi bila mode yang dipilih sama dengan mode aktif.

---

## 5. Skenario uji (harus lulus semua)

1. Install baru → aplikasi terbuka dengan **Normal.html**.
2. Theme → pilih **Bikini** → pesan muncul → aplikasi **menutup sendiri**.
3. Buka lagi → aplikasi memuat **Bikini_1.html**; cek **10 halaman + Theme**, semuanya background bikini.
4. Theme → pilih **Bikini** lagi → muncul "Mode ini sudah aktif", aplikasi **tidak** menutup.
5. Theme → pilih **Normal** → menutup sendiri → buka lagi → **Normal.html**, semua background kembali normal.
6. Matikan paksa aplikasi (swipe dari recent) setelah memilih mode → buka lagi → mode **tetap tersimpan**.
7. Reboot HP → buka aplikasi → mode **tetap tersimpan**.
8. Fitur lain (chat, statistik token, GitHub, security scan, pengaturan, horoskop) **tetap berfungsi** di kedua mode.
9. Dibuka di browser tanpa `window.Android` → tidak ada error di console.

---

## 6. Format hasil yang diminta

1. Daftar file yang diubah, dengan ringkasan perubahan per file.
2. Kode lengkap bagian yang berubah (`theme.html`, `MainActivity.kt` / bridge, dan manifest jika berubah).
3. Hasil audit background 10 halaman + Theme untuk kedua mode (tabel: halaman, Normal OK?, Bikini OK?).
4. Catatan jika ada halaman yang harus diperbaiki.
