# MoneyTrack — Pertemuan 3: Akun & Kategori (Fondasi Data Keuangan)

Dikerjakan **bertahap** supaya mudah dicek dan dibuild per tahap.

| Tahap | Langkah modul | Isi | Status |
|---|---|---|---|
| 1 | 1–4 | Migrasi v2 → v3 (`accounts`, `categories`, `tags`), seed 13 kategori, format Rupiah, enum & util domain, `BalanceCalculator` + unit test | ✅ selesai |
| 2 | 5–6 | Repository (akun, kategori, tag) + layar Akun (daftar, form, arsip) + navigasi | ✅ selesai |
| 3 | 7–9 + Tugas | Layar Kategori & Tag, menu Kategori/Tag di Profil, checklist, laporan, Tugas 2 (reorder), Tugas 3 (icon picker) | ✅ selesai |

## Tahap 1 — yang ditambahkan

| Langkah | Isi | File utama |
|---|---|---|
| 1 | Tabel baru + migrasi `MIGRATION_2_3` (data lama aman) | `tables/Accounts.kt`, `Categories.kt`, `Tags.kt`, `AppDatabase.kt` |
| 2 | Seed 13 kategori bawaan, dipanggil **di dalam transaksi** `createWorkspace`; `ensureCategoriesSeeded` untuk workspace lama (lazy) | `Seed.kt`, `WorkspaceRepository.kt` |
| 3 | Format Rupiah, formatter isian, `AccountType`, `CategoryKind`, `CategoryIcons`, `CategoryColors` | `core/utils/*`, `features/*/domain/*` |
| 4 | `TransactionEntry` + `BalanceCalculator` (pure Kotlin) | `features/transactions/domain`, `features/accounts/domain` |

Unit test (jalan di JVM, tanpa emulator): `BalanceCalculatorTest`, `CurrencyFormatterTest`, `SeedTest`
— klik kanan file test ▸ **Run**, atau `./gradlew testDebugUnitTest`.

## Tahap 2 — yang ditambahkan

| Langkah | Isi | File utama |
|---|---|---|
| 5 | Repository akun, kategori (lazy seed + aturan kategori sistem), tag | `features/accounts/data/AccountRepository.kt`, `features/categories/data/CategoryRepository.kt`, `TagRepository.kt` |
| 6 | Layar Akun: daftar + kartu total saldo, form tambah/edit (live format Rupiah), arsip (soft delete) | `features/accounts/presentation/*`, `shared/presentation/EmptyState.kt` |
| 6.5 | Route `accounts`, `accounts/new`, `accounts/{id}/edit` + menu **Akun Keuangan** di Profil | `app/router/AppRouter.kt`, `ProfileScreen.kt`, `MoneyTrackApp.kt` |

Uji repository (butuh emulator/HP, database in-memory): `app/src/androidTest/.../RepositoryTest.kt`
→ klik kanan ▸ **Run**, atau `./gradlew connectedDebugAndroidTest`.

### Padanan versi Flutter (tambahan tahap 2)

| Flutter | Android native |
|---|---|
| `accountsProvider` (`StreamProvider`) | `AccountViewModel.watchActive()` → `collectAsStateWithLifecycle()` |
| Drift `watch()` | Room `Flow<List<...>>` |
| `GoRoute` di luar shell | `composable(...)` di `NavHost`; bottom bar disembunyikan di layar push |
| `showDialog` konfirmasi arsip | `AlertDialog` |
| `Wrap` + `ChoiceChip` | `FlowRow` + `FilterChip` |

### Perbedaan kecil dari modul (disengaja)

- Validasi nama (1–64 karakter, tipe akun valid, saldo tidak negatif) ada di repository karena Room tidak punya `withLength`; form membatasi 32 karakter seperti modul.
- `CategoryRepository` ditambah `findById` (modul sendiri menyarankannya di komentar `_loadExisting`) supaya form edit tidak perlu memuat seluruh daftar.
- Total saldo di daftar akun dihitung lewat `BalanceCalculator.computeTotal` (entries masih kosong) — di Pertemuan 4 tinggal diisi transaksi.
- Menu Profil baru berisi **Akun Keuangan**; menu Kategori & Tag ditambahkan di tahap 3 bersama layarnya.

## Tahap 3 — yang ditambahkan

