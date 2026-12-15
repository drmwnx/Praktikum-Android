package com.moneytrack.domain

import com.moneytrack.features.accounts.domain.BalanceCalculator
import com.moneytrack.features.transactions.domain.TransactionEntry
import com.moneytrack.features.transactions.domain.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit test murni JVM — tidak butuh emulator. Jalankan: klik kanan file ▸ Run. */
class BalanceCalculatorTest {

    @Test
    fun saldoAwalSajaTanpaTransaksi() {
        val balance = BalanceCalculator.compute("A", 100_000, emptyList())
        assertEquals(100_000L, balance)
    }

    @Test
    fun incomeMenambahSaldo() {
        val entries = listOf(TransactionEntry("1", "A", type = TransactionType.INCOME, amount = 50_000))
        assertEquals(50_000L, BalanceCalculator.compute("A", 0, entries))
    }

    @Test
    fun expenseMengurangiSaldo() {
        val entries = listOf(TransactionEntry("1", "A", type = TransactionType.EXPENSE, amount = 30_000))
        assertEquals(70_000L, BalanceCalculator.compute("A", 100_000, entries))
    }

    @Test
    fun transferMengurangiSumberDanMenambahTujuan() {
        val entries = listOf(
            TransactionEntry("1", "A", destinationAccountId = "B", type = TransactionType.TRANSFER, amount = 40_000)
        )
        assertEquals(60_000L, BalanceCalculator.compute("A", 100_000, entries))
        assertEquals(40_000L, BalanceCalculator.compute("B", 0, entries))
    }

    @Test
    fun totalTidakBerubahSetelahTransfer() {
        val entries = listOf(
            TransactionEntry("1", "A", destinationAccountId = "B", type = TransactionType.TRANSFER, amount = 40_000)
        )
        val total = BalanceCalculator.computeTotal(mapOf("A" to 100_000L, "B" to 0L), entries)
        assertEquals(100_000L, total)
    }

    @Test
    fun transaksiSoftDeletedDiabaikan() {
        val entries = listOf(
            TransactionEntry("1", "A", type = TransactionType.EXPENSE, amount = 50_000, isDeleted = true)
        )
        assertEquals(100_000L, BalanceCalculator.compute("A", 100_000, entries))
    }

    // ---- Tambahan di luar modul: kasus tepi yang penting untuk Pertemuan 4 ----

    @Test
    fun refundDanAdjustmentMenambahSaldo() {
        val entries = listOf(
            TransactionEntry("1", "A", type = TransactionType.REFUND, amount = 10_000),
            TransactionEntry("2", "A", type = TransactionType.ADJUSTMENT, amount = 5_000)
        )
        assertEquals(15_000L, BalanceCalculator.compute("A", 0, entries))
    }

    @Test
    fun transaksiAkunLainTidakMempengaruhi() {
        val entries = listOf(TransactionEntry("1", "B", type = TransactionType.EXPENSE, amount = 99_000))
        assertEquals(100_000L, BalanceCalculator.compute("A", 100_000, entries))
    }

    @Test
    fun totalMenghitungIncomeDanExpenseTapiMengabaikanYangDihapus() {
        val entries = listOf(
            TransactionEntry("1", "A", type = TransactionType.INCOME, amount = 200_000),
            TransactionEntry("2", "B", type = TransactionType.EXPENSE, amount = 50_000),
            TransactionEntry("3", "B", type = TransactionType.EXPENSE, amount = 999_000, isDeleted = true)
        )
        val total = BalanceCalculator.computeTotal(mapOf("A" to 100_000L, "B" to 100_000L), entries)
        assertEquals(350_000L, total)
    }

    @Test
    fun nominalBesarDiAtas2MiliarTidakOverflow() {
        val entries = listOf(TransactionEntry("1", "A", type = TransactionType.INCOME, amount = 3_000_000_000L))
        assertEquals(3_000_000_000L, BalanceCalculator.compute("A", 0, entries))
    }
}
