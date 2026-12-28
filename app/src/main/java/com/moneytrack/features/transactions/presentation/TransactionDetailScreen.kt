package com.moneytrack.features.transactions.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Account
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.features.transactions.domain.TransactionType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    workspaceId: String,
    id: String,
    onBack: () -> Unit,
    onRefund: (String) -> Unit,
    onOpen: (String) -> Unit,
    vm: TransactionViewModel = viewModel()
) {
    val transaction by remember(id) { vm.watchById(id) }.collectAsStateWithLifecycle<Transaction?>(initialValue = null)
    val accounts by remember(workspaceId) { vm.watchAllAccounts(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Account>())
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())
    var confirmDelete by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val t = transaction
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Transaksi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (t != null && t.deletedAt == null) {
                        if (t.transactionType == TransactionType.EXPENSE) {
                            IconButton(onClick = { onRefund(t.id) }) {
                                Icon(Icons.Filled.Replay, contentDescription = "Refund")
                            }
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Hapus")
                        }
                    } else if (t != null) {
                        IconButton(onClick = { vm.restore(t.id) { error = it } }) {
                            Icon(Icons.Filled.Restore, contentDescription = "Pulihkan")
                        }
                    }
                }
            )
        }
    ) { inner ->
        if (t == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            if (t.deletedAt != null) {
                Text(
                    "Transaksi ini sudah dihapus. Ketuk ikon pulihkan di atas untuk membatalkan.",
                    color = MaterialTheme.colorScheme.error
                )
            }
            ErrorText(error)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(TransactionType.label(t.transactionType), style = MaterialTheme.typography.bodyMedium)
                Text(
                    signedAmount(t.transactionType, t.amount),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(formatDate(t.transactionDate, "EEEE, d MMMM yyyy"), style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
            fun accountName(id: String?) = accounts.firstOrNull { it.id == id }?.name ?: "?"
            Info(if (t.transactionType == TransactionType.TRANSFER) "Dari akun" else "Akun", accountName(t.accountId))
            t.destinationAccountId?.let { Info("Ke akun", accountName(it)) }
            t.categoryId?.let { cid -> Info("Kategori", categories.firstOrNull { it.id == cid }?.name ?: "(sudah dihapus)") }
            t.description?.let { Info("Catatan", it) }
            Info("Dibuat", formatDate(t.createdAt, "d MMM yyyy HH:mm"))
            t.linkedTransactionId?.let { original ->
                OutlinedButton(onClick = { onOpen(original) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Lihat pengeluaran asal")
                }
            }
        }
    }

    if (confirmDelete && t != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus transaksi?") },
            text = {
                Text(
                    "Transaksi disembunyikan dan bisa dipulihkan dari layar ini sebelum Anda keluar." +
                        if (t.transactionType == TransactionType.EXPENSE) {
                            " Refund yang tertaut tidak ikut terhapus — hapus terpisah bila perlu."
                        } else ""
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(t.id) { error = it }
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun Info(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
