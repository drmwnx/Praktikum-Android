package com.moneytrack.features.transactions.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.accounts.presentation.AccountWithBalance
import com.moneytrack.features.accounts.presentation.watchAccountsWithBalance
import com.moneytrack.features.budgets.data.BudgetRepository
import com.moneytrack.features.budgets.data.BudgetWithUsage
import com.moneytrack.features.categories.data.CategoryRepository
import com.moneytrack.features.transactions.data.FilterStore
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.TransactionFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Penghubung layar Transaksi ↔ repository. Fungsi tulis: `onResult(null)` = berhasil. */
class TransactionViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val repo = TransactionRepository(db)
    private val accounts = AccountRepository(db)
    private val categories = CategoryRepository(db)
    private val filters = FilterStore(app)
    private val budgets = BudgetRepository(db)

    fun watch(ws: String, filter: TransactionFilter) = repo.watchByWorkspace(ws, filter)
    fun watchById(id: String) = repo.watchById(id)
    /** Termasuk akun yang diarsipkan, agar nama di histori tetap tampil. */
    fun watchAllAccounts(ws: String) = accounts.watchAll(ws)
    fun watchAccounts(ws: String) = watchAccountsWithBalance(accounts, repo, ws)
    fun watchCategories(ws: String, type: String? = null) = categories.watchByWorkspace(ws, type)

    fun ensureSeeded(ws: String) {
        viewModelScope.launch { categories.ensureSeeded(ws) }
    }

    fun loadFilter(ws: String) = filters.load(ws)
    fun saveFilter(ws: String, filter: TransactionFilter) = filters.save(ws, filter)

    suspend fun find(id: String) = repo.findById(id)
    suspend fun refundedTotal(expenseId: String) = repo.sumRefundsFor(expenseId)

    fun create(
        ws: String, accountId: String, type: String, amount: Long, date: Long,
        destinationId: String?, categoryId: String?, description: String, refundFrom: String?,
        onResult: (error: String?, warning: BudgetWithUsage?) -> Unit
    ) {
        var warning: BudgetWithUsage? = null
        launchSafely({ onResult(it, warning) }) {
            repo.create(ws, accountId, type, amount, date, destinationId, categoryId, description, refundFrom)
            if (type == "expense" && categoryId != null) {
                // Transaksi sudah tersimpan: gagal cek peringatan tidak boleh dianggap gagal simpan.
                warning = runCatching { budgets.warningFor(ws, categoryId, date) }.getOrNull()
            }
        }
    }

    fun delete(id: String, onResult: (String?) -> Unit) = launchSafely(onResult) { repo.softDelete(id) }
    fun restore(id: String, onResult: (String?) -> Unit) = launchSafely(onResult) { repo.restore(id) }

    private fun launchSafely(onResult: (String?) -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                onResult(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(e.message ?: "Terjadi kesalahan")
            }
        }
    }
}

/** Nominal dengan tanda sesuai tipe transaksi. */
internal fun signedAmount(type: String, amount: Long): String {
    val text = com.moneytrack.core.utils.CurrencyFormatter.format(amount)
    return when (type) {
        "income" -> "+$text"
        "expense" -> "-$text"
        "refund" -> "↺ $text"
        "adjustment" -> if (amount > 0) "+$text" else text
        else -> text
    }
}

internal fun formatDate(millis: Long, pattern: String = "d MMM yyyy"): String =
    java.text.SimpleDateFormat(pattern, java.util.Locale("id", "ID")).format(java.util.Date(millis))
