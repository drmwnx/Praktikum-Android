package com.moneytrack.features.transactions.domain

/** Jenis transaksi (Blueprint §10). Konstanta menghindari typo string. */
object TransactionType {
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val TRANSFER = "transfer"
    const val REFUND = "refund"
    const val ADJUSTMENT = "adjustment"
}

/**
 * Entity domain minimal untuk kalkulasi saldo.
 *
 * Sengaja BUKAN entity Room: domain tetap bersih dari library database.
 * Di Pertemuan 4, entity Room `Transaction` akan di-map ke class ini lewat
 * mapper di lapisan data.
 *
 * - amount: rupiah utuh ([Long]), selalu positif; arahnya ditentukan [type]
 * - destinationAccountId: hanya dipakai untuk transfer
 * - isDeleted: soft delete — transaksi yang dihapus tidak dihitung
 */
data class TransactionEntry(
    val id: String,
    val accountId: String,
    val destinationAccountId: String? = null,
    val type: String,
    val amount: Long,
    val isDeleted: Boolean = false
)
