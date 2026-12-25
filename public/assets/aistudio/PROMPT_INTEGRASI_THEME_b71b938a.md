# Prompt integrasi — Theme Normal / Bikini (HTML mandiri, tanpa zip)

## Tugas
Pasang pergantian theme di semua halaman AI Saya. Pilihan dibaca dari menu Theme (`theme.html`).
- **Normal** → latar dan gambar versi normal.
- **Bikini** → latar dan gambar versi bikini.
Yang berganti: latar tiap menu, latar navigation drawer, gambar slider Home dan demo slide.

## Aturan penting
- Tiap file HTML **mandiri**: gambar Normal dan Bikini sudah tertanam (base64 WebP/JPG), tidak butuh folder `assets` atau file lain.
- Jangan ubah layout, isi menu, logika navigasi, atau `theme.html`.
- Jangan menambah gambar eksternal. Semua gambar baru ditanam di blok `#theme-core`.

## Kontrak theme (sudah dipakai theme.html)
- `localStorage` kunci `aisaya_theme` bernilai `normal` atau `bikini` (default `normal`).
- Event `theme:change` (`detail.theme`) dan `Android.onThemeSelected(mode)`.
- Pratinjau tanpa menyimpan: `?theme=bikini` atau `?theme=normal`.

## Cara kerja di tiap halaman
1. Tepat setelah `<head>` ada blok `<script id="theme-core">`. Isinya `IMG = { normal:{slot:dataURI}, bikini:{slot:dataURI} }`.
2. Blok itu membaca `aisaya_theme`, memasang `<html data-theme="...">`, dan variabel CSS `--img-<slot>` berisi `url("data:...")` untuk theme aktif.
3. CSS memakai `var(--img-<slot>)`. Aturan khusus bikini ada di `<style id="theme-bikini">` dengan selector `html[data-theme="bikini"] ...`.
4. Sinkron: event `storage`, `BroadcastChannel('aisaya_theme')`, `pageshow`, `focus`, `visibilitychange`. Halaman yang sudah terbuka ikut berganti saat theme dipilih.
5. API: `Theme.get()`, `Theme.set(mode)`, `setTheme(mode)`. Dari APK: `evaluateJavascript("setTheme('bikini')")`.

## Slot per halaman
| File | Slot | Normal | Bikini |
|---|---|---|---|
| home_menu_horoskop_background-kedua.html | bg-home, home-hero-1/2 (banner 16:9, 5 dtk), home-card-1/2 (kartu 9:16, 6,5 dtk) | gambar asli Home | Semua menu + 4 slide bikini |
| demo_slide.html | home-hero-1/2, home-card-1/2 | sama seperti Home | sama seperti Home |
| menu-chat-kafka-replica.html | bg-chat | latar chat asli | Semua menu |
| menu_sifat.html (Persona) | bg-persona | latar chat normal (terang) | Semua menu |
| pengaturan_v3.8.2.html | bg-pengaturan | latar asli | Semua menu |
| github.html | bg-github | latar asli | Semua menu |
| security.html | bg-security | latar chat normal (terang) | Semua menu |
| statistik_token.html | bg-statistik | latar chat normal (terang) | Semua menu |
| statistik_token_roleplay_background.html | bg-roleplay | latar biru asli | Semua menu |
| navigation_drawer_theme.html | drawer (panel + latar halaman) | latar drawer asli | Navigation drawer |

## Aturan gambar
- Normal: `background: <overlay>, var(--img-bg-xxx) 58% top/cover no-repeat`.
- Bikini: overlay `rgba(18,6,15,.58) → .78 (40%) → .88`, `center/cover no-repeat`.
- Persona, Security, Statistik token (Normal dan Bikini): overlay ringan `rgba(18,6,15,.34) → .52 (45%) → .72`, `center/cover`; kartu Security/Statistik `rgba(31,14,28,.60)` + blur 6px agar latar terlihat. Gambar normal lama Security/Statistik sudah digelapkan di filenya sehingga tidak dipakai.
- Home saat bikini: teks sapaan `.greet` disembunyikan.
- Banner 16:9 memakai gambar lebar, kartu 9:16 memakai gambar tegak (urutan di zip bikini sebelumnya tertukar, sudah dibetulkan).

## Menambah halaman menu baru
1. Salin blok `#theme-core` dari halaman lain ke bawah `<head>`, sisakan slot baru saja di `IMG`.
2. Pakai `var(--img-bg-baru)` pada CSS latar.
3. Tambah satu aturan `html[data-theme="bikini"] ...` bila overlay bikini berbeda.

## Uji cepat
- Buka tiap halaman dengan `?theme=normal` lalu `?theme=bikini`.
- Pilih Bikini di Theme lalu buka Home, Chat, Persona, Pengaturan, GitHub, Security, Statistik, drawer: semua harus berlatar bikini.
- Pilih Normal: semua kembali. Console bebas error.
