package com.moneytrack.features.accounts.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.database.tables.Account
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.transactions.data.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Penghubung layar Akun ↔ [AccountRepository] (padanan `accountsProvider` di Riverpod).
 *
 * Fungsi tulis memakai callback `onResult(error)`: `null` = berhasil,
 * selain itu pesan error untuk ditampilkan ke user.
 */
class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AccountRepository(DatabaseProvider.get(app))

    private val transactions = TransactionRepository(DatabaseProvider.get(app))

    /** Stream akun aktif + saldo terkini — UI ter-update otomatis. */
    fun watchWithBalance(workspaceId: String): Flow<List<AccountWithBalance>> =
        watchAccountsWithBalance(repo, transactions, workspaceId)

    suspend fun find(id: String): Account? = repo.findById(id)

    fun create(workspaceId: String, name: String, type: String, openingBalance: Long, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.create(workspaceId, name, type, openingBalance) }

    fun update(id: String, name: String, type: String, openingBalance: Long, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.update(id, name, type, openingBalance) }

    fun archive(id: String, onResult: (String?) -> Unit) = launchSafely(onResult) { repo.archive(id) }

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
