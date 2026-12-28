package com.moneytrack.features.accounts.presentation

import com.moneytrack.core.database.tables.Account
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.accounts.domain.BalanceCalculator
import com.moneytrack.features.transactions.data.TransactionMapper
import com.moneytrack.features.transactions.data.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Akun + saldo terkini (dihitung, tidak pernah disimpan). */
data class AccountWithBalance(val account: Account, val balance: Long)

/** Reaktif terhadap perubahan akun MAUPUN transaksi. */
fun watchAccountsWithBalance(
    accounts: AccountRepository,
    transactions: TransactionRepository,
    workspaceId: String
): Flow<List<AccountWithBalance>> =
    combine(accounts.watchActive(workspaceId), transactions.watchByWorkspace(workspaceId)) { list, rows ->
        val entries = TransactionMapper.toEntries(rows)
        list.map { AccountWithBalance(it, BalanceCalculator.compute(it.id, it.openingBalance, entries)) }
    }
