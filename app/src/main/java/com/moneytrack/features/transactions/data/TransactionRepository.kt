package com.moneytrack.features.transactions.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.core.database.tables.TransactionTagLink
import com.moneytrack.features.transactions.domain.TransactionFilter
import com.moneytrack.features.transactions.domain.TransactionType
import com.moneytrack.features.transactions.domain.TransactionValidator
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TransactionException(message: String) : Exception(message)

/** Satu-satunya gerbang UI → tabel `transactions`. */
class TransactionRepository(private val db: AppDatabase) {
    private val dao = db.transactionDao()

    fun watchByWorkspace(workspaceId: String, filter: TransactionFilter = TransactionFilter()): Flow<List<Transaction>> =
        dao.watch(workspaceId, filter.from, filter.to, filter.accountId, filter.categoryId, filter.type)

    fun watchById(id: String): Flow<Transaction?> = dao.watchById(id)

    suspend fun findById(id: String): Transaction? = dao.findById(id)

    suspend fun sumRefundsFor(expenseId: String): Long = dao.sumRefunds(expenseId)

    suspend fun forCategoryPeriod(workspaceId: String, categoryId: String, from: Long, to: Long) =
        dao.forCategoryPeriod(workspaceId, categoryId, from, to)

    /**
     * Validasi dan insert berjalan dalam SATU transaksi DB, sehingga dua refund yang
     * dikirim bersamaan tidak bisa sama-sama lolos cek batas. Return ID baru.
     */
    suspend fun create(
        workspaceId: String,
        accountId: String,
        type: String,
        amount: Long,
        date: Long,
        destinationAccountId: String? = null,
        categoryId: String? = null,
        description: String? = null,
        linkedTransactionId: String? = null,
        tagIds: List<String> = emptyList()
    ): String = db.withTransaction {
        requireValid(TransactionValidator.validate(type, amount, accountId, destinationAccountId, categoryId, linkedTransactionId))
        val destination = destinationAccountId.takeIf { TransactionType.needsDestination(type) }
        checkAccount(workspaceId, accountId)
        destination?.let { checkAccount(workspaceId, it) }

        val link = linkedTransactionId.takeIf { TransactionType.needsLink(type) }
        var category = categoryId.takeIf { TransactionType.needsCategory(type) }
        if (category != null) checkCategory(workspaceId, category, type)
        if (link != null) {
            // Kategori refund selalu mengikuti pengeluaran asal.
            category = checkRefund(workspaceId, link, amount).categoryId
        }

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.insert(
            Transaction(
                id = id,
                workspaceId = workspaceId,
                accountId = accountId,
                destinationAccountId = destination,
                categoryId = category,
                transactionType = type,
                amount = amount,
                transactionDate = date,
                description = description?.trim()?.ifEmpty { null },
                linkedTransactionId = link,
                createdAt = now,
                updatedAt = now
            )
        )
        if (tagIds.isNotEmpty()) dao.insertTagLinks(tagIds.distinct().map { TransactionTagLink(id, it) })
        id
    }

    suspend fun update(id: String, amount: Long, date: Long, description: String?, categoryId: String?) {
        db.withTransaction {
            val old = active(id)
            val type = old.transactionType
            val category = if (TransactionType.needsCategory(type)) categoryId else old.categoryId
            requireValid(
                TransactionValidator.validate(
                    type, amount, old.accountId, old.destinationAccountId, category, old.linkedTransactionId
                )
            )
            if (TransactionType.needsCategory(type)) checkCategory(old.workspaceId, category!!, type)
            old.linkedTransactionId?.let { checkRefund(old.workspaceId, it, amount, excluding = old.amount) }
            if (type == TransactionType.EXPENSE && amount < dao.sumRefunds(id)) {
                throw TransactionException("Nominal tidak boleh lebih kecil dari total refund")
            }
            dao.update(
                old.copy(
                    amount = amount,
                    transactionDate = date,
                    description = description?.trim()?.ifEmpty { null },
                    categoryId = category,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    /** Refund yang tertaut TIDAK ikut terhapus; hapus manual bila perlu. */
    suspend fun softDelete(id: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            dao.update(active(id).copy(deletedAt = now, updatedAt = now))
        }
    }

    suspend fun restore(id: String) {
        db.withTransaction {
            val row = dao.findById(id) ?: throw TransactionException("Transaksi tidak ditemukan")
            if (row.deletedAt == null) return@withTransaction
            // Refund yang dipulihkan tidak boleh membuat total refund melewati pengeluaran asal.
            row.linkedTransactionId?.let { checkRefund(row.workspaceId, it, row.amount) }
            dao.update(row.copy(deletedAt = null, updatedAt = System.currentTimeMillis()))
        }
    }

    private fun requireValid(error: String?) {
        if (error != null) throw TransactionException(error)
    }

    private suspend fun active(id: String): Transaction =
        dao.findById(id)?.takeIf { it.deletedAt == null }
            ?: throw TransactionException("Transaksi tidak ditemukan")

    private suspend fun checkAccount(workspaceId: String, accountId: String) {
        val account = db.accountDao().findById(accountId)
        if (account == null || account.workspaceId != workspaceId || !account.isActive) {
            throw TransactionException("Akun tidak ditemukan atau sudah diarsipkan")
        }
    }

    private suspend fun checkCategory(workspaceId: String, categoryId: String, type: String) {
        val category = db.categoryDao().findById(categoryId)
        if (category == null || category.workspaceId != workspaceId || category.type != type) {
            throw TransactionException("Kategori tidak sesuai")
        }
    }

    private suspend fun checkRefund(workspaceId: String, expenseId: String, amount: Long, excluding: Long = 0): Transaction {
        val original = dao.findById(expenseId)?.takeIf { it.workspaceId == workspaceId }
            ?: throw TransactionException("Transaksi asal tidak ditemukan")
        requireValid(
            TransactionValidator.validateRefund(
                refundAmount = amount,
                originalExpenseAmount = original.amount,
                existingRefundsTotal = dao.sumRefunds(expenseId) - excluding,
                originalType = original.transactionType,
                originalDeleted = original.deletedAt != null
            )
        )
        return original
    }
}
