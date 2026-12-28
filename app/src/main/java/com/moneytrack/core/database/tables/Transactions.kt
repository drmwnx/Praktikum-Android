package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Transaksi keuangan (Blueprint §9).
 *
 * - amount: rupiah utuh, selalu > 0; arahnya ditentukan transactionType.
 *   Pengecualian: "adjustment" boleh negatif (koreksi saldo turun).
 * - destinationAccountId: hanya untuk transfer (1 baris, 2 efek).
 * - linkedTransactionId: hanya untuk refund, menunjuk expense asal.
 * - deletedAt: soft delete. NULL = aktif.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["workspace_id", "transaction_date"], name = "idx_tx_workspace_date"),
        Index(value = ["account_id", "transaction_date"], name = "idx_tx_account_date"),
        Index(value = ["category_id"], name = "idx_tx_category"),
        Index(value = ["linked_transaction_id"], name = "idx_tx_linked")
    ]
)
data class Transaction(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "destination_account_id") val destinationAccountId: String? = null,
    @ColumnInfo(name = "category_id") val categoryId: String? = null,
    @ColumnInfo(name = "transaction_type") val transactionType: String,
    val amount: Long,
    @ColumnInfo(name = "transaction_date") val transactionDate: Long,
    val description: String? = null,
    @ColumnInfo(defaultValue = "'posted'") val status: String = "posted",
    @ColumnInfo(name = "linked_transaction_id") val linkedTransactionId: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Relasi many-to-many transaksi ↔ tag. */
@Entity(tableName = "transaction_tag_links", primaryKeys = ["transaction_id", "tag_id"])
data class TransactionTagLink(
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "tag_id") val tagId: String
)

/** Lampiran transaksi. File disimpan di direktori privat app, kolom hanya menyimpan path. */
@Entity(tableName = "transaction_attachments")
data class TransactionAttachment(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "local_path") val localPath: String,
    @ColumnInfo(name = "mime_type") val mimeType: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface TransactionDao {
    @Insert suspend fun insert(transaction: Transaction)
    @Insert suspend fun insertTagLinks(links: List<TransactionTagLink>)
    @Update suspend fun update(transaction: Transaction)

    /** Transaksi aktif; filter bernilai null diabaikan. */
    @Query(
        "SELECT * FROM transactions WHERE workspace_id = :workspaceId AND deleted_at IS NULL " +
            "AND (:from IS NULL OR transaction_date >= :from) " +
            "AND (:to IS NULL OR transaction_date <= :to) " +
            "AND (:accountId IS NULL OR account_id = :accountId OR destination_account_id = :accountId) " +
            "AND (:categoryId IS NULL OR category_id = :categoryId) " +
            "AND (:type IS NULL OR transaction_type = :type) " +
            "ORDER BY transaction_date DESC, created_at DESC"
    )
    fun watch(
        workspaceId: String, from: Long?, to: Long?,
        accountId: String?, categoryId: String?, type: String?
    ): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun findById(id: String): Transaction?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun watchById(id: String): Flow<Transaction?>

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE linked_transaction_id = :expenseId " +
            "AND transaction_type = 'refund' AND deleted_at IS NULL"
    )
    suspend fun sumRefunds(expenseId: String): Long

    /** Dipakai P5 (budget) & P7 (laporan). */
    @Query(
        "SELECT * FROM transactions WHERE workspace_id = :workspaceId AND category_id = :categoryId " +
            "AND deleted_at IS NULL AND transaction_date BETWEEN :from AND :to"
    )
    suspend fun forCategoryPeriod(workspaceId: String, categoryId: String, from: Long, to: Long): List<Transaction>
}
