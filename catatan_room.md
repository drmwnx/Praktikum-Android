# Catatan Room — Telaah kode database (Tugas 3)

Padanan Tugas 3 versi Flutter (telaah `app_database.g.dart` milik Drift). Pada versi Android,
Room membuat kode serupa lewat KSP (`AppDatabase_Impl`, `AppProfileDao_Impl`).

## 1. Apa perbedaan `AppProfile` (entity) dengan operasi tulis lewat DAO?

| | `AppProfile` | Query/`@Insert` di DAO |
|---|---|---|
| Fungsi | Merepresentasikan **satu baris** tabel `app_profiles` | Menyatakan **apa yang dilakukan** ke tabel |
| Dipakai oleh | hasil `getAll()` / `watchAll()` | `insert(profile)`, `@Query("DELETE ...")`, `@Query("UPDATE ...")` |
| Sifat | `data class` immutable: `copy`, `equals`, `hashCode` | Fungsi `suspend` / `Flow` |

Drift memakai `AppProfilesCompanion` dengan `Value<T>` untuk insert/update sebagian. Room tidak
punya padanan langsung: insert memakai satu objek entity lengkap, sedangkan update sebagian
ditulis sebagai `@Query("UPDATE app_profiles SET pin_hash = :hash WHERE id = :id")`.

## 2. Kapan nilai default dan `null` dipakai di entity?

- Kolom **wajib** (`id`, `displayName`, `createdAt`) bertipe non-null tanpa default → harus diisi
  saat membuat objek.
- Kolom **opsional** (`pinHash`, `pinSalt`) bertipe `String?` dengan default `null` → boleh
  tidak diisi, tersimpan sebagai NULL.
- `currencyCode` pada `Workspace` punya default Kotlin `"IDR"`, jadi boleh dihilangkan saat
  membuat objek.
- Beda dengan Drift: `null` pada Room selalu berarti NULL di database; tidak ada pembeda
  "tidak diisi" (`Value.absent()`) dan "isi NULL" (`Value(null)`).

## 3. Mengapa file hasil generate tidak boleh diedit manual?

- Kelas `*_Impl` dibuat ulang oleh KSP setiap build (letaknya di `app/build/generated/ksp/`),
  sehingga edit manual **hilang** dan folder `build/` tidak ikut di-commit (lihat `.gitignore`).
- Isinya harus selalu sinkron dengan skema di `@Entity`, `@Dao`, dan `@Database`. Kalau diedit
  tangan, kode bisa tidak cocok dengan tabel sebenarnya dan bug sulit dilacak.
- Perubahan yang benar dilakukan di **sumber**: file di `core/database/tables/*` atau
  `AppDatabase.kt`, lalu build ulang. Jika skema berubah, naikkan `version` dan tambahkan `Migration`.
