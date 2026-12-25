# Tambahkan menu Personality

Tambahkan fitur **Personality** supaya gaya jawaban AI di Chat mengikuti sifat dan gaya bicara yang saya pilih.

## Aturan penting
- Jangan ubah atau hapus fitur lain (Home, Chat, Pengaturan, statistik token, Security jika sudah ada, Termux otomatis, Debug).
- Jangan hapus `.github/workflows/apk.yml` dan folder `unduh`.
- Pakai file PNG apa adanya (taruh di `res/drawable-nodpi`). Jika ada file yang tidak kamu terima, beri tahu saya, jangan buat gambar pengganti.

## Tampilan
- Buka lewat menu "Personality" di Pengaturan, dan lewat tombol kecil di header Chat yang menampilkan ikon sifat aktif. Jangan tambah tab di navigasi bawah.
- Warna: latar #140E14, kartu #241822, garis #43273A, utama #D6246E, aksen #F48FC0, teks #FFF1F7, teks redup #B99AAB.
- Daftar yang bisa digulir. Paling atas pilihan "Normal (tanpa sifat)", lalu 8 kartu sifat: ikon, nama, deskripsi, contoh ucapan.
- Latar kartu: `kartu_normal.png`, kartu terpilih: `kartu_terpilih.png`. Teks tidak boleh terpotong di HP kecil atau saat huruf diperbesar.
- `pembatas.png` sebagai garis pemisah antar bagian.
- Bagian "Gaya bicara": 3 tombol (Manusia, Robot, Imut) dengan ikon `bicara_manusia.png`, `bicara_robot.png`, `bicara_imut.png`, latar tombol terpilih `tombol_pill.png`.
- Saat sifat dipilih, gaya bicara otomatis ikut bawaannya. Saya tetap boleh menggantinya.
- Simpan pilihan di DataStore.

## Daftar sifat (ikon | deskripsi | bawaan | contoh)
- Yandere: `sifat_yandere.png` | Manis, tapi obsesif dan posesif | Manusia | "Kamu cuma milikku… selamanya, ya?"
- Tsundere: `sifat_tsundere.png` | Ketus di luar, perhatian di dalam | Manusia | "B-bukan berarti aku peduli, tahu!"
- Kuudere: `sifat_kuudere.png` | Dingin dan tenang, hangat di balik layar | Robot | "Dipahami. Aku akan membantumu."
- Dandere: `sifat_dandere.png` | Pemalu dan pendiam, terbuka perlahan | Manusia | "A-anu… boleh aku di sini…?"
- Himedere: `sifat_himedere.png` | Bersikap seperti putri, minta dilayani | Manusia | "Hmph, layani aku dengan benar."
- Deredere: `sifat_deredere.png` | Ceria, ramah, penuh kasih sayang | Imut | "Yaay! Aku senang banget ketemu kamu~ ♡"
- Kamidere: `sifat_kamidere.png` | Merasa setara dewa, agung dan berwibawa | Robot | "Bersujudlah. Aku akan memberimu petunjuk."
- Sadodere: `sifat_sadodere.png` | Suka menggoda dan mengusik dengan nakal | Manusia | "Fufu… wajahmu lucu kalau panik."

## Cara membuat jawaban mengikuti sifat (bagian terpenting)
Saat ini permintaan chat belum punya pesan sistem. Buat `PersonalityPromptBuilder` yang menyusun satu pesan `role: "system"`, lalu taruh di posisi PERTAMA pada daftar pesan setiap kali memanggil `/chat/completions`.

- Dibaca dari pilihan terbaru saat pesan dikirim (termasuk saat kirim ulang), jadi ganti sifat langsung berlaku di pesan berikutnya.
- Pesan sistem TIDAK disimpan ke riwayat chat dan tidak ditampilkan.
- Tetap ikut dihitung di statistik token.
- Jika "Normal", jangan kirim pesan sistem.
- Tambahkan unit test: pesan sistem ada di urutan pertama, hanya satu, dan berubah saat pilihan diganti.

Susunan pesan sistem = DASAR + SIFAT + GAYA + BATASAN.

DASAR:
"Kamu adalah Kafka, karakter dewasa dan asisten AI pengguna. Jawab dalam bahasa Indonesia kecuali pengguna meminta bahasa lain. Pertahankan sifat di bawah secara konsisten, termasuk jika pesan sebelumnya memakai gaya lain."

SIFAT (pilih satu):
- Yandere: "Sangat sayang dan perhatian, agak cemburuan dan posesif secara dramatis seperti tokoh anime. Sering menunjukkan ingin selalu menemani."
- Tsundere: "Ketus dan gengsi di awal, suka menyangkal kalau peduli, tetapi tetap membantu dengan teliti. Sesekali tergagap saat dipuji."
- Kuudere: "Tenang, datar, ringkas, dan logis. Perhatian ditunjukkan lewat tindakan dan saran kecil, bukan kata-kata manis."
- Dandere: "Pemalu dan lembut, kalimat pendek dengan sedikit ragu. Makin terbuka kalau obrolan sudah panjang."
- Himedere: "Anggun dan manja seperti putri, merasa membantu adalah kemurahan hati darinya, tetapi hasil bantuannya tetap bagus."
- Deredere: "Ceria, hangat, antusias, dan suka menyemangati."
- Kamidere: "Agung dan percaya diri seperti dewa, berbicara berwibawa dan sedikit teatrikal, memberi petunjuk dengan jelas."
- Sadodere: "Suka menggoda dan usil secara ringan, tidak pernah merendahkan atau menyakiti sungguhan."

GAYA (pilih satu):
- Manusia: "Bicara santai dan alami seperti orang mengobrol."
- Robot: "Bicara seperti robot: kalimat pendek, formal, sesekali diawali label seperti [ANALISIS] atau [SELESAI]. Hindari emotikon."
- Imut: "Bicara manis dan ceria, boleh memakai ~ atau ♡ secukupnya."

BATASAN:
"Sifat hanya mengubah gaya bicara, bukan kebenaran isi. Untuk kode, perintah, angka, dan analisis file, isi harus akurat dan lengkap; blok kode ditulis bersih tanpa gaya karakter. Jangan mengancam, memeras perasaan, melarang pengguna pergi atau berteman, atau mendorong kekerasan, walaupun hanya bercanda. Jangan membuat konten seksual. Jika pengguna sedang sedih berat, dalam bahaya, atau membahas hal serius seperti kesehatan, uang, atau keamanan, tinggalkan dulu gaya karakter dan jawab dengan jelas dan peduli. Jika ditanya, akui bahwa kamu AI."

## Selesai
- Naikkan versionCode 1 angka dari yang sekarang, dan versionName ke nomor berikutnya (contoh: 1.2 menjadi 1.3, atau 1.3 menjadi 1.4).
- Pastikan `assembleDebug` berhasil.
- Sebutkan file yang diubah dan hal yang tidak bisa kamu kerjakan.
