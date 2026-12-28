package com.moneytrack.features.transactions.domain

/** Ringkasan daftar transaksi. Refund mengurangi beban; transfer & penyesuaian tidak dihitung. */
data class TransactionSummary(
    val totalIncome: Long = 0,
    val totalExpense: Long = 0,
    val totalRefund: Long = 0
) {
    val netExpense: Long get() = totalExpense - totalRefund
    val difference: Long get() = totalIncome - netExpense

    companion object {
        fun from(entries: List<TransactionEntry>): TransactionSummary {
            fun sum(type: String) = entries.filter { !it.isDeleted && it.type == type }.sumOf { it.amount }
            return TransactionSummary(
                totalIncome = sum(TransactionType.INCOME),
                totalExpense = sum(TransactionType.EXPENSE),
                totalRefund = sum(TransactionType.REFUND)
            )
        }
    }
}
