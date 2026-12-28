package com.moneytrack.features.budgets.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.Budget
import com.moneytrack.core.database.tables.BudgetCategory
import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.features.budgets.domain.BudgetCalculator
import com.moneytrack.features.budgets.domain.BudgetPeriod
import com.moneytrack.features.budgets.domain.BudgetUsage
import com.moneytrack.features.budgets.domain.SpendRecord
import com.moneytrack.features.transactions.data.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.UUID

class BudgetException(message: String) : Exception(message)

data class BudgetWithUsage(
    val budget: Budget,
    val categories: List<BudgetCategory>,
    val usage: BudgetUsage,
    /** categoryId → pemakaian net (tidak pernah negatif). */
    val usageByCategory: Map<String, Long>
)

fun Transaction.toSpendRecord() = SpendRecord(categoryId, transactionType, amount, transactionDate)

class BudgetRepository(private val db: AppDatabase) {
    private val dao = db.planningDao()
    private val transactions = TransactionRepository(db)

    /** Reaktif: dihitung ulang saat budget, limit, atau transaksi berubah. */
    fun watchWithUsage(workspaceId: String): Flow<List<BudgetWithUsage>> =
        combine(
            dao.watchBudgets(workspaceId),
            dao.watchBudgetCategories(workspaceId),
            transactions.watchByWorkspace(workspaceId)
        ) { budgets, categories, rows ->
            val records = rows.map { it.toSpendRecord() }
            val byBudget = categories.groupBy { it.budgetId }
            budgets.map { b ->
                val own = byBudget[b.id].orEmpty()
                val net = BudgetCalculator.netByCategory(records, b.periodStart, b.periodEnd)
                val total = own.sumOf { net[it.categoryId] ?: 0L }
                BudgetWithUsage(
                    budget = b,
                    categories = own,
                    usage = BudgetUsage.calculate(total, b.totalLimit),
                    usageByCategory = own.associate { it.categoryId to (net[it.categoryId] ?: 0L).coerceAtLeast(0) }
                )
            }
        }

    /** Budget ≥ 90% yang terkena pengeluaran di [categoryId] pada [date], yang paling kritis. */
    suspend fun warningFor(workspaceId: String, categoryId: String, date: Long): BudgetWithUsage? =
        watchWithUsage(workspaceId).first()
            .filter { item ->
                date in item.budget.periodStart..item.budget.periodEnd &&
                    item.categories.any { it.categoryId == categoryId } &&
                    item.usage.isWarning
            }
            .maxByOrNull { it.usage.percentage }

    suspend fun find(id: String): Budget? = dao.findBudget(id)
    suspend fun categoriesOf(id: String): List<BudgetCategory> = dao.budgetCategories(id)

    /** [id] null = buat baru. [limits]: categoryId → limit. Return ID budget. */
    suspend fun save(
        workspaceId: String, id: String?, name: String, month: Long, limits: Map<String, Long>
    ): String = db.withTransaction {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw BudgetException("Nama budget tidak boleh kosong")
        if (cleanName.length > 64) throw BudgetException("Nama budget maksimal 64 karakter")
        if (limits.isEmpty()) throw BudgetException("Tambahkan minimal 1 kategori")
        if (limits.values.any { it <= 0 }) throw BudgetException("Semua kategori harus punya limit > 0")
        limits.keys.forEach { categoryId ->
            val category = db.categoryDao().findById(categoryId)
            // Kategori yang sudah dihapus dibiarkan agar budget lama masih bisa disimpan.
            if (category != null && (category.workspaceId != workspaceId || category.type != "expense")) {
                throw BudgetException("Kategori tidak sesuai")
            }
        }

        val old = id?.let { dao.findBudget(it)?.takeIf { b -> b.deletedAt == null } ?: throw BudgetException("Budget tidak ditemukan") }
        val budget = Budget(
            id = old?.id ?: UUID.randomUUID().toString(),
            workspaceId = old?.workspaceId ?: workspaceId,
            name = cleanName,
            periodStart = BudgetPeriod.startOfMonth(month),
            periodEnd = BudgetPeriod.endOfMonth(month),
            totalLimit = limits.values.sum(),
            createdAt = old?.createdAt ?: System.currentTimeMillis()
        )
        if (old == null) dao.insertBudget(budget) else dao.updateBudget(budget)
        dao.clearBudgetCategories(budget.id)
        dao.insertBudgetCategories(limits.map { BudgetCategory(budget.id, it.key, it.value) })
        budget.id
    }

    /** Tugas 2 (rollover): budget BARU di bulan lain; budget lama tidak diubah. */
    suspend fun duplicateToMonth(id: String, month: Long): String {
        val source = dao.findBudget(id) ?: throw BudgetException("Budget tidak ditemukan")
        val start = BudgetPeriod.startOfMonth(month)
        val exists = dao.watchBudgets(source.workspaceId).first()
            .any { it.name == source.name && it.periodStart == start }
        if (exists) throw BudgetException("Budget \"${source.name}\" di bulan itu sudah ada")
        val limits = dao.budgetCategories(id).associate { it.categoryId to it.limitAmount }
        return save(source.workspaceId, null, source.name, start, limits)
    }

    suspend fun delete(id: String) {
        val budget = dao.findBudget(id) ?: return
        dao.updateBudget(budget.copy(deletedAt = System.currentTimeMillis()))
    }
}
