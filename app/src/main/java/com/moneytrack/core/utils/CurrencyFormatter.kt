package com.moneytrack.core.utils

import java.util.Locale

/**
 * Utility format Rupiah.
 *
 * Blueprint §9: nominal disimpan sebagai INTEGER rupiah utuh — tanpa desimal.
 * Rp 1.000 = 1000, bukan 1000.00. Karena itu semua nominal bertipe [Long].
 *
 * Pemisah ribuan ditulis manual (titik) supaya hasilnya SAMA di semua
 * perangkat dan versi Android, tidak bergantung pada data locale perangkat.
 */
object CurrencyFormatter {

    /** Format penuh: `Rp 1.000.000`, negatif: `-Rp 5.000`. */
    fun format(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        return "${sign}Rp ${group(amount.toString().removePrefix("-"))}"
    }

    /**
     * Format ringkas untuk kartu kecil / sumbu grafik: `Rp 1,5 jt`, `Rp 12 rb`, `Rp 2 M`.
     */
    fun compact(amount: Long): String {
        val abs = if (amount < 0) -amount else amount
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> "${sign}Rp ${oneDecimal(abs / 1_000_000_000.0)} M"
            abs >= 1_000_000L -> "${sign}Rp ${oneDecimal(abs / 1_000_000.0)} jt"
            abs >= 1_000L -> "${sign}Rp ${String.format(Locale.US, "%.0f", abs / 1_000.0)} rb"
            else -> "$sign${format(abs)}"
        }
    }

    /**
     * Ubah isian user menjadi bilangan bulat: buang semua yang bukan angka.
     * Contoh: `"Rp 1.000.000"` → `1000000`. Return null kalau tidak ada angka.
     */
    fun parse(text: String): Long? {
        val digits = text.filter { it in '0'..'9' }
        if (digits.isEmpty()) return null
        return digits.toLongOrNull()
    }

    private fun group(digits: String): String =
        digits.reversed().chunked(3).joinToString(".").reversed()

    /** Satu angka desimal dengan koma, tanpa ",0" di belakang: 1.0 → "1", 1.5 → "1,5". */
    private fun oneDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value).removeSuffix(".0").replace('.', ',')
}
