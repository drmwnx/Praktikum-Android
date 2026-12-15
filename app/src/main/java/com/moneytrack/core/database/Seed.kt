package com.moneytrack.core.database

import com.moneytrack.core.database.tables.Category
import java.util.UUID

/** Satu baris data kategori bawaan. */
data class DefaultCategory(val name: String, val type: String, val icon: String)

/**
 * Data kategori bawaan MoneyTrack: 8 pengeluaran + 5 pemasukan = 13.
 * Dipakai saat workspace dibuat (eager) atau saat workspace lama pertama
 * kali membuka daftar kategori (lazy).
 */
val defaultCategories = listOf(
    // Expense (pengeluaran)
    DefaultCategory("Makan & Minum", "expense", "restaurant"),
    DefaultCategory("Transportasi", "expense", "directions_car"),
    DefaultCategory("Belanja", "expense", "shopping_bag"),
    DefaultCategory("Tagihan", "expense", "receipt_long"),
    DefaultCategory("Hiburan", "expense", "movie"),
    DefaultCategory("Kesehatan", "expense", "local_hospital"),
    DefaultCategory("Pendidikan", "expense", "school"),
    DefaultCategory("Lain-lain", "expense", "more_horiz"),
    // Income (pemasukan)
    DefaultCategory("Gaji", "income", "payments"),
    DefaultCategory("Bonus", "income", "redeem"),
    DefaultCategory("Investasi", "income", "trending_up"),
    DefaultCategory("Hadiah", "income", "card_giftcard"),
    DefaultCategory("Lain-lain", "income", "more_horiz"),
)

/**
 * Membuat kategori bawaan untuk sebuah workspace.
 *
 * WAJIB dipanggil di dalam `db.withTransaction { ... }` bersamaan dengan
 * insert workspace, supaya kalau gagal tidak menyisakan workspace tanpa kategori.
 *
 * Return: jumlah kategori yang dibuat.
 */
suspend fun seedDefaultCategories(db: AppDatabase, workspaceId: String): Int {
    val now = System.currentTimeMillis()
    db.categoryDao().insertAll(
        defaultCategories.map { cat ->
            Category(
                id = UUID.randomUUID().toString(),
                workspaceId = workspaceId,
                name = cat.name,
                type = cat.type,
                icon = cat.icon,
                isSystem = true,
                createdAt = now
            )
        }
    )
    return defaultCategories.size
}

/** Cek apakah sebuah workspace sudah punya kategori. */
suspend fun hasCategories(db: AppDatabase, workspaceId: String): Boolean =
    db.categoryDao().countByWorkspace(workspaceId) > 0

/**
 * Lazy seed: panggil saat pertama kali workspace diakses
 * (menangani workspace yang dibuat sebelum fitur kategori ada).
 * Return: jumlah kategori yang baru dibuat (0 kalau sudah ada).
 */
suspend fun ensureCategoriesSeeded(db: AppDatabase, workspaceId: String): Int {
    if (hasCategories(db, workspaceId)) return 0
    return seedDefaultCategories(db, workspaceId)
}
