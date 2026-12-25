# Prompt AI Studio — Home: kecilkan "Terakhir dibuka" + tambah Horoskop

Ubah HANYA bagian bawah menu Home (baris kartu "Terakhir dibuka" dan kartu gambar di sebelah kanannya). Header KAFKA, banner gambar, Hitung mundur, dan tombol "Mulai chat" TIDAK boleh berubah sedikit pun. Referensi tampilan: preview_home_horoskop.webp dan home_menu_horoskop.html.

## Struktur baris bawah (tinggi total tetap 215 dp, sama seperti sebelumnya)
- Kolom kiri (lebar 195 dp, jarak antar kartu 7 dp), isi dari atas ke bawah:
  1. Kartu "Terakhir dibuka" DIKECILKAN (tinggi sekitar 123 dp, bukan lagi setinggi kolom):
     - Teks "Terakhir dibuka" 10.5 sp.
     - Kartu menu terakhir (Pengaturan) jadi satu baris tinggi 40 dp: ikon 28 dp, judul 13 sp, "Lanjutkan" 9.5 sp, chevron di kanan. Border pink 1.5 dp tetap.
     - Teks "Sebelumnya" 9.5 sp.
     - Dua chip kecil sejajar satu baris (tinggi 23 dp): "Dashboard" dan "Chat" (sebelumnya dua baris penuh "Dashboard 9Router" dan "Chat").
  2. Kartu HOROSKOP di bawahnya, mengisi sisa tinggi (sekitar 85 dp), radius 15 dp, gaya kaca gelap + border pink sama dengan kartu lain:
     - Baris atas: lingkaran simbol zodiak (26 dp), nama zodiak (13 sp bold), rentang tanggal (9 sp), tulisan kecil "Horoskop" di kanan.
     - Baris bawah: 3 kolom sama lebar, masing-masing ikon + angka persen + bar tipis 3 dp. Urutan: Cinta (hati pink), Karier (tas), Uang (koin kuning). TANPA tulisan label, hanya ikon dan angka.
- Kolom kanan: kartu gambar tinggi (lebar 121 dp, tinggi 215 dp) TIDAK diubah.

## Data
- Zodiak diambil dari pilihan di menu Pengaturan (kartu ungu "Horoskop", 12 zodiak). Default "leo" jika belum dipilih. Jika Home berupa WebView: baca localStorage kunci "set" (JSON) field "horo"; jika native, baca dari penyimpanan pengaturan yang sama.
- Persentase dihitung lokal dari id zodiak + tanggal hari ini, rentang 40–99%, tetap sepanjang hari dan berganti besok (hash sederhana, tanpa API).
- Ketuk kartu horoskop membuka Pengaturan > Horoskop.

