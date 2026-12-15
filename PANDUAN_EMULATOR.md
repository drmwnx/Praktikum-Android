# Memasang MoneyTrack ke Emulator Android Studio

## 1. Siapkan emulator (sekali saja)

1. Buka Android Studio ▸ **Device Manager** ▸ **Create Virtual Device**.
2. Pilih **Pixel 7** (atau HP lain) ▸ **Next**.
3. Unduh dan pilih system image **API 34** atau **API 35** ▸ **Finish**.

## 2. Cara A: dari Android Studio

1. **File ▸ Open**, pilih folder `PRAKTIKUM 4`.
2. Tunggu **Gradle Sync** selesai (butuh internet).
3. Di toolbar atas pilih konfigurasi **app** dan emulator Anda.
4. Tekan tombol **Run ▶** (Shift+F10).

## 3. Cara B: sekali klik (Windows)

Klik dua kali **`pasang_ke_emulator.bat`**. Skrip akan menyalakan emulator (bila belum menyala),
membangun aplikasi, memasangnya, lalu membukanya.

## 4. Cara C: seret file APK

1. Android Studio ▸ **Build ▸ Build App Bundle(s) / APK(s) ▸ Build APK(s)**.
2. Ambil `app/build/outputs/apk/debug/app-debug.apk`.
3. Seret file itu ke jendela emulator.

## Jika gagal

| Masalah | Solusi |
|---|---|
| `Unsupported class file major version` atau error Java | **Settings ▸ Build Tools ▸ Gradle ▸ Gradle JDK**, pilih JDK 17 atau 21 |
| `SDK location not found` | Buka proyek sekali di Android Studio agar `local.properties` dibuat |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Hapus aplikasi MoneyTrack lama di emulator, lalu pasang lagi (data lama ikut terhapus) |
| `INSTALL_FAILED_INSUFFICIENT_STORAGE` | **Device Manager ▸ ⋮ ▸ Wipe Data** (semua data emulator terhapus) |

## Coba biometrik di emulator

Di emulator: **Settings ▸ Security** ▸ daftarkan sidik jari. Saat diminta menyentuh sensor, buka
tombol **⋯ (Extended controls) ▸ Fingerprint ▸ Touch Sensor**.
