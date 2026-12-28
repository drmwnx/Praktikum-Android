package com.moneytrack.domain

import com.moneytrack.features.budgets.domain.BudgetCalculator
import com.moneytrack.features.budgets.domain.BudgetPeriod
import com.moneytrack.features.budgets.domain.BudgetStatus
import com.moneytrack.features.budgets.domain.BudgetUsage
import com.moneytrack.features.budgets.domain.SpendRecord
import com.moneytrack.features.savings.domain.SavingsProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

/** Aturan domain Pertemuan 5 — murni JVM. */
class PlanningDomainTest {
    private fun date(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d) }.timeInMillis
    private fun status(used: Long) = BudgetUsage.calculate(used, 1_000_000).status

    @Test
    fun statusSesuaiAmbang() {
        assertEquals(BudgetStatus.SAFE, status(699_999))
        assertEquals(BudgetStatus.WARNING, status(700_000))
        assertEquals(BudgetStatus.DANGER, status(900_000))
        assertEquals(BudgetStatus.DANGER, status(1_000_000))
        assertEquals(BudgetStatus.OVER, status(1_000_001))
    }

    @Test
    fun nilaiNegatifDanLimitNolAman() {
        assertEquals(0L, BudgetUsage.calculate(-100, 1000).usage)
        assertEquals(0.0, BudgetUsage.calculate(100, 0).percentage, 0.0)
    }

    @Test
    fun pemakaianAdalahPengeluaranBersih() {
        val start = date(2026, 1, 1)
        val end = BudgetPeriod.endOfMonth(start)
        val records = listOf(
            SpendRecord("makan", "expense", 500_000, date(2026, 1, 5)),
            SpendRecord("makan", "expense", 300_000, date(2026, 1, 12)),
            SpendRecord("makan", "refund", 100_000, date(2026, 1, 15)),
            SpendRecord("makan", "expense", 999, date(2026, 2, 1)),
            SpendRecord(null, "transfer", 2_000_000, date(2026, 1, 20)),
            SpendRecord("lain", "expense", 50_000, date(2026, 1, 20))
        )
        assertEquals(700_000L, BudgetCalculator.total(records, start, end, listOf("makan")))
    }

    @Test
    fun periodeBulanan() {
        val end = Calendar.getInstance().apply { timeInMillis = BudgetPeriod.endOfMonth(date(2024, 2, 10)) }
        assertEquals(29, end.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, end.get(Calendar.HOUR_OF_DAY))
        assertEquals("Jan 2026", BudgetPeriod.label(date(2026, 1, 1), date(2026, 1, 31)))
        assertEquals("Jan–Mar 2026", BudgetPeriod.label(date(2026, 1, 1), date(2026, 3, 31)))
    }

    @Test
    fun milestoneTabungan() {
        assertEquals(25, SavingsProgress.crossedMilestone(0, 2_500, 10_000))
        assertEquals(75, SavingsProgress.crossedMilestone(2_500, 8_000, 10_000))
        assertEquals(100, SavingsProgress.crossedMilestone(8_000, 12_000, 10_000))
        assertNull(SavingsProgress.crossedMilestone(2_600, 2_700, 10_000))
    }
}
