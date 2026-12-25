# Tambahkan "Agent" (dari Agency Agents) ke Chat

Pengguna ingin memakai file agent Markdown dari proyek Agency Agents di Chat aplikasi ini. Chat tetap memanggil 9Router langsung (tidak lewat OpenCode).

## Sumber agent
- Baca semua file `.md` di subfolder `agents` di dalam folder Hermes yang sudah dipilih (SAF, hanya baca).
- Tiap file punya frontmatter di antara `---` berisi `name` dan `description` (nilainya bisa memakai tanda kutip). Isi setelah frontmatter adalah instruksi agent.
- File tanpa frontmatter: pakai nama file sebagai nama. Lewati file yang lebih besar dari 60 KB dan beri tahu pengguna.

## Tampilan
- Di Chat, tambahkan tombol "Agent" di sebelah tombol "Web". Jangan menambah item di navigasi bawah.
- Tombol membuka lembar bawah: kolom cari, daftar agent (nama dan deskripsi), pilihan "Tanpa agent", dan tombol "Muat ulang".
- Jika folder Hermes belum dipilih atau subfolder `agents` kosong, tampilkan penjelasan dan tombol pilih folder.
- Saat aktif, tombol menampilkan nama agent. Simpan pilihan di DataStore.
- Ikuti warna dan gaya layar Chat yang sudah ada.

## Cara kerja
- Saat agent aktif, masukkan instruksinya ke pesan `system` pada setiap permintaan chat (stream dan non-stream). Gabungkan dengan pesan system lain, jangan menimpa.
- Urutan: instruksi agent, lalu aturan persona (jika aktif), lalu: "Jawab dalam bahasa Indonesia kecuali diminta lain. Di aplikasi ini kamu tidak bisa menjalankan perintah, membuka internet sendiri, atau mengubah file. Jangan mengaku sudah melakukannya. Berikan langkah atau kodenya."
- Persona hanya mengatur gaya bicara, agent mengatur keahlian.
- Fitur Web dan lampiran file tetap berfungsi seperti sekarang.
- Jangan simpan instruksi agent ke riwayat chat.
- Jika file agent yang aktif sudah hilang, kembali ke "Tanpa agent" dan beri tahu pengguna.

## Aturan
Jangan ubah fitur lain. Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`. Naikkan versionCode 1 angka dan pastikan `assembleDebug` berhasil. Sebutkan file yang diubah.
