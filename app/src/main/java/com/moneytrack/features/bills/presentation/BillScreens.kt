package com.moneytrack.features.bills.presentation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.BillRow
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.bills.domain.BillDates
import com.moneytrack.features.bills.domain.BillState
import com.moneytrack.features.debts.presentation.AccountPicker
import com.moneytrack.features.debts.presentation.ObligationViewModel
import com.moneytrack.features.transactions.presentation.DateDialog
import com.moneytrack.features.transactions.presentation.formatDate
import com.moneytrack.shared.presentation.ConfirmDialog
import com.moneytrack.shared.presentation.PushScreen
import com.moneytrack.shared.presentation.RupiahField

@Composable
fun BillListScreen(
    workspaceId: String, onBack: () -> Unit, onNew: () -> Unit, onEdit: (String) -> Unit,
    vm: ObligationViewModel = viewModel()
) {
    val rows by remember(workspaceId) { vm.bills.watch(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<BillRow>())
    var paying by rememberSaveable { mutableStateOf<String?>(null) }
    var account by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    // Android 13+ butuh izin untuk menampilkan notifikasi.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    PushScreen("Tagihan", onBack, addLabel = "Tagihan", onAdd = onNew) {
        if (rows.isEmpty()) Text("Belum ada tagihan.")
        val now = System.currentTimeMillis()
        rows.sortedBy { it.paid }.forEach { row ->
            val bill = row.bill
            val state = BillDates.state(row.paid, bill.dueDate, now)
            val days = BillDates.daysUntil(bill.dueDate, now)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(AppSpacing.lg), verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Text(bill.title, style = MaterialTheme.typography.titleSmall)
                    Text("${CurrencyFormatter.format(bill.amount)} • ${formatDate(bill.dueDate)}")
                    Text(
                        when {
                            state == BillState.PAID -> "Lunas"
                            state == BillState.OVERDUE -> "${-days} hari terlambat"
                            days == 0L -> "Jatuh tempo hari ini"
                            else -> "Jatuh tempo $days hari lagi"
                        },
                        color = if (state == BillState.OVERDUE) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                    bill.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        if (!row.paid) {
                            Button(onClick = { paying = bill.id; error = null }) { Text("Bayar") }
                        }
                        TextButton(onClick = { onEdit(bill.id) }) { Text(if (row.paid) "Hapus" else "Ubah") }
                    }
                }
            }
        }
    }

    paying?.let { billId ->
        AlertDialog(
            onDismissRequest = { paying = null },
            title = { Text("Bayar tagihan") },
            text = {
                Column {
                    AccountPicker(vm, workspaceId, "Bayar dari akun", account, { account = it })
                    ErrorText(error)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving && account != null, onClick = {
                    val source = account ?: return@TextButton
                    saving = true
                    vm.run({ saving = false; if (it == null) paying = null else error = it }) {
                        bills.pay(billId, source, System.currentTimeMillis())
                    }
                }) { Text("Bayar Sekarang") }
            },
            dismissButton = { TextButton(onClick = { paying = null }) { Text("Batal") } }
        )
    }
}

@Composable
fun BillFormScreen(workspaceId: String, billId: String?, onDone: () -> Unit, vm: ObligationViewModel = viewModel()) {
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var paid by rememberSaveable { mutableStateOf(false) }
    var loaded by rememberSaveable { mutableStateOf(billId == null) }
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(billId) {
        if (billId != null && !loaded) {
            val row = vm.bills.find(billId) ?: return@LaunchedEffect onDone()
            title = row.bill.title
            amount = CurrencyFormatter.format(row.bill.amount)
            notes = row.bill.notes.orEmpty()
            due = row.bill.dueDate
            paid = row.paid
            loaded = true
        }
    }

    PushScreen(if (billId == null) "Tagihan Baru" else "Ubah Tagihan", onDone) {
        OutlinedTextField(
            value = title, onValueChange = { title = it.take(100) }, enabled = !paid,
            label = { Text("Judul Tagihan") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        RupiahField(amount, { if (!paid) amount = it }, "Nominal")
        OutlinedButton(onClick = { pickDate = true }, enabled = !paid, modifier = Modifier.fillMaxWidth()) {
            Text("Jatuh tempo: ${formatDate(due)}")
        }
        OutlinedTextField(
            value = notes, onValueChange = { notes = it.take(200) }, enabled = !paid,
            label = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth()
        )
        ErrorText(error)
        if (!paid) PrimaryButton("Simpan", loading = saving || !loaded, onClick = {
            saving = true
            vm.run({ saving = false; if (it == null) onDone() else error = it }) {
                bills.save(workspaceId, billId, title, CurrencyFormatter.parse(amount) ?: 0L, due, notes)
            }
        })
        if (billId != null) TextButton(onClick = { confirmDelete = true }) { Text("Hapus tagihan") }
    }
    if (pickDate) DateDialog(due, onPicked = { due = it }, onDismiss = { pickDate = false })
    if (confirmDelete && billId != null) ConfirmDialog(
        "Hapus tagihan?", "Transaksi pembayaran (bila ada) tetap tersimpan.", "Hapus",
        onConfirm = { vm.run({ if (it == null) onDone() else error = it }) { bills.delete(billId) } },
        onDismiss = { confirmDelete = false }
    )
}
