package com.moneytrack.features.transactions.domain

/** Jenis transaksi (Blueprint §10). Nilainya sama dengan yang disimpan di DB. */
object TransactionType {
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val TRANSFER = "transfer"
    const val REFUND = "refund"
    const val ADJUSTMENT = "adjustment"

    val all = listOf(INCOME, EXPENSE, TRANSFER, REFUND, ADJUSTMENT)

    fun needsCategory(type: String) = type == INCOME || type == EXPENSE
    fun needsDestination(type: String) = type == TRANSFER
    fun needsLink(type: String) = type == REFUND

    fun label(type: String): String = when (type) {
        INCOME -> "Pemasukan"
        EXPENSE -> "Pengeluaran"
        TRANSFER -> "Transfer"
        REFUND -> "Refund"
        ADJUSTMENT -> "Penyesuaian"
        else -> type
    }
}
