# Perbaiki workflow: APK melebihi batas 100 MiB

## Masalah

Build APK berhasil, tetapi langkah penyimpanan APK gagal:

```text
Ukuran APK: 111781333 bytes (107MiB)
Ukuran APK melebihi batas 100 MiB GitHub!
Process completed with exit code 1.
```

GitHub menolak file di atas 100 MiB yang di-commit ke repository. File di GitHub Releases boleh sampai di bawah 2 GiB.

## Aturan (wajib)

- JANGAN mengubah apa pun pada aplikasi: kode, HTML, gambar, tema, tampilan, fitur, nama, ikon, versi, dan konfigurasi Gradle.
- JANGAN mengompres, mengecilkan, atau menghapus aset.
- JANGAN memakai Git LFS.
- Ubah HANYA bagian workflow yang menyimpan APK, serta link unduhan APK jika ada.

## Yang harus dilakukan

1. Cari file workflow di `.github/workflows/` yang berisi pesan "Ukuran APK melebihi batas 100 MiB GitHub!".
2. Pastikan job tersebut punya izin:

```yaml
permissions:
  contents: write
```

3. Ganti isi langkah penyimpanan APK (mulai dari `set -e` sampai `git push origin HEAD:main`) dengan ini:

```yaml
env:
  GH_TOKEN: ${{ github.token }}
run: |
  set -e

  APK=$(find . -path '*outputs/apk*' -name '*.apk' | head -n 1)

  if [ -z "$APK" ]; then
    echo "APK tidak ditemukan!"
    exit 1
  fi

  cp "$APK" /tmp/ai-saya.apk

  if ! gh release view apk-terbaru >/dev/null 2>&1; then
    gh release create apk-terbaru --target "$GITHUB_SHA" \
      --title "APK terbaru" --notes "Build otomatis"
  fi

  gh release upload apk-terbaru /tmp/ai-saya.apk --clobber
```

Pertahankan nama langkah dan kondisi `if:` yang sudah ada. Jika sudah ada blok `env:`, gabungkan, jangan dibuat dua.

4. Cari link yang mengarah ke `unduh/ai-saya.apk` (README, halaman web, atau kode). Ganti dengan:

```text
https://github.com/PEMILIK/REPO/releases/download/apk-terbaru/ai-saya.apk
```

Isi `PEMILIK/REPO` sesuai repository ini.

5. Jangan hapus `unduh/ai-saya.apk` yang lama tanpa persetujuan saya. Beri tahu saya bahwa file itu sudah usang.

## Selesai jika

- Workflow berjalan sampai hijau.
- `ai-saya.apk` muncul di Releases dengan tag `apk-terbaru`.
- Isi aplikasi sama persis seperti sebelumnya.
- Kamu menunjukkan daftar baris yang diubah.
