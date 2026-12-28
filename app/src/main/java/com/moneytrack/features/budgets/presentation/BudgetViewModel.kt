package com.moneytrack.features.budgets.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.features.budgets.data.BudgetRepository
import com.moneytrack.features.categories.data.CategoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class BudgetViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val repo = BudgetRepository(db)
    private val categories = CategoryRepository(db)

    fun watch(ws: String) = repo.watchWithUsage(ws)
    fun watchCategories(ws: String) = categories.watchByWorkspace(ws, "expense")
    fun ensureSeeded(ws: String) {
        viewModelScope.launch { categories.ensureSeeded(ws) }
    }

    suspend fun find(id: String) = repo.find(id)
    suspend fun categoriesOf(id: String) = repo.categoriesOf(id)

    fun save(ws: String, id: String?, name: String, month: Long, limits: Map<String, Long>, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.save(ws, id, name, month, limits) }

    fun duplicate(id: String, month: Long, onResult: (String?) -> Unit) =
        launchSafely(onResult) { repo.duplicateToMonth(id, month) }

    fun delete(id: String, onResult: (String?) -> Unit) = launchSafely(onResult) { repo.delete(id) }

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
