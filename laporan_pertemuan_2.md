# Laporan Praktikum MoneyTrack — Pertemuan 2

**Nama:** Novita Andriani
**NIM:** 2508010742
**Tanggal:** ______________________

## 1. Screenshot

Simpan gambar ke folder `screenshots/` dengan nama berikut.

| Welcome | Buat Profil | Buat PIN | Buat Workspace |
|---|---|---|---|
| ![](screenshots/welcome.png) | ![](screenshots/create_profile.png) | ![](screenshots/pin_setup.png) | ![](screenshots/create_workspace.png) |

| PIN Unlock | Home + switcher | Profil + biometrik |
|---|---|---|
| ![](screenshots/pin_unlock.png) | ![](screenshots/home_switcher.png) | ![](screenshots/profile.png) |

## 2. Bukti PIN tidak tersimpan sebagai teks biasa

Android Studio ▸ **App Inspection ▸ Database Inspector** ▸ `moneytrack.sqlite` ▸ `app_profiles`.

![](screenshots/pin_hash.png)

## 3. Mengapa salt unik per user penting, padahal PIN-nya sama?

PIN hanya enam digit, sehingga kemungkinannya terbatas dan banyak orang bisa memilih angka yang
sama, misalnya 123456. Jika PIN langsung di-hash tanpa salt, dua pengguna dengan PIN sama akan
menghasilkan hash yang sama persis. Orang yang mendapat isi database langsung tahu akun mana yang
memakai PIN serupa, dan sekali satu PIN tertebak, semua akun dengan hash itu ikut terbuka.
Penyerang juga bisa menyiapkan tabel berisi hash semua PIN (rainbow table) satu kali lalu
memakainya untuk seluruh data. Salt adalah nilai acak yang berbeda untuk tiap profil dan digabung
dengan PIN sebelum di-hash. Hasilnya, PIN yang sama menghasilkan hash yang berbeda, tabel siap
pakai tidak berguna, dan setiap akun harus diserang satu per satu. Salt tidak perlu dirahasiakan,
tetapi ia tidak membuat PIN enam digit menjadi kuat. Untuk aplikasi produksi tetap diperlukan
fungsi hash yang lambat seperti PBKDF2, bcrypt, atau Argon2 serta pembatasan jumlah percobaan.

## 4. Checklist

- [ ] Data versi 1 tetap ada setelah upgrade ke versi 2
- [ ] Instalasi baru → Welcome
- [ ] Buat profil + PIN → Buat Workspace → Home
- [ ] Buka ulang aplikasi → PIN Unlock
- [ ] PIN salah → pesan error; 5 kali salah → terkunci 30 detik
- [ ] Tambah dan ganti workspace
- [ ] Keluar → Welcome, lalu bisa masuk lagi dengan profil lama
- [ ] Biometrik bisa dinyalakan dan dimatikan
