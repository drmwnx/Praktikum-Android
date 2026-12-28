package com.moneytrack.features.budgets.domain

import com.moneytrack.features.transactions.domain.TransactionType
import java.util.Calendar

/** Periode budget bulanan (waktu lokal perangkat). */
object BudgetPeriod {
    private val months = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    fun startOfMonth(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun addMonths(millis: Long, count: Int): Long = Calendar.getInstance().apply {
        timeInMillis = startOfMonth(millis)
        add(Calendar.MONTH, count)
    }.timeInMillis

    fun endOfMonth(millis: Long): Long = addMonths(millis, 1) - 1

    fun isActive(start: Long, end: Long, now: Long): Boolean = now in start..end

    fun daysRemaining(end: Long, now: Long): Long = if (now > end) 0 else (end - now) / 86_400_000 + 1

    fun label(start: Long, end: Long): String {
        val a = Calendar.getInstance().apply { timeInMillis = start }
        val b = Calendar.getInstance().apply { timeInMillis = end }
        val m1 = months[a.get(Calendar.MONTH)]
        val m2 = months[b.get(Calendar.MONTH)]
        val y1 = a.get(Calendar.YEAR)
        val y2 = b.get(Calendar.YEAR)
        return when {
            y1 != y2 -> "$m1 $y1 – $m2 $y2"
            m1 != m2 -> "$m1–$m2 $y1"
            else -> "$m1 $y1"
        }
    }
}

/** SAFE < 70% ≤ WARNING < 90% ≤ DANGER ≤ 100% < OVER */
enum class BudgetStatus { SAFE, WARNING, DANGER, OVER }

data class BudgetUsage(val usage: Long, val limit: Long) {
    val remaining: Long get() = limit - usage
    val percentage: Double get() = if (limit <= 0) 0.0 else usage * 100.0 / limit
    val status: BudgetStatus
        get() = when {
            percentage > 100 -> BudgetStatus.OVER
            percentage >= 90 -> BudgetStatus.DANGER
            percentage >= 70 -> BudgetStatus.WARNING
            else -> BudgetStatus.SAFE
        }
    val isOverLimit: Boolean get() = usage > limit
    val isWarning: Boolean get() = status == BudgetStatus.DANGER || status == BudgetStatus.OVER

    companion object {
        fun calculate(usage: Long, limit: Long) = BudgetUsage(usage.coerceAtLeast(0), limit)
    }
}

/** Transaksi aktif (belum dihapus) sebatas yang dibutuhkan untuk menghitung budget. */
data class SpendRecord(val categoryId: String?, val type: String, val amount: Long, val date: Long)

object BudgetCalculator {
    /** Pemakaian NET per kategori = expense − refund di dalam periode. Bisa negatif. */
    fun netByCategory(records: List<SpendRecord>, start: Long, end: Long): Map<String, Long> {
        val result = HashMap<String, Long>()
        for (r in records) {
            val category = r.categoryId ?: continue
            if (r.date < start || r.date > end) continue
            val delta = when (r.type) {
                TransactionType.EXPENSE -> r.amount
                TransactionType.REFUND -> -r.amount
                else -> continue // transfer (termasuk kontribusi tabungan) bukan pengeluaran
            }
            result[category] = (result[category] ?: 0L) + delta
        }
        return result
    }

    /** Total pemakaian budget yang mencakup kategori [categoryIds]. */
    fun total(records: List<SpendRecord>, start: Long, end: Long, categoryIds: Collection<String>): Long {
        val net = netByCategory(records, start, end)
        return categoryIds.sumOf { net[it] ?: 0L }
    }
}
