# Safa Pro Mixer

[![.github/workflows/build-apk.yml](https://github.com/akunffdilzx-star/Safa-pro-m/actions/workflows/build-apk.yml/badge.svg)](https://github.com/akunffdilzx-star/Safa-pro-m/actions/workflows/build-apk.yml)

Aplikasi mixer audio Android berbasis Jetpack Compose & DSP engine dengan konsol 2-channel, playback deck, 31-band graphic equalizer, rack outboard modular, patch bay kabel interaktif, pemutaran latar belakang, serta backup & restore pengaturan JSON.

## Cara Build & Download APK di GitHub

1. Buka tab **Actions** pada repository GitHub ini dan pilih workflow **Build Safa Pro Mixer APK**.
2. Setiap `push` ke repository otomatis membangun APK (atau klik **Run workflow** untuk menjalankan build secara manual).
3. Setelah status build hijau, buka run terbaru lalu unduh file **`SafaProMixer-debug-apk`** pada bagian **Artifacts** di halaman bawah.
4. *(Opsional)* Untuk menghasilkan **Release APK** bertanda tangan, tambahkan GitHub Repository Secrets: `KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD`.
