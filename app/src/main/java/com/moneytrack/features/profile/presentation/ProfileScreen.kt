package com.moneytrack.features.profile.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.app.router.Routes
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.security.BiometricService
import com.moneytrack.features.backup.presentation.BackupSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    auth: AuthViewModel,
    onNavigate: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val state by auth.state.collectAsStateWithLifecycle()
    val profile = (state as? AuthState.Ready)?.profile ?: return
    val context = LocalContext.current
    var biometric by remember(profile.id) { mutableStateOf(auth.storage.isBiometricEnabled(profile.id)) }
    var confirmLogout by remember { mutableStateOf(false) }

    fun setBiometric(enabled: Boolean) {
        fun save() {
            auth.storage.setBiometricEnabled(profile.id, enabled)
            biometric = enabled
        }
        if (!enabled) {
            save()
            return
        }
        val activity = context as? FragmentActivity
        if (activity == null || !BiometricService.isAvailable(context)) {
            Toast.makeText(context, "Biometrik tidak tersedia di perangkat", Toast.LENGTH_SHORT).show()
        } else {
            BiometricService.authenticate(activity, "Konfirmasi aktifkan biometrik", ::save)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Profil") }, actions = actions) }) { inner ->
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Box(
                Modifier.size(80.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    profile.displayName.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
            HorizontalDivider()
            ListItem(
                leadingContent = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null) },
                headlineContent = { Text("Akun Keuangan") },
                supportingContent = { Text("Kelola akun & saldo awal") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.ACCOUNTS) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Category, contentDescription = null) },
                headlineContent = { Text("Kategori") },
                supportingContent = { Text("Atur kategori pemasukan & pengeluaran") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.CATEGORIES) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Label, contentDescription = null) },
                headlineContent = { Text("Tag") },
                supportingContent = { Text("Kelola label transaksi") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.TAGS) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Handshake, contentDescription = null) },
                headlineContent = { Text("Utang & Piutang") },
                supportingContent = { Text("Catat pinjaman & cicilan") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.DEBTS) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Receipt, contentDescription = null) },
                headlineContent = { Text("Tagihan") },
                supportingContent = { Text("Jatuh tempo & pengingat") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.BILLS) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Repeat, contentDescription = null) },
                headlineContent = { Text("Transaksi Berulang") },
                supportingContent = { Text("Gaji, kos, langganan") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onNavigate(Routes.RECURRING) }
            )
            HorizontalDivider()
            BackupSection(showExport = true, onRestored = { auth.logoutAndForget() })
            HorizontalDivider()
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Fingerprint, contentDescription = null) },
                headlineContent = { Text("Biometrik") },
                supportingContent = { Text("Buka dengan sidik jari / wajah") },
                trailingContent = { Switch(checked = biometric, onCheckedChange = ::setBiometric) }
            )
            ListItem(
                leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                headlineContent = { Text("Kunci Aplikasi") },
                supportingContent = { Text("Minta PIN lagi") },
                modifier = Modifier.clickable { auth.lock() }
            )
            ListItem(
                leadingContent = {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                headlineContent = { Text("Keluar & Lupakan Profil", color = MaterialTheme.colorScheme.error) },
                supportingContent = { Text("Data tetap tersimpan di perangkat") },
                modifier = Modifier.clickable { confirmLogout = true }
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Keluar?") },
            text = { Text("Anda harus memasukkan PIN lagi untuk masuk. Data keuangan TIDAK dihapus.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; auth.logoutAndForget() }) { Text("Keluar") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Batal") } }
        )
    }
}
