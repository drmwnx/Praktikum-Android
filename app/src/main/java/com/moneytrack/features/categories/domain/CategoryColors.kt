package com.moneytrack.features.categories.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Palet warna untuk kategori & tag.
 * Disimpan sebagai ARGB Int di DB (kolom `color`).
 */
object CategoryColors {
    val palette: List<Color> = listOf(
        Color(0xFFEF4444), // red
        Color(0xFFF97316), // orange
        Color(0xFFF59E0B), // amber
        Color(0xFFEAB308), // yellow
        Color(0xFF84CC16), // lime
        Color(0xFF22C55E), // green
        Color(0xFF10B981), // emerald
        Color(0xFF14B8A6), // teal
        Color(0xFF06B6D4), // cyan
        Color(0xFF0EA5E9), // sky
        Color(0xFF3B82F6), // blue
        Color(0xFF6366F1), // indigo
        Color(0xFF8B5CF6), // violet
        Color(0xFFA855F7), // purple
        Color(0xFFD946EF), // fuchsia
        Color(0xFFEC4899), // pink
        Color(0xFF64748B), // slate
        Color(0xFF78716C), // stone
    )

    private val fallback = Color(0xFF64748B)

    /** Nilai ARGB dari DB → [Color]. Null → abu-abu slate. */
    fun fromValue(value: Int?): Color = if (value == null) fallback else Color(value)

    /** Warna bawaan yang stabil untuk sebuah nama (hash → indeks palet). */
    fun defaultFor(categoryName: String?): Int {
        if (categoryName == null) return palette.first().toArgb()
        return palette[Math.floorMod(categoryName.hashCode(), palette.size)].toArgb()
    }
}
