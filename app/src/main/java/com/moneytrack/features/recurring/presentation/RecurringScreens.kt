package com.moneytrack.features.recurring.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.RecurringRule
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.debts.domain.DebtCategories
import com.moneytrack.features.debts.presentation.AccountPicker
import com.moneytrack.features.debts.presentation.ObligationViewModel
import com.moneytrack.features.recurring.data.RecurringTemplate
import com.moneytrack.features.recurring.domain.RecurringFrequency
import com.moneytrack.features.transactions.presentation.DateDialog
import com.moneytrack.features.transactions.presentation.DropdownPicker
import com.moneytrack.features.transactions.presentation.PickerOption
import com.moneytrack.features.transactions.presentation.formatDate
import com.moneytrack.features.transactions.presentation.signedAmount
import com.moneytrack.shared.presentation.ConfirmDialog
import com.moneytrack.shared.presentation.PushScreen
import com.moneytrack.shared.presentation.RupiahField

@Composable
fun RecurringListScreen(
    workspaceId: String, onBack: () -> Unit, onNew: () -> Unit,
    vm: ObligationViewModel = viewModel()
) {
    val rules by remember(workspaceId) { vm.recurring.watch(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<RecurringRule>())
    var deleting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    PushScreen("Transaksi Berulang", onBack, addLabel = "Aturan", onAdd = onNew) {
        ErrorText(error)
        if (rules.isEmpty()) Text("Belum ada jadwal. Cocok untuk gaji, kos, atau langganan.")
        rules.forEach { rule ->
            val template = RecurringTemplate.fromJson(rule.transactionTemplate)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(AppSpacing.lg), verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(rule.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Switch(checked = rule.isActive, onCheckedChange = { on ->
                            vm.run({ error = it }) { recurring.setActive(rule.id, on) }
                        })
                    }
                    Text(
                        "${RecurringFrequency.label(rule.frequency)} • Berikutnya: ${formatDate(rule.nextRunAt)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    template?.let { Text(signedAmount(it.type, it.amount)) }
                    TextButton(onClick = { deleting = rule.id }) { Text("Hapus") }
                }
            }
        }
    }
    deleting?.let { id ->
        ConfirmDialog(
            "Hapus jadwal?", "Transaksi yang sudah dibuat tetap ada.", "Hapus",
            onConfirm = { vm.run({ error = it }) { recurring.delete(id) } },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecurringFormScreen(workspaceId: String, onDone: () -> Unit, vm: ObligationViewModel = viewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("expense") }
    var frequency by rememberSaveable { mutableStateOf(RecurringFrequency.MONTHLY) }
    var account by rememberSaveable { mutableStateOf<String?>(null) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var start by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var pickDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())
    LaunchedEffect(workspaceId) { vm.ensureSeeded(workspaceId) }

    PushScreen("Jadwal Baru", onDone) {
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(100) },
            label = { Text("Nama (mis. Bayar Kos)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            listOf("expense" to "Pengeluaran", "income" to "Pemasukan").forEach { (value, label) ->
                FilterChip(selected = type == value, onClick = { type = value; category = null }, label = { Text(label) })
            }
        }
        RupiahField(amount, { amount = it }, "Nominal")
        AccountPicker(vm, workspaceId, "Akun", account, { account = it })
        DropdownPicker(
            label = "Kategori",
            options = categories.filter { it.type == type && !(it.isSystem && it.name in DebtCategories.all) }.map {
                PickerOption(it.id, it.name, CategoryIcons.fromName(it.icon), tint = CategoryColors.fromValue(it.color))
            },
            selectedId = category,
            onSelected = { category = it }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            RecurringFrequency.all.forEach {
                FilterChip(selected = frequency == it, onClick = { frequency = it }, label = { Text(RecurringFrequency.label(it)) })
            }
        }
        OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Mulai: ${formatDate(start)}")
        }
        Text("Jika tanggal mulai sudah lewat, transaksi yang tertinggal langsung dibuat.", style = MaterialTheme.typography.bodySmall)
        ErrorText(error)
        PrimaryButton("Simpan Jadwal", loading = saving, onClick = {
            val from = account
            val kind = category
            if (from == null || kind == null) {
                error = "Pilih akun dan kategori"
            } else {
                saving = true
                vm.run({ saving = false; if (it == null) onDone() else error = it }) {
                    recurring.create(
                        workspaceId, name,
                        RecurringTemplate(from, kind, type, CurrencyFormatter.parse(amount) ?: 0L),
                        frequency, start
                    )
                    processDue(workspaceId)
                }
            }
        })
    }
    if (pickDate) DateDialog(start, onPicked = { start = it }, onDismiss = { pickDate = false })
}
