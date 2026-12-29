package com.moneytrack.domain

import com.moneytrack.features.bills.domain.BillDates
import com.moneytrack.features.bills.domain.BillState
import com.moneytrack.features.debts.domain.DebtProgress
import com.moneytrack.features.recurring.domain.RecurringDateMath
import com.moneytrack.features.recurring.domain.RecurringFrequency.DAILY
import com.moneytrack.features.recurring.domain.RecurringFrequency.MONTHLY
import com.moneytrack.features.recurring.domain.RecurringFrequency.WEEKLY
import com.moneytrack.features.recurring.domain.RecurringFrequency.YEARLY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** Aturan domain Pertemuan 6 — murni JVM. */
class ObligationDomainTest {
    private fun d(y: Int, m: Int, day: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, day) }.timeInMillis
    private fun next(from: Long, frequency: String) = RecurringDateMath.next(from, frequency)

    @Test fun harian() = assertEquals(d(2025, 1, 31), next(d(2025, 1, 30), DAILY))
    @Test fun mingguan() = assertEquals(d(2025, 1, 8), next(d(2025, 1, 1), WEEKLY))
    @Test fun bulanan() = assertEquals(d(2025, 2, 15), next(d(2025, 1, 15), MONTHLY))
    @Test fun bulanPendek() = assertEquals(d(2025, 2, 28), next(d(2025, 1, 31), MONTHLY))
    @Test fun bulanKabisat() = assertEquals(d(2024, 2, 29), next(d(2024, 1, 31), MONTHLY))
    @Test fun maretKeApril() = assertEquals(d(2025, 4, 30), next(d(2025, 3, 31), MONTHLY))
    @Test fun gantiTahun() = assertEquals(d(2026, 1, 15), next(d(2025, 12, 15), MONTHLY))
    @Test fun tahunan() = assertEquals(d(2026, 1, 1), next(d(2025, 1, 1), YEARLY))
    @Test fun tahunanKabisat() = assertEquals(d(2025, 2, 28), next(d(2024, 2, 29), YEARLY))

    @Test
    fun tanggal31TidakBergeser() = assertEquals(
        listOf(d(2025, 1, 31), d(2025, 2, 28), d(2025, 3, 31), d(2025, 4, 30)),
        RecurringDateMath.dueDates(d(2025, 1, 31), MONTHLY, d(2025, 5, 1))
    )

    @Test
    fun catchUpHarian() = assertEquals(
        listOf(d(2025, 1, 1), d(2025, 1, 2), d(2025, 1, 3)),
        RecurringDateMath.dueDates(d(2025, 1, 1), DAILY, d(2025, 1, 3))
    )

    @Test
    fun endAtMenghentikan() =
        assertEquals(3, RecurringDateMath.dueDates(d(2025, 1, 1), MONTHLY, d(2025, 12, 31), d(2025, 3, 1)).size)

    @Test
    fun belumJatuhTempoKosong() =
        assertTrue(RecurringDateMath.dueDates(d(2025, 12, 31), MONTHLY, d(2025, 1, 1)).isEmpty())

    @Test
    fun cicilanTidakBolehMelebihiSisa() {
        val p = DebtProgress(1_000_000, 300_000)
        assertEquals(700_000L, p.remaining)
        assertNotNull(p.validatePayment(800_000))
        assertNotNull(p.validatePayment(0))
        assertNull(p.validatePayment(700_000))
        assertTrue(DebtProgress(1_000_000, 1_000_000).isPaidOff)
    }

    @Test
    fun statusTagihan() {
        val today = d(2026, 3, 10)
        assertEquals(BillState.UNPAID, BillDates.state(false, today, today + 3_600_000))
        assertEquals(BillState.OVERDUE, BillDates.state(false, d(2026, 3, 9), today))
        assertEquals(BillState.PAID, BillDates.state(true, d(2026, 3, 1), today))
        assertEquals(1L, BillDates.daysUntil(d(2026, 3, 11), today))
    }
}
