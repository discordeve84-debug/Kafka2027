# Prompt: pasang menu GitHub dan perbarui Pengaturan di apk AI Saya

Kamu bekerja di proyek Android "AI Saya" (Kotlin, Compose, WebView). Halaman menu berupa HTML satu file di dalam WebView dengan jembatan JavaScript `Android.*`. Dua file HTML sudah jadi dan **tidak boleh didesain ulang**: `pengaturan.html` (v2.3) dan `github.html` (v1.1). Tugasmu hanya memasangnya dan menyambungkan jembatannya.

## Langkah 0: baca dulu
Sebelum mengubah apa pun, baca kode yang ada: `MenuWebViewHost.kt`, `SettingsScreen.kt`, `NavigationDrawerSheet.kt`, `RoleplayScreen.kt`, dan tempat jembatan `Android` didefinisikan. Cari cara tombol "Log Debug Termux" membuka halamannya, lalu pakai pola yang sama untuk GitHub. Jangan menebak nama kelas atau fungsi; kalau tidak ketemu, katakan apa yang tidak ketemu.

## Tugas

### 1. Pengaturan (`pengaturan.html` v2.3)
- Ganti halaman Pengaturan dengan file ini.
- Bagian "Pengaturan Roleplay" **sudah dihapus dari halaman**. Halaman tidak lagi memanggil `Android.saveRoleplaySettings`. Cek apakah ada kode Kotlin lain yang masih bergantung padanya; jangan hapus penyimpanan pengaturan roleplay yang dipakai layar Roleplay, kecuali tidak dipakai di mana pun dan kamu sudah memastikannya.
- Tombol baru "GitHub" ada di bawah "Log Debug Termux" dan memanggil `Android.navigate('github')`.

### 2. Menu GitHub (`github.html` v1.1, file baru)
- Daftarkan key navigasi `github` ke `github.html`, dengan mekanisme yang sama seperti halaman menu lain. Tombol panah kembali memanggil `Android.goBack()`; kalau tidak ada, memanggil `Android.navigate('pengaturan')`.
- Jangan menambah item baru di navigation drawer kecuali diminta.
- Halaman ini punya header sendiri (panah kembali), jadi jangan tampilkan tombol love pembuka drawer di atasnya.

### 3. Jembatan JavaScript (`@JavascriptInterface`)
Implementasikan, semuanya aman bila dipanggil dari thread WebView:

| Fungsi | Perilaku |
|---|---|
| `getInstalledGithub(): String` | JSON array `[{"nama":"pemilik/repo","url":"https://github.com/pemilik/repo","versi":"v1.0","catatan":"...","tanggal":"19:33:50","status":"ok"}]`. `status` bernilai `ok`, `update`, atau `error`. Array kosong `[]` bila belum ada. |
| `getGithubInfo(): String` | Opsional. JSON `{"git":true}` bila Git terpasang di Termux, `{"git":false}` bila tidak. |
| `openExternalUrl(url)` | Buka di peramban luar. Terima **hanya** `https://github.com/...`; tolak yang lain. |
| `updateAllGithub()` | Jalankan pembaruan semua repo lewat Termux (`RunCommandService`, sama seperti Restart AI), lalu perbarui daftar. |
| `checkGithubUpdates()` | Periksa pembaruan tiap repo (mis. `git fetch` dan bandingkan), lalu isi `status`. |
| `copyText(text)` | Salin ke clipboard Android. |
| `goBack()` | Kembali ke halaman sebelumnya. |

Untuk mendorong data baru ke halaman terbuka, panggil `evaluateJavascript("GitHubList.set(" + json + ")", null)`.

### 4. Sumber daftar repo
Isi daftar dari repositori yang benar-benar terpasang di apk (folder yang dikelola apk/Termux, bukan daftar karangan). Ambil nama dan URL dari `git remote get-url origin`, versi dari tag atau commit, dan tanggal dari commit terakhir. Bila belum ada satu pun, kembalikan `[]`; halaman akan menampilkan keadaan kosong. **Jangan mengisi data contoh di apk produksi.** Data contoh hanya muncul di browser dengan `?demo=1`.

## Batasan
- Jangan mengubah tampilan, warna, atau tata letak kedua HTML.
- Jangan memasang repositori baru dari internet tanpa perintah pengguna.
- Jangan menampilkan atau menyimpan token GitHub di halaman atau log.
- Jangan memasukkan integrasi G0DM0D3 atau repo sejenis (jailbreak model); itu di luar cakupan.
- Jangan menyentuh menu lain (Home, Roleplay, Statistik, Security).

## Selesai bila
1. Pengaturan > "GitHub" membuka halaman GitHub; panah kembali ke Pengaturan.
2. Daftar menampilkan repo yang benar-benar terpasang, atau keadaan kosong bila tidak ada.
3. "Cek pembaruan", "Perbarui semua", "Buka di GitHub", dan ikon salin berfungsi.
4. Layar Roleplay tetap bekerja seperti sebelumnya.
5. Build berhasil; sebutkan file Kotlin yang kamu ubah dan apa yang belum bisa kamu uji.

Di akhir, tulis ringkasan pendek: apa yang dikerjakan, apa yang tidak, dan keputusan yang kamu ambil sendiri.
