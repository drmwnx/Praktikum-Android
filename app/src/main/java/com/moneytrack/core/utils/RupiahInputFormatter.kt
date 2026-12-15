package com.moneytrack.core.utils

/**
 * Pemformat isian Rupiah saat user mengetik (padanan `TextInputFormatter` di Flutter).
 *
 * Input `1` → `Rp 1`, `12000` → `Rp 12.000`.
 * Backspace dari `Rp 12.000` → teks jadi `Rp 12.00` → diformat ulang `Rp 1.200`.
 *
 * Ini FORMATTER, bukan validator: ia hanya merapikan tampilan. Validasi nilai
 * (wajib diisi, tidak negatif) tetap dilakukan saat submit.
 */
object RupiahInputFormatter {
    /** Batas 15 digit supaya tidak pernah melewati batas [Long]. */
    private const val MAX_DIGITS = 15

    fun format(input: String): String {
        val digits = input.filter { it in '0'..'9' }.take(MAX_DIGITS)
        val amount = CurrencyFormatter.parse(digits) ?: return ""
        return CurrencyFormatter.format(amount)
    }
}
