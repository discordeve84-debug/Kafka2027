# Prompt: Ganti Navigation Drawer "AI Saya" (desain neon)

Kamu adalah developer Android (Kotlin + Jetpack Compose). Ganti tampilan navigation drawer di aplikasi "AI Saya" agar **sama persis** dengan desain di bawah. Jangan ubah layar lain dan jangan ubah logika yang sudah jalan (9Router, Termux, OpenCode, chat, persona, security, pengaturan).

## File acuan (saya unggah bersama prompt ini)
1. `1002820257.png` — screenshot desain target. Ini acuan utama. Samakan tata letak, warna, dan ukuran.
2. `navigation_drawer_neon.html` — versi HTML dari desain yang sama. Pakai untuk melihat warna, ukuran, dan gaya detailnya (glow, border, ornamen).
3. `drawer_latar.webp` — gambar latar karakter Kafka untuk bagian atas drawer. Taruh di `res/drawable-nodpi/`.

Kalau ada beda antara screenshot dan HTML, ikuti screenshot.

## Ukuran (dp, layar acuan 360 dp lebar)
Semua posisi dihitung dari atas drawer.

- Drawer: lebar **277 dp**, mulai **33 dp** dari atas (di bawah status bar), sampai dasar layar. Sudut kanan atas membulat **17 dp**. Border pink 1,5 dp dengan glow. Di belakangnya ada scrim hitam sekitar 58%.
- Avatar: lingkaran **86 dp** di kiri (x 5 dp, y 123 dp) dengan cincin pink ganda dan glow. Isinya potongan wajah dari gambar latar.
- Judul "AI Saya": font serif tebal (mirip Playfair Display Bold), **25 sp**, warna `#FFD9EF`, glow pink. Di kanan avatar.
- Status: titik hijau 9 dp + teks "9Router terhubung" **10,5 sp** di bawah judul.
- Tombol X: segi enam **34 dp**, border pink, ikon X putih. Di kanan atas drawer. Fungsi: menutup drawer.
- Label "MENU" (y 197 dp) dan "ALAT" (y 441 dp): font serif **11,5 sp**, warna `#FFE3F4`, diikuti garis pink tipis sampai kanan dengan bintang empat sudut di tengah dan ujung kanan.
- Daftar MENU (x 15 dp, lebar 247 dp):

  | Menu | Tinggi | Jarak dari atas drawer |
  |---|---|---|
  | Home | 40 dp | 212 dp |
  | Chat | 37 dp | 261 dp |
  | Persona | 37 dp | 300 dp |
  | Statistik token | 37 dp | 340 dp |
  | Security | 37 dp | 380 dp |

- Daftar ALAT (x 15 dp, lebar 247 dp), tinggi 38 dp: File Hermes (456 dp), Dashboard 9Router (497 dp), OpenCode Web (537 dp).
- Kartu "Sisa token": x 17 dp, y 601 dp, ukuran 245 x 71 dp, sudut 14 dp.
- Tombol Pengaturan: x 15 dp, y 687 dp, ukuran 247 x 42 dp, pil penuh.
- Tinggi total drawer di layar acuan: 767 dp.

Kalau layar lebih pendek atau lebih panjang, bagian MENU dan ALAT boleh digulir. Kartu Sisa token dan tombol Pengaturan tetap menempel di bawah dan selalu terlihat.

## Gaya tiap bagian
- **Latar drawer:** gradasi ungu gelap `#2A0B27` ke `#170416`. Gambar `drawer_latar.webp` di bagian atas (kepala dan badan Kafka di kanan atas), memudar ke gelap dari kira-kira 40% tinggi ke bawah dan memudar di sisi kiri. Di bagian bawah tambahkan mawar magenta gelap, kelopak pink kecil melayang, dan rantai tipis di tepi kiri. Boleh digambar dengan vector drawable atau Canvas.
- **Item menu biasa:** pil dengan border pink 1,5 dp (alpha ~50%), isi kaca gelap `#26072A` ke `#1A0518`, garis dalam tipis, glow lembut. Ikon garis (outline) pink `#FF4FC0` 25 dp dengan glow, di x 15 dp dari kiri item. Teks putih **15 sp** medium, mulai x 59 dp dari kiri item. Tidak ada panah.
- **Item aktif (Home di desain):** isi gradasi mendatar `#FF35A8` ke `#D3198A` ke `#8D1262` ke `#4A0C3A`, border putih-pink `#FF9DE2` 1,3 dp, glow luar kuat, kilau tipis di atas. Ikon dan teks putih, ada panah `>` putih di kanan (tebal 1,5 dp).
- **Ikon:** Home (rumah), Chat (gelembung + 3 titik), Persona (hati dengan wajah tersenyum), Statistik token (3 batang), Security (perisai + centang), File Hermes (folder), Dashboard 9Router (4 kotak), OpenCode Web (`</>`), Pengaturan (gigi).
- **Kartu Sisa token:** border pink, isi kaca gelap. Di kiri ada ornamen sayap kelelawar gelap dengan permata pink berbentuk belah ketupat di tengah. Teks "Sisa token" (13 sp, putih) dan "100%" (13 sp, rata kanan). Di bawahnya bar berbingkai ujung runcing ke kanan dengan ornamen kecil seperti sekop di ujung. Isi bar gradasi pink terang `#FF74CF` ke `#FF2FA6` ke `#B30E74`, dengan garis gelombang tipis dan kilau di atas.
- **Tombol Pengaturan:** gaya sama dengan item aktif, ikon gigi putih, teks "Pengaturan" **14,5 sp**, panah `>` di kanan.
- **Font teks menu:** Plus Jakarta Sans atau Poppins. Judul dan label: serif.

## Perilaku
1. Bar Sisa token mengikuti data token yang sudah ada: `sisa% = 1 - terpakai / limit`. Lebar isi bar = sisa%. Teks persen ikut berubah. Kalau 0%, isi bar kosong dan permata redup.
2. Status 9Router: terhubung = titik hijau; sedang menyala = titik kuning dengan teks "9Router memulai…"; mati = titik abu-abu dengan teks "9Router mati". Pakai status 9Router yang sudah ada di aplikasi.
3. Menu aktif mengikuti layar yang sedang dibuka. Menu terakhir yang dipakai tetap disimpan seperti yang sudah ada (jangan hapus logika itu).
4. Ketuk menu: buka layar yang sesuai, lalu tutup drawer. Dashboard 9Router dan OpenCode Web tetap membuka seperti sekarang.
5. Tutup drawer lewat: tombol X, ketuk area gelap, geser ke kiri, atau tombol Back.
6. Buka drawer lewat tombol hamburger yang sudah ada, atau geser dari tepi kiri.
7. Animasi buka/tutup: geser dari kiri, sekitar 300 ms.

## Yang harus dijaga
- Tulis ulang hanya komponen drawer. Tampilkan seluruh kode file yang berubah, lengkap (bukan potongan).
- Jangan menulis password atau API key di kode.
- Pastikan aplikasi bisa di-build tanpa error. Setelah selesai, tulis ringkas file apa saja yang berubah.
- Kalau ada bagian desain yang tidak bisa dibuat persis, bilang bagian mana dan beri pendekatan terdekat.
