# Update aplikasi ke versi 1.6

Kerjakan ketiga bagian berikut.

## BAGIAN 1: Ganti nama menu jadi Persona, dan jangan sambung ulang saat memilih sifat

### 1. Ganti nama
Ganti semua teks yang terlihat pengguna "Personality" menjadi "Persona": menu navigasi, judul layar, tombol atau pintasan di layar lain, dan pesan notifikasi/snackbar (contoh: "Persona aktif: Tsundere • Robot"). Nama kelas, rute, dan kunci DataStore JANGAN diubah, supaya pilihan yang tersimpan tidak hilang.

### 2. Sambung ulang saat memilih sifat
Masalah: setelah memilih sifat di menu ini, aplikasi menghubungkan ulang ke 9Router dan lama.

Memilih sifat, mengganti gaya bicara, "Pakai sifat ini", dan "Kembali ke netral" hanya boleh menyimpan pilihan. Tindakan itu TIDAK boleh:
- mengirim perintah start/stop ke Termux,
- memulai ulang foreground service atau watchdog,
- mengubah status koneksi menjadi "Memeriksa" atau "Menyalakan",
- membuat Activity atau ViewModel dibuat ulang.

Telusuri alur sebenarnya (termasuk ON_START/ON_STOP di MainActivity, `navigateToTab`, dan `checkRouterStatus`) dan jelaskan penyebab yang kamu temukan. Kalau tidak menemukan penyebabnya, katakan terus terang, jangan menebak.

Selain itu: di `checkRouterStatus`, jika status sekarang sudah Terhubung, periksa diam-diam tanpa mengubah status ke "Memeriksa". Ubah status hanya jika pemeriksaan gagal.

Tambahkan satu baris di Log Debug setiap kali persona disimpan ("Persona disimpan: ...").

## BAGIAN 2: Tambahkan "Agent" (dari Agency Agents) ke Chat

Pengguna ingin memakai file agent Markdown dari proyek Agency Agents di Chat aplikasi ini. Chat tetap memanggil 9Router langsung (tidak lewat OpenCode).

### Sumber agent
- Baca semua file `.md` di subfolder `agents` di dalam folder Hermes yang sudah dipilih (SAF, hanya baca).
- Tiap file punya frontmatter di antara `---` berisi `name` dan `description` (nilainya bisa memakai tanda kutip). Isi setelah frontmatter adalah instruksi agent.
- File tanpa frontmatter: pakai nama file sebagai nama. Lewati file yang lebih besar dari 60 KB dan beri tahu pengguna.

### Tampilan
- Di Chat, tambahkan tombol "Agent" di sebelah tombol "Web". Jangan menambah item menu navigasi untuk ini.
- Tombol membuka lembar bawah: kolom cari, daftar agent (nama dan deskripsi), pilihan "Tanpa agent", dan tombol "Muat ulang".
- Jika folder Hermes belum dipilih atau subfolder `agents` kosong, tampilkan penjelasan dan tombol pilih folder.
- Saat aktif, tombol menampilkan nama agent. Simpan pilihan di DataStore.
- Ikuti warna dan gaya layar Chat yang sudah ada.

### Cara kerja
- Saat agent aktif, masukkan instruksinya ke pesan `system` pada setiap permintaan chat (stream dan non-stream). Gabungkan dengan pesan system lain, jangan menimpa.
- Urutan: instruksi agent, lalu aturan persona (jika aktif), lalu: "Jawab dalam bahasa Indonesia kecuali diminta lain. Di aplikasi ini kamu tidak bisa menjalankan perintah, membuka internet sendiri, atau mengubah file. Jangan mengaku sudah melakukannya. Berikan langkah atau kodenya."
- Persona hanya mengatur gaya bicara, agent mengatur keahlian.
- Fitur Web dan lampiran file tetap berfungsi seperti sekarang.
- Jangan simpan instruksi agent ke riwayat chat.
- Jika file agent yang aktif sudah hilang, kembali ke "Tanpa agent" dan beri tahu pengguna.

## BAGIAN 3: Ganti navigasi bawah menjadi navigation drawer
Ikuti mockup `drawer_terbuka_security.png` (drawer terbuka) dan `layar_security_hamburger.png` (header dengan tombol hamburger).

- Hapus navigasi bawah dan NavigationRail. Pakai `ModalNavigationDrawer`.
- Di layar utama (Home, Chat, Persona, Security, Pengaturan, Statistik token) tombol kembali diganti tombol hamburger (`drawer_menu.png`). Layar Debug dan layar turunan lain tetap memakai tombol kembali.
- Drawer bisa dibuka dengan tombol atau geser dari tepi, dan ditutup dengan `drawer_tutup.png`, ketuk di luar, atau tombol kembali Android.
- Header drawer: avatar Kafka yang sudah ada, "AI Saya", dan status 9Router yang NYATA (bukan teks tetap).
- Grup MENU: Home, Chat, **Persona** (di mockup masih tertulis Personality), Statistik token, Security.
- Grup ALAT: File Hermes, Dashboard 9Router, OpenCode Web. Fungsinya sama dengan tombol yang sudah ada di aplikasi.
- Bawah: kartu sisa token memakai bar token yang sudah ada dengan data pemakaian NYATA (jangan "contoh 50%"), lalu Pengaturan.
- Item aktif diberi latar dan garis pink seperti mockup.
- Ikon: `drawer_home`, `drawer_chat`, `drawer_personality`, `drawer_statistik`, `drawer_security`, `drawer_folder`, `drawer_dashboard`, `drawer_kode`, `drawer_pengaturan` (.png). Taruh di `res/drawable-nodpi`. Latar, header, dan item digambar dengan Compose.
- Isi drawer harus bisa digulir di HP kecil.
- Berpindah menu lewat drawer tidak boleh memulai ulang Termux atau mengubah status koneksi.
- Setelah navigasi bawah dihapus, kolom chat tetap harus menempel di atas keyboard tanpa ruang kosong, dan tidak tertutup tombol navigasi Android saat keyboard tertutup.

## Aturan untuk semua bagian
- Jangan ubah atau hapus fitur lain.
- Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`.
- Jika ada file gambar yang tidak kamu terima, beri tahu saya, jangan buat penggantinya.
- Versi baru: **versionCode 7, versionName "1.6"**.
- Pastikan `assembleDebug` berhasil.
- Di akhir, sebutkan file yang diubah dan bagian yang tidak bisa kamu kerjakan.