| Langkah | Isi | File utama |
|---|---|---|
| 7 | Daftar kategori 2 tab (Pengeluaran / Pemasukan), form kategori (warna + ikon), kelola tag | `features/categories/presentation/*` |
| 8 | Menu **Kategori** dan **Tag** di Profil + route baru | `ProfileScreen.kt`, `AppRouter.kt` |
| 9 | Checklist & laporan | `laporan_pertemuan_3.md` |
| Tugas 2 | `sort_order` (migrasi `3 → 4`), drag & drop lewat gagang ≡, urutan disimpan sekali per drop | `Categories.kt`, `AppDatabase.kt`, `CategoryListScreen.kt` |
| Tugas 3 (bonus) | Pemilih ikon: bottom sheet berisi grid ikon + pencarian, pratinjau tetap di form | `IconPickerSheet.kt`, `CategoryFormScreen.kt` |

Database sekarang **versi 4** (`MIGRATION_3_4`). Data lama tetap aman, tidak perlu hapus app data.

### Padanan versi Flutter (tambahan tahap 3)

| Flutter | Android native |
|---|---|
| `TabBar` + `TabBarView` | `TabRow` + satu daftar yang berganti isi (tanpa swipe, supaya tidak bentrok dengan drag) |
| `ReorderableListView` | `LazyColumn` + `detectDragGestures` di gagang ≡ |
| `m.addColumn(categories, categories.sortOrder)` | `Migration(3, 4)` dengan `ALTER TABLE ... ADD COLUMN` |
| `db.batch(...)` | `db.withTransaction { ... }` |
| `showModalBottomSheet` | `ModalBottomSheet` |

### Perbedaan kecil dari modul (disengaja)

- Form kategori punya tombol **hapus** (ikon tempat sampah) untuk kategori buatan sendiri, dengan dialog konfirmasi; kategori sistem tidak bisa dibuka.
- Hapus tag meminta konfirmasi dulu.
- Kategori baru mendapat `sort_order = urutan terakhir + 1`, supaya tidak melompat ke paling atas setelah urutan diatur.
- Seluruh kategori (termasuk yang sistem) boleh dipindah urutannya; yang dikunci hanya nama, ikon, warna, dan penghapusan.

### Padanan versi Flutter (tambahan Pertemuan 3)

| Flutter | Android native |
|---|---|
| Drift `m.createTable(...)` di `onUpgrade` | Room `Migration(2, 3)` dengan SQL `CREATE TABLE` |
| `TextInputFormatter` | `RupiahInputFormatter.format()` dipanggil di `onValueChange` |
| `IconData` / `Color` | `ImageVector` / `Color` (disimpan sebagai nama ikon & ARGB `Int`) |
| `flutter test test/domain/...` | `app/src/test/.../BalanceCalculatorTest.kt` |

### Perbedaan kecil dari modul (disengaja)

- Nominal pakai `Long`, bukan `Int`: `Int` Kotlin hanya 32-bit (maks ± Rp 2,1 miliar), sedangkan `int` Dart 64-bit.
- Room tidak punya `withLength(...)` / `withDefault(...)`: batas panjang nama divalidasi di repository, default `true`/`0` lewat nilai default Kotlin.
- Migrasi Room otomatis menjaga data lama, jadi **tidak perlu** menghapus app data seperti di modul Flutter.
- Formatter Rupiah dibatasi 15 digit supaya tidak melewati batas `Long`.

---

# MoneyTrack — Pertemuan 2: Profil, Workspace & Keamanan

Cara memasang ke emulator: lihat [PANDUAN_EMULATOR.md](PANDUAN_EMULATOR.md).

## Yang ditambahkan di Pertemuan 2

| Langkah | Isi | File utama |
|---|---|---|
| 1 | Migrasi database v1 → v2 (`workspace_members`) | `AppDatabase.kt`, `WorkspaceMembers.kt` |
| 2 | Hash PIN + salt, penyimpanan terenkripsi, biometrik | `core/security/*` |
| 3 | Repository profil & workspace (transaksi atomik) | `features/*/data/*` |
| 4 | Auth state + auth gate | `AuthState.kt`, `AuthViewModel.kt`, `MoneyTrackApp.kt` |
| 5 | Welcome → Buat Profil → PIN → PIN Unlock | `features/onboarding/*` |
| 6 | Buat & ganti workspace, **Tambah Workspace** (Tugas 2) | `features/workspace/*` |
| 7 | Layar Profil: biometrik, kunci, keluar | `ProfileScreen.kt` |
| 8 | Unit test PIN | `app/src/test/.../PinHasherTest.kt` |

### Padanan versi Flutter

| Flutter | Android native |
|---|---|
| `flutter_secure_storage` | `SecureStorage` (AES-GCM + Android Keystore) |
| `local_auth` | `androidx.biometric` (diaktifkan di Android 9+) |
| Riverpod `AsyncNotifier` | `AuthViewModel` + `StateFlow` |
| GoRouter `redirect` | `when (state)` di `MoneyTrackApp` |
| `flutter test` | Klik kanan `PinHasherTest` ▸ Run |

