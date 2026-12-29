package com.moneytrack.features.recurring.domain

import java.util.Calendar

object RecurringFrequency {
    const val DAILY = "daily"
    const val WEEKLY = "weekly"
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"
    val all = listOf(DAILY, WEEKLY, MONTHLY, YEARLY)

    fun label(frequency: String) = when (frequency) {
        DAILY -> "Harian"
        WEEKLY -> "Mingguan"
        MONTHLY -> "Bulanan"
        YEARLY -> "Tahunan"
        else -> frequency
    }
}

object RecurringDateMath {
    /** Kejadian ke-[n] dihitung dari [anchor]; Calendar.add otomatis menjepit ke akhir bulan. */
    private fun occurrence(anchor: Long, frequency: String, n: Int): Long = Calendar.getInstance().apply {
        timeInMillis = anchor
        when (frequency) {
            RecurringFrequency.DAILY -> add(Calendar.DAY_OF_MONTH, n)
            RecurringFrequency.WEEKLY -> add(Calendar.DAY_OF_MONTH, 7 * n)
            RecurringFrequency.MONTHLY -> add(Calendar.MONTH, n)
            RecurringFrequency.YEARLY -> add(Calendar.YEAR, n)
            else -> throw IllegalArgumentException("Frekuensi tidak dikenal: $frequency")
        }
    }.timeInMillis

    /** Jadwal pertama sesudah [from]. */
    fun next(from: Long, frequency: String, anchor: Long = from): Long {
        var n = 1
        var result = occurrence(anchor, frequency, n)
        while (result <= from) result = occurrence(anchor, frequency, ++n)
        return result
    }

    /** Semua jadwal tertunda (urut naik) sampai [until], dibatasi [limit]. */
    fun dueDates(
        nextRunAt: Long, frequency: String, until: Long,
        endAt: Long? = null, anchor: Long = nextRunAt, limit: Int = 365
    ): List<Long> {
        val result = mutableListOf<Long>()
        var cursor = nextRunAt
        while (cursor <= until && (endAt == null || cursor <= endAt) && result.size < limit) {
            result.add(cursor)
            cursor = next(cursor, frequency, anchor)
        }
        return result
    }
}
