# Laporan Praktikum MoneyTrack — Pertemuan 1

**Nama:** Novita Andriani
**NIM:** 2508010742
**Tanggal:** ______________________

## 1. Screenshot 5 Tab

Tampilan aplikasi dengan bottom navigation 5 tab (Home, Transaksi, Anggaran, Laporan, Profil).

| Tema terang | Tema gelap (Tugas 2) |
|---|---|
| ![5 tab terang](screenshots/5_tab.png) | ![5 tab gelap](screenshots/5_tab_dark.png) |

## 2. Screenshot Smoke Test PASSED

Dijalankan lewat ikon **MoneyTrack Smoke Test** (`SmokeTestActivity`).

![Smoke test passed](screenshots/smoke_test_passed.png)

## 3. Mengapa Clean Architecture memisahkan domain dari presentation?

Clean Architecture memisahkan domain dari presentation agar aturan bisnis aplikasi tidak
bergantung pada detail teknis seperti framework UI, database, atau tampilan. Domain berisi
entity dan aturan murni Kotlin, misalnya cara menghitung saldo atau validasi transaksi. Karena
tidak meng-import Android maupun Jetpack Compose, kode domain dapat diuji dengan unit test yang
cepat tanpa emulator. Presentation hanya bertugas menampilkan data dan menerima input pengguna,
sehingga UI boleh berubah, misalnya ke desain baru, tanpa menyentuh logika bisnis. Sebaliknya,
sumber data seperti Room dapat diganti tanpa mengubah layar, karena akses data hanya lewat
Repository. Pemisahan ini juga membuat tim bisa bekerja paralel, kode lebih mudah dipelihara,
dan bug lebih mudah dilacak karena setiap lapisan punya satu tanggung jawab. Pada MoneyTrack,
hal ini ditegakkan lewat tiga aturan emas: domain bebas dari Android/Compose, presentation tidak
meng-import Room, dan data tidak mengenal UI.

## 4. Checklist verifikasi

- [ ] Gradle Sync berhasil tanpa error
- [ ] Build (`Build ▸ Make Project`) tanpa error
- [ ] 5 tab muncul dan bisa berpindah
- [ ] Warna primary biru `#2563EB`; ikon tab aktif biru, tidak aktif abu
- [ ] Tombol utama (`Button`) tinggi 52dp
- [ ] Smoke test: SEMUA TEST PASSED
- [ ] Tema gelap aktif saat perangkat/OS di mode gelap
