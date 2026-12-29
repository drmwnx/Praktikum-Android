package com.moneytrack.features.bills.domain

import com.moneytrack.features.transactions.domain.startOfDay
import kotlin.math.roundToLong

enum class BillState { UNPAID, OVERDUE, PAID }

object BillDates {
    /** Selisih hari kalender: 0 = hari ini, negatif = terlambat. */
    fun daysUntil(due: Long, now: Long): Long = ((startOfDay(due) - startOfDay(now)) / 86_400_000.0).roundToLong()

    /** Terlambat baru dihitung sehari SETELAH jatuh tempo. */
    fun state(paid: Boolean, due: Long, now: Long): BillState = when {
        paid -> BillState.PAID
        daysUntil(due, now) < 0 -> BillState.OVERDUE
        else -> BillState.UNPAID
    }
}
