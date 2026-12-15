package com.moneytrack.features.accounts.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppRadius
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Account
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.features.accounts.domain.AccountType
import com.moneytrack.features.accounts.domain.BalanceCalculator
import com.moneytrack.shared.presentation.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(
    workspaceId: String,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onEdit: (String) -> Unit,
    vm: AccountViewModel = viewModel()
) {
    val flow = remember(workspaceId) { vm.watchActive(workspaceId) }
    // null = masih memuat (beda dengan list kosong = belum ada akun)
    val accounts by flow.collectAsStateWithLifecycle<List<Account>?>(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Akun Keuangan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Akun Baru") }
            )
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            val list = accounts
            when {
                list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                list.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "Belum ada akun",
                    subtitle = "Tambahkan akun pertama Anda — tunai, bank, atau e-wallet.",
                    action = {
                        Button(onClick = onNew) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Tambah Akun", modifier = Modifier.padding(start = AppSpacing.sm))
                        }
                    }
                )
                else -> AccountList(list, onEdit)
            }
        }
    }
}

@Composable
private fun AccountList(accounts: List<Account>, onEdit: (String) -> Unit) {
    // Pertemuan 4: isi `entries` dari transaksi supaya saldo ikut berubah.
    // Untuk sekarang belum ada transaksi → total = jumlah saldo awal.
    val total = BalanceCalculator.computeTotal(
        openingBalances = accounts.associate { it.id to it.openingBalance },
        entries = emptyList()
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = AppSpacing.xl, top = AppSpacing.xl, end = AppSpacing.xl, bottom = 100.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        item { TotalBalanceCard(total) }
        item {
            Text(
                "Daftar Akun",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = AppSpacing.md)
            )
        }
        items(accounts, key = { it.id }) { account ->
            AccountCard(account, onClick = { onEdit(account.id) })
        }
    }
}

@Composable
private fun TotalBalanceCard(total: Long) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(cs.primary, cs.secondary)),
                RoundedCornerShape(AppRadius.lg)
            )
            .padding(AppSpacing.xl)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Text("Total Saldo", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimary.copy(alpha = 0.85f))
            Text(
                CurrencyFormatter.format(total),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountCard(account: Account, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val type = AccountType.fromCode(account.type)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Row(
            Modifier.padding(AppSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Box(
                Modifier.size(44.dp).background(cs.primary.copy(alpha = 0.12f), RoundedCornerShape(AppRadius.md)),
                contentAlignment = Alignment.Center
            ) {
                Icon(type.icon, contentDescription = null, tint = cs.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    account.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(type.label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Text(
                CurrencyFormatter.format(account.openingBalance),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
