package com.moneytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.moneytrack.app.theme.MoneyTrackTheme
import com.moneytrack.features.dashboard.presentation.DbSmokeTestScreen

/**
 * Entry point KHUSUS untuk DB Smoke Test (Langkah 6) — pengganti lib/main_smoke.dart.
 *
 * Muncul sebagai ikon kedua "MoneyTrack Smoke Test" di launcher. Di Android Studio:
 * Run ▸ Edit Configurations ▸ Launch Options ▸ Launch: Specified Activity ▸ SmokeTestActivity.
 */
class SmokeTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MoneyTrackTheme { DbSmokeTestScreen() } }
    }
}