---

# Catatan Pertemuan 1

Aplikasi manajemen keuangan pribadi & keluarga, **Android native (Kotlin + Jetpack Compose + Room)**.
Berisi hasil pengerjaan **Modul Praktikum MoneyTrack Pertemuan 1**
(Langkah 1–8 + Tugas Rumah 1, 2, 3). Struktur proyek mengikuti SmartParkingMall.

## Cara menjalankan

1. Buka folder `PRAKTIKUM` dengan **Android Studio** (File ▸ Open).
2. Tunggu **Gradle Sync** selesai (butuh internet untuk mengunduh dependency).
3. Pilih emulator / HP, lalu **Run ▸ app** → aplikasi utama dengan 5 tab.

Tidak perlu `setup.bat` / `setup.sh` / `build_runner` lagi — kode hasil generate Room dibuat
otomatis oleh KSP saat build.

## Smoke test database (Langkah 6)

Smoke test punya entry point sendiri (`SmokeTestActivity`), pengganti `lib/main_smoke.dart` versi Flutter:

- Setelah aplikasi terpasang, buka ikon **MoneyTrack Smoke Test** di launcher, atau
- Android Studio: **Run ▸ Edit Configurations ▸ app ▸ Launch Options ▸ Launch: Specified Activity ▸ `com.moneytrack.SmokeTestActivity`**.

Tekan **Jalankan Test** → harus muncul `✓ SEMUA TEST PASSED`.
Aplikasi utama (`MainActivity`) sekarang dimulai dari onboarding / PIN.

## Yang dikerjakan

| Langkah | Isi | File utama |
|---|---|---|
| 1–2 | Proyek, dependency, struktur folder Clean Architecture | `app/build.gradle.kts`, `com/moneytrack/**` |
| 3 | Design token & theme (Material 3) | `app/theme/*` |
| 4 | Navigation Compose + bottom bar 5 tab | `app/router/AppRouter.kt`, `app/MoneyTrackApp.kt`, `MainActivity.kt` |
| 5 | Room: tabel `app_profiles` & `workspaces` | `core/database/AppDatabase.kt`, `core/database/tables/*` |
| 6 | `DatabaseProvider` + smoke test screen | `DatabaseProvider.kt`, `DbSmokeTestScreen.kt`, `SmokeTestActivity.kt` |
| 7 | Data seed kategori (rencana, aktif di Pertemuan 3) | `core/database/Seed.kt` |
| 8 | Test UI 5 tab | `app/src/androidTest/.../AppShellTest.kt` |
| Tugas 1 | Laporan | `laporan_pertemuan_1.md` |
| Tugas 2 | Tema gelap, otomatis mengikuti perangkat | `AppTheme.kt` |
| Tugas 3 | Telaah kode Room | `catatan_room.md` |

## Padanan dari versi Flutter

| Flutter / Dart | Android native |
|---|---|
| `flutter_riverpod` (`ProviderScope`, `appDatabaseProvider`) | `DatabaseProvider` (singleton) |
| `go_router` `StatefulShellRoute` | Navigation Compose `NavHost` + `saveState/restoreState` |
| `drift` + `build_runner` | Room + KSP |
| `ThemeData` / `ColorScheme.fromSeed` | `MaterialTheme` + `lightColorScheme/darkColorScheme` dari `AppColors` |
| `flutter test` (widget test) | Compose UI test (`androidTest`) |

## Perbedaan kecil dari versi Flutter (disengaja)

- `DateTime` disimpan sebagai epoch milidetik (`Long`).
- Room tidak punya `withLength(...)` (batas 1–64 karakter) maupun `withDefault`; batas panjang
  harus divalidasi di lapisan atas, default `IDR` diberikan lewat nilai default Kotlin.
- Tinggi bottom bar memakai default Material 3 (80dp), tidak dipaksa 64dp, supaya aman dengan
  navigation bar sistem pada tampilan edge-to-edge.
- Folder `features/**`, `core/**`, `shared/**` dipertahankan apa adanya (berisi `.gitkeep`).

## Tugas yang perlu Anda lengkapi sendiri

Setelah aplikasi jalan, simpan screenshot ke folder `screenshots/` dengan nama `5_tab.png`,
`5_tab_dark.png`, dan `smoke_test_passed.png` (sudah dirujuk di `laporan_pertemuan_1.md`),
lalu isi tanggal di laporan.
