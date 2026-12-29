package com.moneytrack.features.debts.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.debts.data.DebtItem
import com.moneytrack.features.debts.domain.DebtKind
import com.moneytrack.features.transactions.presentation.DateDialog
import com.moneytrack.features.transactions.presentation.formatDate
import com.moneytrack.shared.presentation.ConfirmDialog
import com.moneytrack.shared.presentation.PushScreen
import com.moneytrack.shared.presentation.RupiahField

private fun DebtKind.label() = if (this == DebtKind.DEBT) "Utang" else "Piutang"

@Composable
private fun DebtSummary(item: DebtItem) {
    val p = item.progress
    Text(item.party, style = MaterialTheme.typography.titleSmall)
    LinearProgressIndicator(
        progress = { (p.percentage / 100).toFloat() },
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        if (p.isPaidOff) "Lunas • ${CurrencyFormatter.format(p.principal)}"
        else "Sisa ${CurrencyFormatter.format(p.remaining)} dari ${CurrencyFormatter.format(p.principal)}",
        style = MaterialTheme.typography.bodySmall
    )
    item.dueDate?.let { Text("Jatuh tempo: ${formatDate(it)}", style = MaterialTheme.typography.bodySmall) }
}

@Composable
fun DebtListScreen(
    workspaceId: String, onBack: () -> Unit,
    onNew: (DebtKind) -> Unit, onOpen: (DebtKind, String) -> Unit,
    vm: ObligationViewModel = viewModel()
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val kind = DebtKind.entries[tab]
    val items by remember(workspaceId, kind) { vm.debts.watch(workspaceId, kind) }
        .collectAsStateWithLifecycle(initialValue = emptyList<DebtItem>())
    PushScreen("Utang & Piutang", onBack, addLabel = kind.label(), onAdd = { onNew(kind) }) {
        TabRow(selectedTabIndex = tab) {
            DebtKind.entries.forEachIndexed { i, k ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(k.label()) })
            }
        }
        if (items.isEmpty()) Text("Belum ada ${kind.label().lowercase()}.")
        items.forEach { item ->
            Card(onClick = { onOpen(kind, item.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(AppSpacing.lg), verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    DebtSummary(item)
                }
            }
        }
    }
}

@Composable
fun DebtFormScreen(workspaceId: String, kind: DebtKind, onDone: () -> Unit, vm: ObligationViewModel = viewModel()) {
    var party by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf<Long?>(null) }
    var account by rememberSaveable { mutableStateOf<String?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    PushScreen("${kind.label()} Baru", onDone) {
        OutlinedTextField(
            value = party, onValueChange = { party = it.take(64) },
            label = { Text(if (kind == DebtKind.DEBT) "Pinjam dari" else "Dipinjamkan ke") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        RupiahField(amount, { amount = it }, "Pokok")
        OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
            Text(due?.let { "Jatuh tempo: ${formatDate(it)}" } ?: "Jatuh tempo (opsional)")
        }
        AccountPicker(
            vm, workspaceId,
            label = if (kind == DebtKind.DEBT) "Uang masuk ke akun" else "Uang keluar dari akun",
            selected = account, onSelected = { account = it },
            noneLabel = "Jangan ubah saldo (catat saja)"
        )
        OutlinedTextField(
            value = note, onValueChange = { note = it.take(100) },
            label = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth()
        )
        ErrorText(error)
        PrimaryButton("Simpan", loading = saving, onClick = {
            saving = true
            vm.run({ saving = false; if (it == null) onDone() else error = it }) {
                debts.create(workspaceId, kind, party, CurrencyFormatter.parse(amount) ?: 0L, due, note, account)
            }
        })
    }
    if (pickDate) DateDialog(due ?: System.currentTimeMillis(), onPicked = { due = it }, onDismiss = { pickDate = false })
}

@Composable
fun DebtDetailScreen(
    workspaceId: String, kind: DebtKind, id: String, onBack: () -> Unit,
    vm: ObligationViewModel = viewModel()
) {
    val items by remember(workspaceId, kind) { vm.debts.watch(workspaceId, kind) }
        .collectAsStateWithLifecycle<List<DebtItem>?>(initialValue = null)
    val item = items?.firstOrNull { it.id == id }
    var amount by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    PushScreen("Detail ${kind.label()}", onBack) {
        if (item == null) {
            Text(if (items == null) "Memuat…" else "Data tidak ditemukan")
            return@PushScreen
        }
        DebtSummary(item)
        item.note?.let { Text(it) }
        if (!item.progress.isPaidOff) {
            HorizontalDivider()
            RupiahField(amount, { amount = it }, "Nominal cicilan")
            AccountPicker(
                vm, workspaceId, if (kind == DebtKind.DEBT) "Bayar dari akun" else "Terima ke akun",
                account, { account = it }
            )
            PrimaryButton(if (kind == DebtKind.DEBT) "Bayar Cicilan" else "Terima Cicilan", loading = saving, onClick = {
                val source = account
                if (source == null) {
                    error = "Pilih akun"
                } else {
                    saving = true
                    error = null
                    vm.run({ saving = false; if (it == null) amount = "" else error = it }) {
                        debts.pay(
                            workspaceId, kind, id, CurrencyFormatter.parse(amount) ?: 0L,
                            source, System.currentTimeMillis()
                        )
                    }
                }
            })
        }
        ErrorText(error)
        Text("Riwayat Pembayaran", style = MaterialTheme.typography.titleSmall)
        if (item.payments.isEmpty()) Text("Belum ada pembayaran")
        item.payments.forEach {
            Text("${formatDate(it.paymentDate)} • ${CurrencyFormatter.format(it.amount)}")
        }
        TextButton(onClick = { confirmArchive = true }) { Text("Arsipkan") }
    }
    if (confirmArchive) ConfirmDialog(
        "Arsipkan ${kind.label().lowercase()}?", "Transaksi kas yang sudah tercatat tetap ada.", "Arsipkan",
        onConfirm = { vm.run({ if (it == null) onBack() else error = it }) { debts.archive(kind, id) } },
        onDismiss = { confirmArchive = false }
    )
}
