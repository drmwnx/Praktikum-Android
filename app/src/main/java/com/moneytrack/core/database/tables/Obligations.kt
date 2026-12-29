package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Utang: kewajiban user ke pihak lain. Sisa = pokok − Σ pembayaran. */
@Entity(tableName = "debts", indices = [Index(value = ["workspace_id", "status"], name = "idx_debt_workspace_status")])
data class Debt(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    @ColumnInfo(name = "party_name") val partyName: String,
    @ColumnInfo(name = "principal_amount") val principalAmount: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long? = null,
    @ColumnInfo(defaultValue = "'active'") val status: String = "active",
    val description: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Piutang: uang user yang dipinjamkan. Struktur sama dengan [Debt]. */
@Entity(tableName = "receivables", indices = [Index(value = ["workspace_id", "status"], name = "idx_receivable_workspace_status")])
data class Receivable(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    @ColumnInfo(name = "party_name") val partyName: String,
    @ColumnInfo(name = "principal_amount") val principalAmount: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long? = null,
    @ColumnInfo(defaultValue = "'active'") val status: String = "active",
    val description: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Cicilan. Tepat satu dari debtId / receivableId terisi. */
@Entity(
    tableName = "debt_payments",
    indices = [
        Index(value = ["debt_id"], name = "idx_debt_payment_debt"),
        Index(value = ["receivable_id"], name = "idx_debt_payment_receivable")
    ]
)
data class DebtPayment(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "debt_id") val debtId: String? = null,
    @ColumnInfo(name = "receivable_id") val receivableId: String? = null,
    val amount: Long,
    @ColumnInfo(name = "payment_date") val paymentDate: Long,
    @ColumnInfo(name = "account_id") val accountId: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(
    tableName = "bills",
    indices = [
        Index(value = ["workspace_id", "due_date"], name = "idx_bill_workspace_due"),
        Index(value = ["status"], name = "idx_bill_status")
    ]
)
data class Bill(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val title: String,
    val amount: Long,
    @ColumnInfo(name = "due_date") val dueDate: Long,
    @ColumnInfo(defaultValue = "'unpaid'") val status: String = "unpaid",
    @ColumnInfo(name = "paid_transaction_id") val paidTransactionId: String? = null,
    val notes: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/**
 * Aturan transaksi berulang. transactionTemplate = JSON snapshot transaksi.
 * startAt disimpan sebagai jangkar agar jadwal tanggal 31 tidak bergeser menjadi 28 seterusnya.
 */
@Entity(tableName = "recurring_rules", indices = [Index(value = ["next_run_at", "is_active"], name = "idx_recurring_next_run")])
data class RecurringRule(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    @ColumnInfo(name = "transaction_template") val transactionTemplate: String,
    val frequency: String,
    @ColumnInfo(name = "start_at") val startAt: Long,
    @ColumnInfo(name = "next_run_at") val nextRunAt: Long,
    @ColumnInfo(name = "end_at") val endAt: Long? = null,
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Tagihan + status lunas yang dihitung dari transaksi pembayarannya. */
data class BillRow(@Embedded val bill: Bill, val paid: Boolean)

@Dao
interface ObligationDao {
    @Insert suspend fun insertDebt(row: Debt)
    @Insert suspend fun insertReceivable(row: Receivable)
    @Insert suspend fun insertPayment(row: DebtPayment)
    @Update suspend fun updateDebt(row: Debt)
    @Update suspend fun updateReceivable(row: Receivable)

    @Query("SELECT * FROM debts WHERE workspace_id = :workspaceId AND deleted_at IS NULL ORDER BY status, due_date")
    fun watchDebts(workspaceId: String): Flow<List<Debt>>

    @Query("SELECT * FROM receivables WHERE workspace_id = :workspaceId AND deleted_at IS NULL ORDER BY status, due_date")
    fun watchReceivables(workspaceId: String): Flow<List<Receivable>>

    @Query("SELECT * FROM debts WHERE id = :id AND deleted_at IS NULL")
    suspend fun findDebt(id: String): Debt?

    @Query("SELECT * FROM receivables WHERE id = :id AND deleted_at IS NULL")
    suspend fun findReceivable(id: String): Receivable?

    /** Cicilan yang transaksinya sudah dihapus tidak dihitung. */
    @Query(
        "SELECT p.* FROM debt_payments p LEFT JOIN transactions t ON t.id = p.transaction_id " +
            "WHERE t.deleted_at IS NULL ORDER BY p.payment_date DESC, p.created_at DESC"
    )
    fun watchPayments(): Flow<List<DebtPayment>>

    @Query(
        "SELECT COALESCE(SUM(p.amount), 0) FROM debt_payments p LEFT JOIN transactions t ON t.id = p.transaction_id " +
            "WHERE (p.debt_id = :id OR p.receivable_id = :id) AND t.deleted_at IS NULL"
    )
    suspend fun paidAmount(id: String): Long

    // Tagihan
    @Insert suspend fun insertBill(row: Bill)
    @Update suspend fun updateBill(row: Bill)

    @Query(
        "SELECT b.*, (t.id IS NOT NULL AND t.deleted_at IS NULL) AS paid FROM bills b " +
            "LEFT JOIN transactions t ON t.id = b.paid_transaction_id " +
            "WHERE b.deleted_at IS NULL ORDER BY b.due_date"
    )
    fun watchAllBills(): Flow<List<BillRow>>

    @Query(
        "SELECT b.*, (t.id IS NOT NULL AND t.deleted_at IS NULL) AS paid FROM bills b " +
            "LEFT JOIN transactions t ON t.id = b.paid_transaction_id " +
            "WHERE b.id = :id AND b.deleted_at IS NULL"
    )
    suspend fun findBill(id: String): BillRow?

    // Berulang
    @Insert suspend fun insertRule(row: RecurringRule)
    @Update suspend fun updateRule(row: RecurringRule)

    @Query("SELECT * FROM recurring_rules WHERE workspace_id = :workspaceId AND deleted_at IS NULL ORDER BY next_run_at")
    fun watchRules(workspaceId: String): Flow<List<RecurringRule>>

    @Query("SELECT * FROM recurring_rules WHERE id = :id AND deleted_at IS NULL")
    suspend fun findRule(id: String): RecurringRule?

    @Query(
        "SELECT id FROM recurring_rules WHERE workspace_id = :workspaceId AND is_active = 1 " +
            "AND deleted_at IS NULL AND next_run_at <= :now"
    )
    suspend fun dueRuleIds(workspaceId: String, now: Long): List<String>

    @Query("SELECT * FROM categories WHERE workspace_id = :workspaceId AND name = :name AND type = :type AND is_system = 1 LIMIT 1")
    suspend fun systemCategory(workspaceId: String, name: String, type: String): Category?
}
