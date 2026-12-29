package com.moneytrack.features.onboarding.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.widgets.FormScreen
import com.moneytrack.core.widgets.PrimaryButton

@Composable
fun WelcomeScreen(
    profiles: List<AppProfile>,
    onStart: () -> Unit,
    onSelectProfile: (AppProfile) -> Unit,
    extra: @Composable () -> Unit = {}
) {
    var showAbout by remember { mutableStateOf(false) }
    FormScreen {
        Icon(
            Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            "Selamat datang di\nMoneyTrack",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            "Catat keuangan pribadi & keluarga.\nOffline-first, aman, dan mudah.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        PrimaryButton("Mulai", onStart)
        // Profil yang sudah ada tetap bisa dipakai lagi setelah "Keluar".
        profiles.forEach { profile ->
            OutlinedButton(onClick = { onSelectProfile(profile) }, modifier = Modifier.fillMaxWidth()) {
                Text("Masuk sebagai ${profile.displayName}")
            }
        }
        extra()
        TextButton(onClick = { showAbout = true }) { Text("Tentang aplikasi") }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Tentang MoneyTrack") },
            text = { Text("Aplikasi manajemen keuangan offline-first.\nData tersimpan lokal di perangkat Anda.") },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Tutup") } }
        )
    }
}
