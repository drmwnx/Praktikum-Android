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
import com.moneytrack.core.database.tables.Bill
import com.moneytrack.core.database.tables.Debt
import com.moneytrack.core.database.tables.DebtPayment
import com.moneytrack.core.database.tables.ObligationDao
import com.moneytrack.core.database.tables.Receivable
import com.moneytrack.core.database.tables.RecurringRule
import com.moneytrack.core.database.tables.Budget
import com.moneytrack.core.database.tables.BudgetCategory
import com.moneytrack.core.database.tables.PlanningDao
import com.moneytrack.core.database.tables.SavingsContribution
import com.moneytrack.core.database.tables.SavingsGoal
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.CategoryDao
import com.moneytrack.core.database.tables.Tag
import com.moneytrack.core.database.tables.TagDao
import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.core.database.tables.TransactionAttachment
import com.moneytrack.core.database.tables.TransactionDao
import com.moneytrack.core.database.tables.TransactionTagLink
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
        Account::class, Category::class, Tag::class,
        Transaction::class, TransactionTagLink::class, TransactionAttachment::class,
        Budget::class, BudgetCategory::class, SavingsGoal::class, SavingsContribution::class,
        Debt::class, Receivable::class, DebtPayment::class, Bill::class, RecurringRule::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appProfileDao(): AppProfileDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun workspaceMemberDao(): WorkspaceMemberDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun transactionDao(): TransactionDao
    abstract fun planningDao(): PlanningDao
    abstract fun obligationDao(): ObligationDao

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

        /** v4 → v5 (Pertemuan 4): tabel transaksi, link tag, lampiran, dan index. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transactions` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `account_id` TEXT NOT NULL, " +
                        "`destination_account_id` TEXT, `category_id` TEXT, " +
                        "`transaction_type` TEXT NOT NULL, `amount` INTEGER NOT NULL, " +
                        "`transaction_date` INTEGER NOT NULL, `description` TEXT, " +
                        "`status` TEXT NOT NULL DEFAULT 'posted', `linked_transaction_id` TEXT, " +
                        "`created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tx_workspace_date` ON `transactions` (`workspace_id`, `transaction_date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tx_account_date` ON `transactions` (`account_id`, `transaction_date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tx_category` ON `transactions` (`category_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tx_linked` ON `transactions` (`linked_transaction_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transaction_tag_links` (" +
                        "`transaction_id` TEXT NOT NULL, `tag_id` TEXT NOT NULL, " +
                        "PRIMARY KEY(`transaction_id`, `tag_id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transaction_attachments` (" +
                        "`id` TEXT NOT NULL, `transaction_id` TEXT NOT NULL, `local_path` TEXT NOT NULL, " +
                        "`mime_type` TEXT, `created_at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        /** v5 → v6 (Pertemuan 5): anggaran dan target tabungan. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budgets` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`period_start` INTEGER NOT NULL, `period_end` INTEGER NOT NULL, " +
                        "`total_limit` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budget_workspace` ON `budgets` (`workspace_id`, `period_start`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `budget_categories` (" +
                        "`budget_id` TEXT NOT NULL, `category_id` TEXT NOT NULL, " +
                        "`limit_amount` INTEGER NOT NULL, PRIMARY KEY(`budget_id`, `category_id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budget_cat_category` ON `budget_categories` (`category_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `savings_goals` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`target_amount` INTEGER NOT NULL, `target_date` INTEGER, " +
                        "`status` TEXT NOT NULL DEFAULT 'active', `created_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_goal_workspace_status` ON `savings_goals` (`workspace_id`, `status`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `savings_contributions` (" +
                        "`id` TEXT NOT NULL, `goal_id` TEXT NOT NULL, `transaction_id` TEXT, " +
                        "`amount` INTEGER NOT NULL, `contribution_date` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_contrib_goal` ON `savings_contributions` (`goal_id`)")
            }
        }

        /** v6 → v7 (Pertemuan 6): utang, piutang, tagihan, transaksi berulang. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("debts", "receivables").forEach { table ->
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `$table` (" +
                            "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `party_name` TEXT NOT NULL, " +
                            "`principal_amount` INTEGER NOT NULL, `due_date` INTEGER, " +
                            "`status` TEXT NOT NULL DEFAULT 'active', `description` TEXT, " +
                            "`created_at` INTEGER NOT NULL, `deleted_at` INTEGER, PRIMARY KEY(`id`))"
                    )
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_debt_workspace_status` ON `debts` (`workspace_id`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_receivable_workspace_status` ON `receivables` (`workspace_id`, `status`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `debt_payments` (" +
                        "`id` TEXT NOT NULL, `debt_id` TEXT, `receivable_id` TEXT, `amount` INTEGER NOT NULL, " +
                        "`payment_date` INTEGER NOT NULL, `account_id` TEXT NOT NULL, `transaction_id` TEXT, " +
                        "`created_at` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_debt_payment_debt` ON `debt_payments` (`debt_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_debt_payment_receivable` ON `debt_payments` (`receivable_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bills` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`amount` INTEGER NOT NULL, `due_date` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL DEFAULT 'unpaid', `paid_transaction_id` TEXT, `notes` TEXT, " +
                        "`created_at` INTEGER NOT NULL, `deleted_at` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_bill_workspace_due` ON `bills` (`workspace_id`, `due_date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_bill_status` ON `bills` (`status`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring_rules` (" +
                        "`id` TEXT NOT NULL, `workspace_id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`transaction_template` TEXT NOT NULL, `frequency` TEXT NOT NULL, " +
                        "`start_at` INTEGER NOT NULL, `next_run_at` INTEGER NOT NULL, `end_at` INTEGER, " +
                        "`is_active` INTEGER NOT NULL DEFAULT 1, `created_at` INTEGER NOT NULL, " +
                        "`deleted_at` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `idx_recurring_next_run` ON `recurring_rules` (`next_run_at`, `is_active`)")
            }
        }

        /** Membuka SQLite dari file di direktori privat aplikasi. */
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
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
