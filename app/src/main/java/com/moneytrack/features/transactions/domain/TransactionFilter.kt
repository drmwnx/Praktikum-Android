package com.moneytrack.features.transactions.domain

import java.util.Calendar

/** Filter daftar transaksi. Tanggal dalam epoch millis; null = tidak disaring. */
data class TransactionFilter(
    val from: Long? = null,
    val to: Long? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
    val type: String? = null
) {
    val isActive: Boolean get() = this != TransactionFilter()
}

/** Awal hari (00:00:00.000) pada zona waktu perangkat. */
fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Akhir hari, supaya filter "sampai tanggal" ikut memuat transaksi di hari itu. */
fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = startOfDay(millis)
    add(Calendar.DAY_OF_MONTH, 1)
}.timeInMillis - 1
