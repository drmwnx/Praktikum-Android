package com.moneytrack.features.savings.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.accounts.domain.AccountType
import com.moneytrack.features.accounts.presentation.AccountWithBalance
import com.moneytrack.features.savings.data.GoalWithProgress
import com.moneytrack.features.transactions.presentation.DateDialog
import com.moneytrack.features.transactions.presentation.DropdownPicker
import com.moneytrack.features.transactions.presentation.PickerOption
import com.moneytrack.features.transactions.presentation.formatDate
import com.moneytrack.shared.presentation.BackButton
import com.moneytrack.shared.presentation.EmptyState
import com.moneytrack.shared.presentation.RupiahField
import kotlinx.coroutines.launch

@Composable
private fun GoalProgress(item: GoalWithProgress) {
    val p = item.progress
    LinearProgressIndicator(
        progress = { (p.percentage / 100).toFloat().coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        "${CurrencyFormatter.format(p.current)} / ${CurrencyFormatter.format(p.target)} (${p.percentage.toInt()}%)",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        if (p.isAchieved) "Tercapai" else "Sisa ${CurrencyFormatter.format(p.remaining)}",
        style = MaterialTheme.typography.bodySmall
    )
    Text(
        item.goal.targetDate?.let { "Target: ${formatDate(it)}" } ?: "Tanpa deadline",
        style = MaterialTheme.typography.bodySmall
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsListScreen(
    workspaceId: String, onBack: () -> Unit, onNew: () -> Unit, onOpen: (String) -> Unit,
    vm: SavingsViewModel = viewModel()
) {
    val goals by remember(workspaceId) { vm.watchGoals(workspaceId) }
        .collectAsStateWithLifecycle<List<GoalWithProgress>?>(initialValue = null)
    Scaffold(
        topBar = { TopAppBar(title = { Text("Target Tabungan") }, navigationIcon = { BackButton(onBack) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Target Baru") }
            )
        }
    ) { inner ->
        val list = goals
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
            when {
                list == null -> CircularProgressIndicator()
                list.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Savings,
                    title = "Belum ada target tabungan",
                    subtitle = "Buat target seperti \"Beli Laptop\" dan pantau progresnya."
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AppSpacing.xl, top = AppSpacing.md, end = AppSpacing.xl, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    items(list, key = { it.goal.id }) { item ->
                        Card(onClick = { onOpen(item.goal.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(AppSpacing.lg), verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                Text(item.goal.name, style = MaterialTheme.typography.titleSmall)
                                GoalProgress(item)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsFormScreen(
    workspaceId: String, goalId: String?, onDone: () -> Unit, onArchived: () -> Unit,
    vm: SavingsViewModel = viewModel()
) {
    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf<Long?>(null) }
    var loaded by rememberSaveable { mutableStateOf(goalId == null) }
    var pickDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(goalId) {
        if (goalId != null && !loaded) {
            val goal = vm.find(goalId) ?: return@LaunchedEffect onDone()
            name = goal.name
            target = CurrencyFormatter.format(goal.targetAmount)
            date = goal.targetDate
            loaded = true
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (goalId == null) "Target Baru" else "Edit Target") },
            navigationIcon = { BackButton(onDone) },
            actions = {
                if (goalId != null) {
                    IconButton(onClick = { confirmArchive = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Arsipkan")
                    }
                }
            }
        )
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).imePadding()
                .verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(64) },
                label = { Text("Nama Target") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            RupiahField(target, { target = it }, "Target Nominal")
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.weight(1f)) {
                    Text(date?.let { "Target: ${formatDate(it)}" } ?: "Target tanggal (opsional)")
                }
                if (date != null) {
                    IconButton(onClick = { date = null }) { Icon(Icons.Filled.Close, contentDescription = "Hapus tanggal") }
                }
            }
            ErrorText(error)
            PrimaryButton("Simpan Target", loading = saving || !loaded, onClick = {
                saving = true
                vm.saveGoal(workspaceId, goalId, name, CurrencyFormatter.parse(target) ?: 0L, date) {
                    saving = false
                    if (it == null) onDone() else error = it
                }
            })
        }
    }

    if (pickDate) DateDialog(date ?: System.currentTimeMillis(), onPicked = { date = it }, onDismiss = { pickDate = false })
    if (confirmArchive && goalId != null) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("Arsipkan target?") },
            text = { Text("Target disembunyikan. Transaksi transfernya tetap ada.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmArchive = false
                    vm.archive(goalId) { if (it == null) onArchived() else error = it }
                }) { Text("Arsipkan") }
            },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsDetailScreen(
    workspaceId: String, goalId: String, onBack: () -> Unit, onEdit: () -> Unit,
    vm: SavingsViewModel = viewModel()
) {
    val goals by remember(workspaceId) { vm.watchGoals(workspaceId) }
        .collectAsStateWithLifecycle<List<GoalWithProgress>?>(initialValue = null)
    val item = goals?.firstOrNull { it.goal.id == goalId }
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Detail Target") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (item != null) IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                }
            )
        }
    ) { inner ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                if (goals == null) CircularProgressIndicator() else Text("Target tidak ditemukan")
            }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Text(item.goal.name, style = MaterialTheme.typography.titleLarge)
            GoalProgress(item)
            Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Tambah Kontribusi") }
            Text("Riwayat Kontribusi", style = MaterialTheme.typography.titleSmall)
            ErrorText(error)
            if (item.contributions.isEmpty()) Text("Belum ada kontribusi")
            item.contributions.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(CurrencyFormatter.format(c.amount))
                        Text(
                            formatDate(c.contributionDate) + if (c.transactionId == null) " • tanpa transfer" else " • transfer",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = { deleting = c.id }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Hapus kontribusi")
                    }
                }
            }
        }
    }

    deleting?.let { id ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus kontribusi?") },
            text = { Text("Transaksi transfernya tetap ada. Bila saldo harus kembali, hapus juga dari menu Transaksi.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    vm.deleteContribution(id) { error = it }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }
    if (adding && item != null) {
        ContributionSheet(workspaceId, goalId, vm, onDismiss = { adding = false }) { milestone ->
            adding = false
            if (milestone != null) scope.launch {
                snackbar.showSnackbar(
                    if (milestone == 100) "Selamat! Target \"${item.goal.name}\" tercapai."
                    else "Milestone $milestone% untuk \"${item.goal.name}\" terlewati."
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContributionSheet(
    workspaceId: String, goalId: String, vm: SavingsViewModel,
    onDismiss: () -> Unit, onSaved: (Int?) -> Unit
) {
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    // Default menyala: kontribusi sebaiknya tertaut transfer agar saldo konsisten.
    var transfer by rememberSaveable { mutableStateOf(true) }
    var source by rememberSaveable { mutableStateOf<String?>(null) }
    var destination by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val accounts by remember(workspaceId) { vm.watchAccounts(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<AccountWithBalance>())
    val options = accounts.map {
        PickerOption(
            it.account.id, it.account.name, AccountType.fromCode(it.account.type).icon,
            trailing = CurrencyFormatter.compact(it.balance)
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Text("Tambah Kontribusi", style = MaterialTheme.typography.titleMedium)
            RupiahField(amount, { amount = it }, "Nominal")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pindahkan saldo antar akun (transfer)", Modifier.weight(1f))
                Switch(checked = transfer, onCheckedChange = { transfer = it })
            }
            if (transfer) {
                DropdownPicker("Dari Akun", options, source, {
                    source = it
                    if (destination == it) destination = null
                })
                DropdownPicker("Ke Akun Tabungan", options.filter { it.id != source }, destination, { destination = it })
            }
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(80) },
                label = { Text("Catatan (opsional)") }, modifier = Modifier.fillMaxWidth()
            )
            ErrorText(error)
            PrimaryButton("Simpan Kontribusi", loading = saving, onClick = {
                if (transfer && (source == null || destination == null)) {
                    error = "Pilih akun sumber dan tujuan"
                } else {
                    saving = true
                    vm.addContribution(
                        goalId, CurrencyFormatter.parse(amount) ?: 0L, System.currentTimeMillis(),
                        source.takeIf { transfer }, destination.takeIf { transfer }, note
                    ) { failure, milestone ->
                        saving = false
                        if (failure == null) onSaved(milestone) else error = failure
                    }
                }
            })
        }
    }
}