## Aturan
- Jangan menambah layar atau fitur lain. Jangan mengubah warna tema (pink #ff5fb8, magenta, hitam keunguan) atau font yang sudah dipakai.
- Pastikan tidak ada teks terpotong di layar 1080x2400 (360x800 dp); chip memakai ellipsis bila sempit.
- Beri tahu versionName baru setelah selesai.

## Slider (banner atas dan kartu gambar kanan) harus berfungsi
- Dua slider terpisah: banner 16:9 di atas (326x182 dp) dan kartu gambar tinggi di kanan (121x215 dp). Masing-masing minimal 2 gambar.
- Bisa digeser kiri/kanan (swipe) dengan efek snap; geser lebih dari ~18% lebar untuk pindah slide, di ujung ada efek tahan (tidak loop saat digeser).
- Titik indikator di tengah bawah (6 dp, aktif berupa pil 20x6 dp pink #ff5fb8); titik bisa diketuk untuk pindah slide.
- Otomatis berganti sendiri: banner tiap 5 detik, kartu kanan tiap 6,5 detik (berselang agar tidak serempak), loop kembali ke slide pertama. Berhenti sementara saat disentuh, lanjut setelah dilepas. Nonaktifkan otomatis jika pengguna mengaktifkan reduce motion.
- Tidak ada gambar indikator yang "tertanam" di dalam gambar; titik digambar sebagai elemen terpisah.
- Referensi perilaku: home_menu_horoskop.html (fungsi Slider).

## Isi banner atas
- Dua gambar 16:9 (pose_1.png dan pose_2.png, 1672x941), urutan: pose_2 dulu, lalu pose_1. Isi penuh banner (crop center).
- Sapaan di kanan atas tanpa kotak latar: "Selamat pagi/siang/sore/malam" (serif 15 sp) dan "Mau mengerjakan apa?" (serif 9.5 sp) dengan bayangan teks. Aturan jam: sebelum 11 pagi, sebelum 15 siang, sebelum 18 sore, selebihnya malam. Teks tidak ikut bergeser dan tidak menangkap sentuhan.

## Isi kartu gambar kanan
- Dua gambar vertikal 941x1672: 1002814130.png dulu, lalu 1002814129.png. Isi penuh kartu 121x215 dp (crop center). Perilaku slider sama dengan banner atas.

## Home TIDAK BOLEH bisa digulir (muat satu layar, ukuran menyesuaikan)
- Hapus scroll/ScrollView/verticalScroll dari Home. Seluruh isi harus muat di tinggi layar yang tersedia (setelah status bar dan navigation bar), di berbagai ukuran HP (contoh uji: 360x800, 360x640, 393x852, 412x915, 320x600 dp).
- Susunan vertikal (Column setinggi layar): header KAFKA (35 dp), banner slider, label "Hitung mundur", dua kartu hitung mundur (73 dp), baris bawah (Terakhir dibuka + Horoskop | kartu gambar), lalu tombol "Mulai chat" (42 dp) menempel di bawah dengan padding sistem (safe area).
- Banner: tinggi = min(lebar x 0,64, 26% tinggi layar, sisa ruang), minimal 110 dp. Baris bawah memakai sisa ruang (weight 1): tinggi minimal 200 dp, maksimal 272 dp. Jarak antar bagian mengikuti tinggi layar (sekitar 2% tinggi layar, batas 11 sampai 22 dp); sisa ruang berlebih menjadi jarak di atas tombol "Mulai chat".
- Kartu gambar kanan lebar sekitar 37% dan tingginya mengikuti baris bawah (gambar crop center). Kartu Horoskop mengisi sisa tinggi kolom kiri dan isinya tidak boleh terpotong.
- Tidak ada overscroll atau bounce di Home.

## Gambar slider: pakai ukuran ASLI
- Jangan diperkecil, dipotong, atau dikompres ulang. Pakai file asli apa adanya: banner pose_1.png dan pose_2.png (1672x941), kartu kanan 1002814130.png dan 1002814129.png (941x1672). Letakkan di drawable/assets tanpa resize (di Compose pakai painterResource/Coil dengan ContentScale.Crop; jangan set ukuran decode lebih kecil dari ukuran asli).

## Slide TIDAK boleh terpotong (rasio gambar = rasio kartu)
- Banner atas: lebar penuh (lebar layar dikurangi padding 17 dp kiri-kanan), tinggi = lebar x 9/16 (aspect ratio 16:9 persis, sama dengan gambar 1672x941). Tanpa crop, tanpa ContentScale.Crop yang memotong; pakai ContentScale.Fit/FillBounds pada kotak ber-rasio 16:9.
- Kartu kanan: lebar 43% dari lebar baris bawah, tinggi = lebar x 16/9 (aspect ratio 9:16 persis, sama dengan gambar 941x1672). Kolom kiri (Terakhir dibuka + Horoskop) mengikuti tinggi kartu kanan.
- Garis border pink digambar sebagai overlay di atas gambar (bukan border yang memakan ruang gambar) supaya rasio tetap persis.
- Jika layar pendek sehingga tidak muat, kecilkan banner dan baris bawah secara proporsional (rasio tetap), minimal 82% lebar; jangan memotong gambar dan jangan menambah scroll.
