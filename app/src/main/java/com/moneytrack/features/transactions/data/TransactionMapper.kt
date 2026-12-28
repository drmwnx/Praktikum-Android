package com.moneytrack.features.transactions.data

import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.features.transactions.domain.TransactionEntry

/** Entity Room → entity domain. */
object TransactionMapper {
    fun toEntry(row: Transaction) = TransactionEntry(
        id = row.id,
        accountId = row.accountId,
        destinationAccountId = row.destinationAccountId,
        type = row.transactionType,
        amount = row.amount,
        isDeleted = row.deletedAt != null
    )

    fun toEntries(rows: List<Transaction>): List<TransactionEntry> = rows.map(::toEntry)
}
