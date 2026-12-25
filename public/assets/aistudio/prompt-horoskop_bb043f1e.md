# PROMPT: Kotak Horoskop (Pengaturan + Home) — AI Saya v2.5

Ganti layout Pengaturan dan Home dengan dua file HTML terlampir. Jangan ubah desain, warna, atau latar gambar.

## File
- `pengaturan_horoskop.html` → menu Pengaturan
- `home_menu_horoskop.html` → menu Home

## Fitur
1. **Pengaturan**: kartu ungu "Horoskop" berisi 12 tombol zodiak (Aries … Pisces). Pengguna memilih satu. Pilihan langsung tersimpan.
2. **Home**: kotak "Horoskop" hanya menampilkan zodiak yang dipilih dan 3 persentase.
3. Ketiga persentase hanya berupa ikon + bar + angka %, tanpa tulisan label:
   - ikon hati = Cinta
   - ikon koper = Karier
   - ikon koin = Uang
4. Jika belum ada zodiak dipilih, Home menampilkan teks "Belum ada horoskop dipilih. Pilih zodiakmu di menu Pengaturan."

## Penyimpanan
- `localStorage` kunci `set` (JSON), field `horo` = id zodiak huruf kecil:
  `aries, taurus, gemini, cancer, leo, virgo, libra, scorpio, sagittarius, capricorn, aquarius, pisces`
- Saat memilih, Pengaturan juga memanggil `Android.setHoroscope(id)` jika ada, dan mengirim event `settings:horoskop`.
- Home membaca ulang saat layar dibuka kembali (focus, visibilitychange, storage). Dari Kotlin bisa dipanggil `window.Home.refreshHoroskop()`.

## Persentase
- Dihitung di HTML dari zodiak + tanggal lokal hari ini (rentang 40–99%). Hasil tetap sepanjang hari, berganti besok.
- Ini hiburan, bukan data astronomi.

## Opsional: teks horoskop dari GitHub/API gratis
- Spesifikasi: https://github.com/api-evangelist/horoscope-api (layanan freehoroscopeapi.com, tanpa API key)
- Endpoint: `GET https://freehoroscopeapi.com/api/v1/get-horoscope/daily?sign=leo` (juga `weekly`, `monthly`)
- Jawaban JSON berisi teks, tidak berisi persentase. Jangan dipakai untuk persentase.
- Alternatif open source yang bisa dipasang sendiri: https://github.com/sameerkumar18/aztro (Apache 2.0)

## Aturan
- Jangan menulis password atau API key di kode atau catatan.
- Catat perubahan di `point.md`.
