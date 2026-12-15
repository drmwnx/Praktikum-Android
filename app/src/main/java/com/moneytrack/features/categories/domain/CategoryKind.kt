package com.moneytrack.features.categories.domain

/**
 * Konstanta jenis kategori.
 *
 * Kenapa object berisi const String, bukan enum?
 * - Nilai di DB berupa String; enum perlu konversi bolak-balik.
 * - Const menghindari typo string yang tersebar di banyak tempat.
 */
object CategoryKind {
    const val INCOME = "income"
    const val EXPENSE = "expense"

    val all = listOf(INCOME, EXPENSE)

    fun label(kind: String): String = if (kind == INCOME) "Pemasukan" else "Pengeluaran"
}
