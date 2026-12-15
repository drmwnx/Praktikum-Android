# Laporan Praktikum MoneyTrack — Pertemuan 3

**Nama:** Darmawan
**NPM:** 2410010554
**Kelas:** 5E
**Tanggal:** ______________________

## 1. Screenshot

Simpan gambar ke folder `screenshots/` dengan nama berikut.

| Daftar Akun (+ total saldo) | Form Akun | Daftar Kategori (Pengeluaran) | Daftar Kategori (Pemasukan) |
|---|---|---|---|
| ![](screenshots/account_list.png) | ![](screenshots/account_form.png) | ![](screenshots/category_expense.png) | ![](screenshots/category_income.png) |

| Form Kategori | Kelola Tag |
|---|---|
| ![](screenshots/category_form.png) | ![](screenshots/tag_management.png) |

## 2. Bukti formatter Rupiah bekerja bertahap

Ketik di kolom **Saldo Awal** pada form akun, ambil screenshot tiap tahap.

| Ketik `1` | Ketik `12` | Ketik `1200` | Ketik `12000` |
|---|---|---|---|
| ![](screenshots/rupiah_1.png) | ![](screenshots/rupiah_12.png) | ![](screenshots/rupiah_1200.png) | ![](screenshots/rupiah_12000.png) |

## 3. Mengapa kategori sistem (`is_system = true`) tidak boleh dihapus?

Kategori sistem seperti Makan & Minum, Transportasi, dan Gaji adalah acuan yang dijamin selalu ada
di setiap workspace. Fitur lain bergantung pada kategori itu: transaksi di Pertemuan 4 akan
menyimpan `category_id`, anggaran memakai kategori pengeluaran, dan laporan di Pertemuan 7
mengelompokkan angka per kategori. Kalau kategori sistem boleh dihapus, transaksi lama kehilangan
induknya (orphan). Akibatnya laporan bisa memunculkan baris "tanpa kategori", total per kategori
tidak lagi sama dengan total seluruh transaksi, dan grafik pengeluaran terlihat salah padahal
datanya ada.

Kategori sistem juga menjaga konsistensi antar workspace dan antar waktu. Dua keluarga yang
sama-sama memakai kategori "Makan & Minum" bisa dibandingkan, dan laporan bulan lalu tetap bisa
dibaca bulan ini. Pengguna tetap punya kebebasan lewat kategori buatan sendiri (`is_system =
false`) yang boleh diubah dan dihapus, serta urutan tampil yang bisa diatur. Aturan ini dijaga
di dua lapis: tombol edit dinonaktifkan di UI, dan `CategoryRepository` melempar
`CategoryException` kalau ada yang mencoba mengubah atau menghapusnya. Lapisan kedua penting
karena UI saja bisa dilewati oleh kode lain.

## 4. Tugas 2 — Urutan kategori (drag & drop)

- Migrasi `3 → 4`: `ALTER TABLE categories ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0`
- Urutan tampil: `ORDER BY sort_order, name`; kategori baru otomatis ditaruh paling bawah
- Seret gagang ≡ di daftar kategori; saat dilepas, urutan disimpan dalam satu transaksi

## 5. Checklist

- [ ] Instalasi baru → 13 kategori muncul (8 pengeluaran, 5 pemasukan)
- [ ] Workspace lama (dari Pertemuan 2) → kategori muncul setelah daftar dibuka
- [ ] Tambah akun Tunai saldo 0
- [ ] Tambah akun Bank saldo Rp 5.000.000 → muncul di daftar dan total saldo benar
- [ ] Edit akun, ubah nama → nama berubah
- [ ] Arsipkan akun → hilang dari daftar (data tetap ada di DB, `is_active = 0`)
- [ ] Tambah kategori custom → muncul di daftar
- [ ] Kategori sistem tidak bisa diedit (tidak bisa diklik)
- [ ] Kategori sistem tidak bisa dihapus (ditolak repository)
- [ ] Tambah, ubah, dan hapus tag
- [ ] Format Rupiah live saat mengetik
- [ ] Urutan kategori hasil drag & drop tetap setelah aplikasi ditutup dan dibuka lagi
- [ ] `./gradlew testDebugUnitTest` lulus
