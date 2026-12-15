package com.moneytrack.utils

import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.utils.RupiahInputFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun formatPenuh() {
        assertEquals("Rp 0", CurrencyFormatter.format(0))
        assertEquals("Rp 999", CurrencyFormatter.format(999))
        assertEquals("Rp 1.000", CurrencyFormatter.format(1_000))
        assertEquals("Rp 1.000.000", CurrencyFormatter.format(1_000_000))
        assertEquals("-Rp 5.000", CurrencyFormatter.format(-5_000))
    }

    @Test
    fun formatCompact() {
        assertEquals("Rp 500", CurrencyFormatter.compact(500))
        assertEquals("Rp 12 rb", CurrencyFormatter.compact(12_000))
        assertEquals("Rp 1,5 jt", CurrencyFormatter.compact(1_500_000))
        assertEquals("Rp 2 jt", CurrencyFormatter.compact(2_000_000))
        assertEquals("Rp 1 M", CurrencyFormatter.compact(1_000_000_000))
        assertEquals("-Rp 1,5 jt", CurrencyFormatter.compact(-1_500_000))
    }

    @Test
    fun parseMembuangSemuaNonDigit() {
        assertEquals(1_000_000L, CurrencyFormatter.parse("Rp 1.000.000"))
        assertEquals(12L, CurrencyFormatter.parse("abc12"))
        assertNull(CurrencyFormatter.parse("Rp "))
        assertNull(CurrencyFormatter.parse(""))
    }

    @Test
    fun inputFormatterBekerjaInkremental() {
        // Buktikan formatter bekerja saat user mengetik 1 → 12 → 1200 → 12000 (Tugas 1 poin 2)
        assertEquals("Rp 1", RupiahInputFormatter.format("1"))
        assertEquals("Rp 12", RupiahInputFormatter.format("Rp 12"))
        assertEquals("Rp 1.200", RupiahInputFormatter.format("Rp 1200"))
        assertEquals("Rp 12.000", RupiahInputFormatter.format("Rp 12000"))
    }

    @Test
    fun inputFormatterSaatBackspace() {
        // Backspace dari "Rp 12.000" menghasilkan teks "Rp 12.00" → harus jadi "Rp 1.200"
        assertEquals("Rp 1.200", RupiahInputFormatter.format("Rp 12.00"))
    }

    @Test
    fun inputFormatterKosongDanNol() {
        assertEquals("", RupiahInputFormatter.format(""))
        assertEquals("", RupiahInputFormatter.format("Rp "))
        assertEquals("Rp 5", RupiahInputFormatter.format("Rp 05"))
    }

    @Test
    fun inputFormatterTidakOverflow() {
        val hasil = RupiahInputFormatter.format("9".repeat(30))
        assertEquals("Rp 999.999.999.999.999", hasil)
    }
}
