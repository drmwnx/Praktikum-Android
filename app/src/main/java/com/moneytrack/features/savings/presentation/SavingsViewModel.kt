package com.moneytrack.features.savings.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.accounts.presentation.watchAccountsWithBalance
import com.moneytrack.features.savings.data.SavingsRepository
import com.moneytrack.features.transactions.data.TransactionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class SavingsViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val repo = SavingsRepository(db)

    fun watchGoals(ws: String) = repo.watchGoals(ws)
    fun watchAccounts(ws: String) = watchAccountsWithBalance(AccountRepository(db), TransactionRepository(db), ws)
    suspend fun find(id: String) = repo.find(id)

    fun saveGoal(ws: String, id: String?, name: String, target: Long, date: Long?, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.saveGoal(ws, id, name, target, date) }

    fun archive(id: String, onResult: (String?) -> Unit) = launchSafely(onResult) { repo.archive(id) }

    fun deleteContribution(id: String, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.deleteContribution(id) }

    fun addContribution(
        goalId: String, amount: Long, date: Long, source: String?, destination: String?, note: String,
        onResult: (error: String?, milestone: Int?) -> Unit
    ) {
        var milestone: Int? = null
        launchSafely({ onResult(it, milestone) }) {
            milestone = repo.addContribution(goalId, amount, date, source, destination, note)
        }
    }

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
