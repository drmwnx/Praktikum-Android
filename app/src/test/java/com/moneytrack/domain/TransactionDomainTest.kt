package com.moneytrack.domain

import com.moneytrack.features.accounts.domain.BalanceCalculator
import com.moneytrack.features.transactions.domain.TransactionEntry
import com.moneytrack.features.transactions.domain.TransactionSummary
import com.moneytrack.features.transactions.domain.TransactionType
import com.moneytrack.features.transactions.domain.TransactionValidator
import com.moneytrack.features.transactions.domain.endOfDay
import com.moneytrack.features.transactions.domain.startOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Aturan domain Pertemuan 4 — murni JVM. */
class TransactionDomainTest {
    private fun validate(type: String, amount: Long, dest: String? = null, cat: String? = null, link: String? = null) =
        TransactionValidator.validate(type, amount, "A", dest, cat, link)

    @Test
    fun nominalNolDitolak() = assertNotNull(validate(TransactionType.EXPENSE, 0, cat = "c"))

    @Test
    fun transferButuhTujuanYangBerbeda() {
        assertNotNull(validate(TransactionType.TRANSFER, 10))
        assertNotNull(validate(TransactionType.TRANSFER, 10, dest = "A"))
        assertNull(validate(TransactionType.TRANSFER, 10, dest = "B"))
    }

    @Test
    fun kategoriDanTautanWajib() {
        assertNotNull(validate(TransactionType.EXPENSE, 10))
        assertNotNull(validate(TransactionType.REFUND, 10))
        assertNull(validate(TransactionType.REFUND, 10, link = "x"))
    }

    @Test
    fun penyesuaianBolehNegatifTapiTidakNol() {
        assertNull(validate(TransactionType.ADJUSTMENT, -50_000))
        assertNotNull(validate(TransactionType.ADJUSTMENT, 0))
        assertNotNull(validate(TransactionType.INCOME, -1, cat = "c"))
    }

    @Test
    fun totalRefundTidakBolehMelebihiPengeluaran() {
        fun refund(amount: Long, existing: Long) =
            TransactionValidator.validateRefund(amount, 100_000, existing, TransactionType.EXPENSE, false)
        assertNull(refund(50_000, 30_000))
        assertNull(refund(70_000, 30_000))
        assertNotNull(refund(80_000, 30_000))
    }

    @Test
    fun ringkasanRefundMengurangiBebanBukanPemasukan() {
        val entries = listOf(
            TransactionEntry("1", "A", type = TransactionType.EXPENSE, amount = 100_000),
            TransactionEntry("2", "A", type = TransactionType.REFUND, amount = 30_000),
            TransactionEntry("3", "A", "B", TransactionType.TRANSFER, 5_000)
        )
        val s = TransactionSummary.from(entries)
        assertEquals(0L, s.totalIncome)
        assertEquals(70_000L, s.netExpense)
        assertEquals(930_000L, BalanceCalculator.compute("A", 1_005_000, entries))
    }

    @Test
    fun penyesuaianNegatifMengurangiSaldo() {
        val entries = listOf(TransactionEntry("1", "A", type = TransactionType.ADJUSTMENT, amount = -50_000))
        assertEquals(4_950_000L, BalanceCalculator.compute("A", 5_000_000, entries))
    }

    @Test
    fun rentangTanggalMencakupSeharian() {
        val now = 1_800_000_000_000L
        assertEquals(86_400_000L - 1, endOfDay(now) - startOfDay(now))
    }
}
