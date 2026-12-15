package com.moneytrack.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.moneytrack.core.database.tables.Account
import com.moneytrack.core.database.tables.AccountDao
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.database.tables.AppProfileDao
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.CategoryDao
import com.moneytrack.core.database.tables.Tag
import com.moneytrack.core.database.tables.TagDao
import com.moneytrack.core.database.tables.Workspace
import com.moneytrack.core.database.tables.WorkspaceDao
import com.moneytrack.core.database.tables.WorkspaceMember
import com.moneytrack.core.database.tables.WorkspaceMemberDao

/**
 * Database utama MoneyTrack.
 *
 * Semua akses database HARUS lewat instance AppDatabase ini
 * (diambil dari [DatabaseProvider]).
 *
 * Strategi migrasi: setiap kali tabel berubah, naikkan `version` dan tambahkan
 * `Migration` di [build]. Jangan pernah menghapus data user saat upgrade.
 */
@Database(
    entities = [
        AppProfile::class, Workspace::class, WorkspaceMember::class,
        Account::class, Category::class, Tag::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appProfileDao(): AppProfileDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun workspaceMemberDao(): WorkspaceMemberDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao

    companion object {
        const val NAME = "moneytrack.sqlite"

        /** v1 → v2: tambah tabel `workspace_members` tanpa menyentuh data lama. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workspace_members` (" +
                        "`workspace_id` TEXT NOT NULL, `profile_id` TEXT NOT NULL, " +
                        "`role` TEXT NOT NULL, `status` TEXT NOT NULL DEFAULT 'active', " +
                        "`joined_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`workspace_id`, `profile_id`))"
                )
            }
        }

        /**
         * v2 → v3 (Pertemuan 3): tambah tabel `accounts`, `categories`, `tags`.
         *
         * Workspace lama (dibuat di Pertemuan 2) belum punya kategori. Kategori
         * sistem untuk mereka dibuat secara LAZY lewat `ensureCategoriesSeeded`
         * saat daftar kategori pertama kali dibuka. Workspace baru di-seed
         * EAGER di `WorkspaceRepository.createWorkspace`.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `accounts` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, `opening_balance` INTEGER NOT NULL, " +
                        "`is_active` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_workspace_id` ON `accounts` (`workspace_id`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, `icon` TEXT, `color` INTEGER, " +
                        "`is_system` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_workspace_id` ON `categories` (`workspace_id`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tags` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`color` INTEGER, `created_at` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tags_workspace_id` ON `tags` (`workspace_id`)")
            }
        }

        /**
         * v3 → v4 (Tugas 2 Pertemuan 3): kolom `sort_order` di `categories`
         * untuk urutan drag & drop. Padanan `m.addColumn(categories, categories.sortOrder)`.
         * Semua baris lama otomatis bernilai 0 (default).
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `sort_order` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Membuka SQLite dari file di direktori privat aplikasi. */
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        // Selalu pastikan foreign_key menyala (juga saat DB sudah ada)
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                })
                .build()

        /** Untuk testing dengan database in-memory (setara AppDatabase.forTesting). */
        fun forTesting(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java).build()
    }
}
