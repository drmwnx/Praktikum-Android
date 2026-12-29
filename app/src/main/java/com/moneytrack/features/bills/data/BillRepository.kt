package com.moneytrack.features.bills.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.ensureCategoriesSeeded
import com.moneytrack.core.database.tables.Bill
import com.moneytrack.core.database.tables.BillRow
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class BillException(message: String) : Exception(message)

class BillRepository(private val db: AppDatabase) {
    private val dao = db.obligationDao()
    private val transactions = TransactionRepository(db)

    fun watchAll(): Flow<List<BillRow>> = dao.watchAllBills()

    fun watch(workspaceId: String): Flow<List<BillRow>> =
        dao.watchAllBills().map { rows -> rows.filter { it.bill.workspaceId == workspaceId } }

    suspend fun find(id: String): BillRow? = dao.findBill(id)

    /** [id] null = buat baru. */
    suspend fun save(workspaceId: String, id: String?, title: String, amount: Long, dueDate: Long, notes: String) {
        val name = title.trim()
        if (name.isEmpty()) throw BillException("Judul tagihan tidak boleh kosong")
        if (name.length > 100) throw BillException("Judul maksimal 100 karakter")
        if (amount <= 0) throw BillException("Nominal tagihan harus > 0")
        val note = notes.trim().ifEmpty { null }
        db.withTransaction {
            if (id == null) {
                dao.insertBill(
                    Bill(
                        id = UUID.randomUUID().toString(), workspaceId = workspaceId, title = name,
                        amount = amount, dueDate = dueDate, notes = note, createdAt = System.currentTimeMillis()
                    )
                )
            } else {
                val row = dao.findBill(id) ?: throw BillException("Tagihan tidak ditemukan")
                if (row.paid) throw BillException("Tagihan yang sudah lunas tidak bisa diubah")
                dao.updateBill(row.bill.copy(title = name, amount = amount, dueDate = dueDate, notes = note))
            }
        }
    }

    suspend fun delete(id: String) {
        val row = dao.findBill(id) ?: return
        dao.updateBill(row.bill.copy(deletedAt = System.currentTimeMillis()))
    }

    /** Tagihan adalah konsumsi biasa, jadi masuk kategori "Tagihan" bawaan. */
    suspend fun pay(billId: String, accountId: String, date: Long) {
        db.withTransaction {
            val row = dao.findBill(billId) ?: throw BillException("Tagihan tidak ditemukan")
            if (row.paid) throw BillException("Tagihan sudah dibayar")
            val bill = row.bill
            ensureCategoriesSeeded(db, bill.workspaceId)
            val categoryId = dao.systemCategory(bill.workspaceId, "Tagihan", "expense")?.id
                ?: throw BillException("Kategori Tagihan tidak ditemukan")
            val transactionId = transactions.create(
                workspaceId = bill.workspaceId, accountId = accountId, type = TransactionType.EXPENSE,
                amount = bill.amount, date = date, categoryId = categoryId, description = "Bayar ${bill.title}"
            )
            dao.updateBill(bill.copy(status = "paid", paidTransactionId = transactionId))
        }
    }
}
