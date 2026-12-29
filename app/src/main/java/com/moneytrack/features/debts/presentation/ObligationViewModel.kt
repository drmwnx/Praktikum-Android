package com.moneytrack.features.debts.presentation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.accounts.domain.AccountType
import com.moneytrack.features.accounts.presentation.AccountWithBalance
import com.moneytrack.features.accounts.presentation.watchAccountsWithBalance
import com.moneytrack.features.bills.data.BillRepository
import com.moneytrack.features.categories.data.CategoryRepository
import com.moneytrack.features.debts.data.DebtRepository
import com.moneytrack.features.recurring.data.ProcessResult
import com.moneytrack.features.recurring.data.RecurringRepository
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.presentation.DropdownPicker
import com.moneytrack.features.transactions.presentation.PickerOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Satu ViewModel untuk utang/piutang, tagihan, dan transaksi berulang. */
class ObligationViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    val debts = DebtRepository(db)
    val bills = BillRepository(db)
    val recurring = RecurringRepository(db)
    private val categories = CategoryRepository(db)

    fun watchAccounts(ws: String) = watchAccountsWithBalance(AccountRepository(db), TransactionRepository(db), ws)
    fun watchCategories(ws: String) = categories.watchByWorkspace(ws)
    fun ensureSeeded(ws: String) {
        viewModelScope.launch { categories.ensureSeeded(ws) }
    }

    suspend fun processDue(ws: String): ProcessResult =
        try {
            recurring.processDue(ws)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ProcessResult(0, emptyList()) // jangan sampai app crash; dicoba lagi saat dibuka berikutnya
        }

    /** Operasi tulis: `onResult(null)` = berhasil, selain itu pesan error. */
    fun run(onResult: (String?) -> Unit, block: suspend ObligationViewModel.() -> Unit) {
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

@Composable
fun AccountPicker(
    vm: ObligationViewModel, workspaceId: String, label: String,
    selected: String?, onSelected: (String?) -> Unit, noneLabel: String? = null
) {
    val accounts by remember(workspaceId) { vm.watchAccounts(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<AccountWithBalance>())
    DropdownPicker(
        label = label,
        options = accounts.map {
            PickerOption(
                it.account.id, it.account.name, AccountType.fromCode(it.account.type).icon,
                trailing = CurrencyFormatter.compact(it.balance)
            )
        },
        selectedId = selected,
        onSelected = onSelected,
        allLabel = noneLabel
    )
}
