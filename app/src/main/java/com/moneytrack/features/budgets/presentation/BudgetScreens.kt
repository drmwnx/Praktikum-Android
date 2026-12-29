package com.moneytrack.features.budgets.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.budgets.data.BudgetWithUsage
import com.moneytrack.features.budgets.domain.BudgetPeriod
import com.moneytrack.features.budgets.domain.BudgetUsage
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.debts.domain.DebtCategories
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.transactions.presentation.DropdownPicker
import com.moneytrack.features.transactions.presentation.PickerOption
import com.moneytrack.shared.presentation.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetListScreen(
    workspaceId: String,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onSavings: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    vm: BudgetViewModel = viewModel()
) {
    val budgets by remember(workspaceId) { vm.watch(workspaceId) }
        .collectAsStateWithLifecycle<List<BudgetWithUsage>?>(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Anggaran") },
                actions = {
                    IconButton(onClick = onSavings) {
                        Icon(Icons.Outlined.Savings, contentDescription = "Target Tabungan")
                    }
                    actions()
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Budget") }
            )
        }
    ) { inner ->
        val list = budgets
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
            when {
                list == null -> CircularProgressIndicator()
                list.isEmpty() -> EmptyState(
                    icon = Icons.Filled.PieChart,
                    title = "Belum ada anggaran",
                    subtitle = "Tetapkan batas pengeluaran per kategori."
                )
                else -> {
                    val now = System.currentTimeMillis()
                    // Yang sedang aktif di atas, lalu yang paling kritis.
                    val sorted = list.sortedWith(
                        compareByDescending<BudgetWithUsage> {
                            BudgetPeriod.isActive(it.budget.periodStart, it.budget.periodEnd, now)
                        }.thenByDescending { it.usage.percentage }
                    )
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = AppSpacing.xl, top = AppSpacing.md, end = AppSpacing.xl, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        items(sorted, key = { it.budget.id }) { item ->
                            val b = item.budget
                            Card(onClick = { onOpen(b.id) }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(AppSpacing.lg), verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                                    Text(b.name, style = MaterialTheme.typography.titleSmall)
                                    val active = BudgetPeriod.isActive(b.periodStart, b.periodEnd, now)
                                    Text(
                                        BudgetPeriod.label(b.periodStart, b.periodEnd) + if (active) " • Aktif" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    BudgetProgressBar(item.usage)
                                    Text(
                                        "${CurrencyFormatter.format(item.usage.usage)} / ${CurrencyFormatter.format(item.usage.limit)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun encode(limits: Map<String, String>) = limits.entries.joinToString(";") { "${it.key}=${it.value}" }
private fun decode(text: String): Map<String, String> =
    text.split(";").filter { "=" in it }.associate { it.substringBefore("=") to it.substringAfter("=") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetFormScreen(workspaceId: String, budgetId: String?, onDone: () -> Unit, vm: BudgetViewModel = viewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var month by rememberSaveable { mutableStateOf(BudgetPeriod.startOfMonth(System.currentTimeMillis())) }
    // "idKategori=Rp 1.000;..." agar bertahan saat layar diputar.
    var limitsText by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(budgetId == null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())
    val limits = decode(limitsText)

    LaunchedEffect(workspaceId) { vm.ensureSeeded(workspaceId) }
    LaunchedEffect(budgetId) {
        if (budgetId != null && !loaded) {
            val budget = vm.find(budgetId) ?: return@LaunchedEffect onDone()
            name = budget.name
            month = budget.periodStart
            limitsText = encode(vm.categoriesOf(budgetId).associate { it.categoryId to CurrencyFormatter.format(it.limitAmount) })
            loaded = true
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (budgetId == null) "Budget Baru" else "Edit Budget") },
            navigationIcon = { BackButton(onDone) }
        )
    }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).imePadding()
                .verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(64) },
                label = { Text("Nama Budget") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            MonthStepper(month) { month = it }
            val total = limits.values.sumOf { CurrencyFormatter.parse(it) ?: 0L }
            Text("Total limit: ${CurrencyFormatter.format(total)}", style = MaterialTheme.typography.titleMedium)
            limits.forEach { (categoryId, value) ->
                key(categoryId) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RupiahField(
                            value = value,
                            onValueChange = { limitsText = encode(limits + (categoryId to it)) },
                            label = categories.firstOrNull { it.id == categoryId }?.name ?: "(kategori dihapus)",
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { limitsText = encode(limits - categoryId) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus kategori")
                        }
                    }
                }
            }
            DropdownPicker(
                label = "Tambah kategori",
                options = categories.filter { it.id !in limits && !(it.isSystem && it.name in DebtCategories.all) }.map {
                    PickerOption(it.id, it.name, CategoryIcons.fromName(it.icon), tint = CategoryColors.fromValue(it.color))
                },
                selectedId = null,
                onSelected = { id -> if (id != null) limitsText = encode(limits + (id to "")) }
            )
            ErrorText(error)
            PrimaryButton("Simpan Budget", loading = saving || !loaded, onClick = {
                saving = true
                vm.save(workspaceId, budgetId, name, month, limits.mapValues { CurrencyFormatter.parse(it.value) ?: 0L }) {
                    saving = false
                    if (it == null) onDone() else error = it
                }
            })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDetailScreen(
    workspaceId: String,
    budgetId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    vm: BudgetViewModel = viewModel()
) {
    val budgets by remember(workspaceId) { vm.watch(workspaceId) }
        .collectAsStateWithLifecycle<List<BudgetWithUsage>?>(initialValue = null)
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())
    val item = budgets?.firstOrNull { it.budget.id == budgetId }
    var confirmDelete by remember { mutableStateOf(false) }
    var copyMonth by remember { mutableStateOf<Long?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Detail Budget") },
            navigationIcon = { BackButton(onBack) },
            actions = {
                if (item != null) {
                    IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Hapus") }
                }
            }
        )
    }) { inner ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                if (budgets == null) CircularProgressIndicator() else Text("Budget tidak ditemukan")
            }
            return@Scaffold
        }
        val b = item.budget
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Text(b.name, style = MaterialTheme.typography.titleLarge)
            Text(
                "${BudgetPeriod.label(b.periodStart, b.periodEnd)} • " +
                    "${BudgetPeriod.daysRemaining(b.periodEnd, System.currentTimeMillis())} hari tersisa",
                style = MaterialTheme.typography.bodySmall
            )
            UsageDonut(item, categories)
            BudgetProgressBar(item.usage)
            Text("Terpakai ${CurrencyFormatter.format(item.usage.usage)} dari ${CurrencyFormatter.format(item.usage.limit)}")
            HorizontalDivider()
            Text("Per Kategori", style = MaterialTheme.typography.titleSmall)
            item.categories
                .map { it to BudgetUsage.calculate(item.usageByCategory[it.categoryId] ?: 0L, it.limitAmount) }
                .sortedByDescending { it.second.percentage }
                .forEach { (limit, usage) ->
                    val category = categories.firstOrNull { it.id == limit.categoryId }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                        Icon(
                            CategoryIcons.fromName(category?.icon), contentDescription = null,
                            tint = CategoryColors.fromValue(category?.color)
                        )
                        Column {
                            Text(category?.name ?: "(kategori dihapus)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${CurrencyFormatter.compact(usage.usage)} / ${CurrencyFormatter.compact(usage.limit)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            BudgetProgressBar(usage, showLabels = false)
                        }
                    }
                }
            OutlinedButton(
                onClick = { copyMonth = BudgetPeriod.addMonths(b.periodStart, 1) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Duplikat untuk bulan depan") }
            message?.let { Text(it) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus budget?") },
            text = { Text("Transaksi tidak ikut terhapus.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(budgetId) { if (it == null) onBack() else message = it }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
    copyMonth?.let { target ->
        AlertDialog(
            onDismissRequest = { copyMonth = null },
            title = { Text("Duplikat ke bulan") },
            text = { MonthStepper(target) { copyMonth = it } },
            confirmButton = {
                TextButton(onClick = {
                    copyMonth = null
                    vm.duplicate(budgetId, target) { message = it ?: "Budget berhasil diduplikat" }
                }) { Text("Duplikat") }
            },
            dismissButton = { TextButton(onClick = { copyMonth = null }) { Text("Batal") } }
        )
    }
}

/** Tugas 4: donut porsi pemakaian per kategori, persentase total di tengah. */
@Composable
private fun UsageDonut(item: BudgetWithUsage, categories: List<Category>) {
    val slices = item.usageByCategory.filterValues { it > 0 }.map { (id, amount) ->
        CategoryColors.fromValue(categories.firstOrNull { it.id == id }?.color) to amount
    }
    val sum = slices.sumOf { it.second }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(160.dp)) {
            val width = 24.dp.toPx()
            val arcSize = Size(size.width - width, size.height - width)
            val topLeft = Offset(width / 2, width / 2)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(width))
            var start = -90f
            slices.forEach { (color, amount) ->
                val sweep = 360f * amount / sum
                drawArc(color, start, sweep, false, topLeft, arcSize, style = Stroke(width))
                start += sweep
            }
        }
        Text("${item.usage.percentage.toInt()}%", style = MaterialTheme.typography.headlineSmall)
    }
}
