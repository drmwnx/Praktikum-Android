package com.moneytrack.app.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Theme utama aplikasi MoneyTrack (Material 3) sesuai
 * MoneyTrack Development Blueprint §7.
 *
 * - [LightScheme] : tema terang (default modul)
 * - [DarkScheme]  : varian gelap (Tugas 2)
 *
 * Keduanya mengambil nilai dari [AppColors] supaya warna selalu konsisten.
 */
private val LightScheme: ColorScheme = lightColorScheme(
    primary = AppColors.primary, onPrimary = Color.White,
    secondary = AppColors.secondary, onSecondary = Color.White,
    error = AppColors.danger, onError = Color.White,
    background = AppColors.background, onBackground = AppColors.textPrimary,
    surface = AppColors.surface, onSurface = AppColors.textPrimary,
    surfaceVariant = AppColors.background, onSurfaceVariant = AppColors.textSecondary,
    outline = AppColors.border, outlineVariant = AppColors.border,
    surfaceContainerLowest = AppColors.surface, surfaceContainerLow = AppColors.surface,
    surfaceContainer = AppColors.surface, surfaceContainerHigh = AppColors.surface,
    surfaceContainerHighest = AppColors.surface
)

private val DarkScheme: ColorScheme = darkColorScheme(
    primary = AppColors.primaryDark, onPrimary = AppColors.backgroundDark,
    secondary = AppColors.secondaryDark, onSecondary = AppColors.backgroundDark,
    error = AppColors.dangerDark, onError = AppColors.backgroundDark,
    background = AppColors.backgroundDark, onBackground = AppColors.textPrimaryDark,
    surface = AppColors.surfaceDark, onSurface = AppColors.textPrimaryDark,
    surfaceVariant = AppColors.backgroundDark, onSurfaceVariant = AppColors.textSecondaryDark,
    outline = AppColors.borderDark, outlineVariant = AppColors.borderDark,
    surfaceContainerLowest = AppColors.surfaceDark, surfaceContainerLow = AppColors.surfaceDark,
    surfaceContainer = AppColors.surfaceDark, surfaceContainerHigh = AppColors.surfaceDark,
    surfaceContainerHighest = AppColors.surfaceDark
)

/** Radius: input [extraSmall]=12, card [medium]=16 (lihat [AppRadius]). */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadius.md),
    small = RoundedCornerShape(AppRadius.sm),
    medium = RoundedCornerShape(AppRadius.lg),
    large = RoundedCornerShape(AppRadius.lg),
    extraLarge = RoundedCornerShape(AppRadius.xl)
)

/** Ukuran & bentuk tombol utama: tinggi 52dp, radius 12 (control height blueprint). */
object AppControl {
    val Height = 52.dp
    val Shape = RoundedCornerShape(AppRadius.md)
}

@Composable
fun MoneyTrackTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme() // Tugas 2: ikuti pengaturan perangkat
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        shapes = AppShapes,
        content = content
    )
}
