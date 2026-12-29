package com.moneytrack.features.debts.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.ensureCategoriesSeeded
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.Debt
import com.moneytrack.core.database.tables.DebtPayment
import com.moneytrack.core.database.tables.Receivable
import com.moneytrack.features.debts.domain.DebtCategories
import com.moneytrack.features.debts.domain.DebtKind
import com.moneytrack.features.debts.domain.DebtProgress
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

class DebtException(message: String) : Exception(message)

/** Bentuk seragam utang & piutang untuk UI. */
data class DebtItem(
    val id: String,
    val party: String,
    val dueDate: Long?,
    val note: String?,
    val progress: DebtProgress,
    val payments: List<DebtPayment>
)

class DebtRepository(private val db: AppDatabase) {
    private val dao = db.obligationDao()
    private val transactions = TransactionRepository(db)

    fun watch(workspaceId: String, kind: DebtKind): Flow<List<DebtItem>> {
        val rows: Flow<List<DebtItem>> = when (kind) {
            DebtKind.DEBT -> dao.watchDebts(workspaceId).map { list ->
                list.map { DebtItem(it.id, it.partyName, it.dueDate, it.description, DebtProgress(it.principalAmount, 0), emptyList()) }
            }
            DebtKind.RECEIVABLE -> dao.watchReceivables(workspaceId).map { list ->
                list.map { DebtItem(it.id, it.partyName, it.dueDate, it.description, DebtProgress(it.principalAmount, 0), emptyList()) }
            }
        }
        return combine(rows, dao.watchPayments()) { items, payments ->
            items.map { item ->
                val own = payments.filter { (if (kind == DebtKind.DEBT) it.debtId else it.receivableId) == item.id }
                item.copy(progress = item.progress.copy(paid = own.sumOf { it.amount }), payments = own)
            }.sortedBy { it.progress.isPaidOff }
        }
    }

    /**
     * [cashAccountId] opsional: bila diisi, uang pinjaman ikut dicatat
     * (utang → uang masuk, piutang → uang keluar).
     */
    suspend fun create(
        workspaceId: String, kind: DebtKind, party: String, principal: Long,
        dueDate: Long?, note: String, cashAccountId: String?
    ) {
        val name = party.trim()
        if (name.isEmpty()) throw DebtException("Nama pihak tidak boleh kosong")
        if (name.length > 64) throw DebtException("Nama pihak maksimal 64 karakter")
        if (principal <= 0) throw DebtException("Pokok harus > 0")
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val description = note.trim().ifEmpty { null }
        db.withTransaction {
            when (kind) {
                DebtKind.DEBT -> dao.insertDebt(
                    Debt(id, workspaceId, name, principal, dueDate, description = description, createdAt = now)
                )
                DebtKind.RECEIVABLE -> dao.insertReceivable(
                    Receivable(id, workspaceId, name, principal, dueDate, description = description, createdAt = now)
                )
            }
            if (cashAccountId != null) {
                if (kind == DebtKind.DEBT) {
                    cash(workspaceId, cashAccountId, TransactionType.INCOME, DebtCategories.LOAN_IN, principal, now, "Pinjaman dari $name")
                } else {
                    cash(workspaceId, cashAccountId, TransactionType.EXPENSE, DebtCategories.LOAN_OUT, principal, now, "Pinjaman ke $name")
                }
            }
        }
    }

    /** Atomik: transaksi kas + catatan cicilan + status. */
    suspend fun pay(workspaceId: String, kind: DebtKind, id: String, amount: Long, accountId: String, date: Long) {
        db.withTransaction {
            val debt = if (kind == DebtKind.DEBT) dao.findDebt(id) else null
            val receivable = if (kind == DebtKind.RECEIVABLE) dao.findReceivable(id) else null
            val principal = debt?.principalAmount ?: receivable?.principalAmount
                ?: throw DebtException("Data tidak ditemukan")
            val party = debt?.partyName ?: receivable!!.partyName
            val progress = DebtProgress(principal, dao.paidAmount(id))
            if (progress.isPaidOff) throw DebtException("Sudah lunas")
            progress.validatePayment(amount)?.let { throw DebtException(it) }

            val transactionId = if (kind == DebtKind.DEBT) {
                cash(workspaceId, accountId, TransactionType.EXPENSE, DebtCategories.DEBT_PAYMENT, amount, date, "Cicilan utang ke $party")
            } else {
                cash(workspaceId, accountId, TransactionType.INCOME, DebtCategories.RECEIVABLE_PAYMENT, amount, date, "Penerimaan piutang dari $party")
            }
            dao.insertPayment(
                DebtPayment(
                    id = UUID.randomUUID().toString(),
                    debtId = debt?.id,
                    receivableId = receivable?.id,
                    amount = amount,
                    paymentDate = date,
                    accountId = accountId,
                    transactionId = transactionId,
                    createdAt = System.currentTimeMillis()
                )
            )
            val status = if (amount >= progress.remaining) "paid" else "active"
            debt?.let { dao.updateDebt(it.copy(status = status)) }
            receivable?.let { dao.updateReceivable(it.copy(status = status)) }
        }
    }

    /** Soft delete; transaksi kas tetap ada sebagai histori. */
    suspend fun archive(kind: DebtKind, id: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            when (kind) {
                DebtKind.DEBT -> dao.findDebt(id)?.let { dao.updateDebt(it.copy(status = "archived", deletedAt = now)) }
                DebtKind.RECEIVABLE -> dao.findReceivable(id)?.let {
                    dao.updateReceivable(it.copy(status = "archived", deletedAt = now))
                }
            }
        }
    }

    private suspend fun cash(
        workspaceId: String, accountId: String, type: String, categoryName: String,
        amount: Long, date: Long, description: String
    ): String = transactions.create(
        workspaceId = workspaceId,
        accountId = accountId,
        type = type,
        amount = amount,
        date = date,
        categoryId = systemCategory(workspaceId, categoryName, type),
        description = description
    )

    private suspend fun systemCategory(workspaceId: String, name: String, type: String): String {
        // Seed dulu: kalau kategori sistem ini jadi yang pertama, kategori bawaan tidak akan pernah dibuat.
        ensureCategoriesSeeded(db, workspaceId)
        dao.systemCategory(workspaceId, name, type)?.let { return it.id }
        val category = Category(
            id = UUID.randomUUID().toString(), workspaceId = workspaceId, name = name, type = type,
            icon = "payments", isSystem = true, createdAt = System.currentTimeMillis()
        )
        db.categoryDao().insert(category)
        return category.id
    }
}
