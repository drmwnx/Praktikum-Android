package com.moneytrack.app.theme

import androidx.compose.ui.graphics.Color

/**
 * Design token warna MoneyTrack.
 *
 * Sumber: MoneyTrack Development Blueprint §7.2
 * Semua warna di aplikasi HARUS mengambil dari object ini,
 * tidak boleh hardcode di composable.
 */
object AppColors {
    // --- Brand ---
    val primary = Color(0xFF2563EB)   // Biru — aksi utama
    val secondary = Color(0xFF6366F1) // Indigo — aksen

    // --- Semantic ---
    val success = Color(0xFF16A34A) // Hijau — pemasukan, aman
    val danger = Color(0xFFDC2626)  // Merah — pengeluaran, error
    val warning = Color(0xFFF59E0B) // Amber — peringatan

    // --- Surface ---
    val background = Color(0xFFF8FAFC) // Background screen
    val surface = Color(0xFFFFFFFF)    // Card, dialog

    // --- Text ---
    val textPrimary = Color(0xFF0F172A)
    val textSecondary = Color(0xFF64748B)
    val textDisabled = Color(0xFF94A3B8)

    // --- Border ---
    val border = Color(0xFFE2E8F0)

    // ===========================================================
    // Dark mode (Tugas 2) — varian gelap dari token di atas
    // ===========================================================

    // --- Brand (dinaikkan terangnya supaya kontras di background gelap) ---
    val primaryDark = Color(0xFF60A5FA)
    val secondaryDark = Color(0xFF818CF8)

    // --- Semantic ---
    val successDark = Color(0xFF4ADE80)
    val dangerDark = Color(0xFFF87171)
    val warningDark = Color(0xFFFBBF24)

    // --- Surface ---
    val backgroundDark = Color(0xFF0F172A)
    val surfaceDark = Color(0xFF1E293B)

    // --- Text ---
    val textPrimaryDark = Color(0xFFF1F5F9)
    val textSecondaryDark = Color(0xFF94A3B8)
    val textDisabledDark = Color(0xFF64748B)

    // --- Border ---
    val borderDark = Color(0xFF334155)
}
