package com.moneytrack.features.transactions.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppRadius
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Account
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.Transaction
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.features.accounts.domain.AccountType
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.debts.domain.DebtCategories
import com.moneytrack.features.transactions.data.TransactionMapper
import com.moneytrack.features.transactions.domain.*
import com.moneytrack.shared.presentation.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    workspaceId: String,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    vm: TransactionViewModel = viewModel()
) {
    var filter by remember(workspaceId) { mutableStateOf(vm.loadFilter(workspaceId)) }
    var showFilter by remember { mutableStateOf(false) }

    val transactions by remember(workspaceId, filter) { vm.watch(workspaceId, filter) }
        .collectAsStateWithLifecycle<List<Transaction>?>(initialValue = null)
    val accounts by remember(workspaceId) { vm.watchAllAccounts(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Account>())
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())

    fun apply(new: TransactionFilter) {
        filter = new
        vm.saveFilter(workspaceId, new)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaksi") },
                actions = {
                    IconButton(onClick = { showFilter = true }) {
                        BadgedBox(badge = { if (filter.isActive) Badge() }) {
                            Icon(Icons.Filled.FilterList, contentDescription = "Filter")
                        }
                    }
                    actions()
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Transaksi") }
            )
        }
    ) { inner ->
        val list = transactions
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val accountMap = accounts.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = AppSpacing.xl, top = AppSpacing.md, end = AppSpacing.xl, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            item {
                val debtIds = categories.filter { it.isSystem && it.name in DebtCategories.all }.map { it.id }.toSet()
                SummaryCard(TransactionSummary.from(TransactionMapper.toEntries(list.filter { it.categoryId !in debtIds })))
            }
            if (filter.isActive) {
                item {
                    InputChip(
                        selected = true,
                        onClick = { apply(TransactionFilter()) },
                        label = { Text("Filter aktif — ketuk untuk hapus") }
                    )
                }
            }
            if (list.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = if (filter.isActive) "Tidak ada yang cocok" else "Belum ada transaksi",
                        subtitle = if (filter.isActive) "Coba ubah atau hapus filter."
                        else "Ketuk tombol di bawah untuk mencatat transaksi pertama.",
                        modifier = Modifier.fillParentMaxHeight(0.7f)
                    )
                }
            }
            items(list, key = { it.id }) { t ->
                TransactionTile(
                    t,
                    category = categoryMap[t.categoryId],
                    source = accountMap[t.accountId],
                    destination = accountMap[t.destinationAccountId],
                    onClick = { onOpen(t.id) }
                )
            }
        }
    }

    if (showFilter) {
        FilterSheet(
            initial = filter,
            accounts = accounts,
            categories = categories,
            onApply = { apply(it); showFilter = false },
            onDismiss = { showFilter = false }
        )
    }
}

@Composable
private fun SummaryCard(summary: TransactionSummary) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Row(Modifier.padding(AppSpacing.lg)) {
            listOf(
                Triple("Pemasukan", summary.totalIncome, cs.primary),
                Triple("Pengeluaran", summary.netExpense, cs.error),
                Triple("Selisih", summary.difference, if (summary.difference >= 0) cs.primary else cs.error)
            ).forEach { (label, value, color) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.bodySmall)
                    Text(
                        CurrencyFormatter.compact(value),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = color
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionTile(
    t: Transaction,
    category: Category?,
    source: Account?,
    destination: Account?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val color = CategoryColors.fromValue(category?.color)
    val icon = when (t.transactionType) {
        TransactionType.TRANSFER -> Icons.Filled.SwapHoriz
        TransactionType.REFUND -> Icons.Filled.Replay
        TransactionType.ADJUSTMENT -> Icons.Filled.Tune
        else -> CategoryIcons.fromName(category?.icon)
    }
    val title = t.description ?: category?.name ?: TransactionType.label(t.transactionType)
    val accountText = buildString {
        append(source?.name ?: "?")
        if (t.transactionType == TransactionType.TRANSFER) append(" → ${destination?.name ?: "?"}")
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(1.dp, cs.outline)
    ) {
        Row(
            Modifier.padding(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Box(
                Modifier.size(44.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(AppRadius.md)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = color) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "$accountText • ${formatDate(t.transactionDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                signedAmount(t.transactionType, t.amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = when (t.transactionType) {
                    TransactionType.INCOME, TransactionType.REFUND -> cs.primary
                    TransactionType.EXPENSE -> cs.error
                    else -> cs.onSurface
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    initial: TransactionFilter,
    accounts: List<Account>,
    categories: List<Category>,
    onApply: (TransactionFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var f by remember { mutableStateOf(initial) }
    var pickFrom by remember { mutableStateOf(false) }
    var pickTo by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Text("Filter Transaksi", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                (listOf<String?>(null) + TransactionType.all).forEach { type ->
                    FilterChip(
                        selected = f.type == type,
                        onClick = {
                            // Kategori yang tidak cocok dengan tipe baru dibuang.
                            val keep = categories.any { it.id == f.categoryId && (type == null || it.type == type) }
                            f = f.copy(type = type, categoryId = f.categoryId.takeIf { keep })
                        },
                        label = { Text(if (type == null) "Semua" else TransactionType.label(type)) }
                    )
                }
            }
            DropdownPicker(
                label = "Akun",
                allLabel = "Semua akun",
                options = accounts.map {
                    PickerOption(it.id, it.name + if (it.isActive) "" else " (arsip)", AccountType.fromCode(it.type).icon)
                },
                selectedId = f.accountId,
                onSelected = { f = f.copy(accountId = it) }
            )
            // Transfer & penyesuaian tidak punya kategori.
            if (f.type != TransactionType.TRANSFER && f.type != TransactionType.ADJUSTMENT) {
                val wanted = if (f.type == TransactionType.REFUND) TransactionType.EXPENSE else f.type
                DropdownPicker(
                    label = "Kategori",
                    allLabel = "Semua kategori",
                    options = categories.filter { wanted == null || it.type == wanted }.map {
                        PickerOption(it.id, it.name, CategoryIcons.fromName(it.icon), tint = CategoryColors.fromValue(it.color))
                    },
                    selectedId = f.categoryId,
                    onSelected = { f = f.copy(categoryId = it) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                OutlinedButton(onClick = { pickFrom = true }, modifier = Modifier.weight(1f)) {
                    Text(f.from?.let { formatDate(it) } ?: "Dari tanggal")
                }
                OutlinedButton(onClick = { pickTo = true }, modifier = Modifier.weight(1f)) {
                    Text(f.to?.let { formatDate(it) } ?: "Sampai tanggal")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                OutlinedButton(onClick = { f = TransactionFilter() }, modifier = Modifier.weight(1f)) { Text("Reset") }
                Button(onClick = { onApply(f) }, modifier = Modifier.weight(1f)) { Text("Terapkan") }
            }
        }
    }

    if (pickFrom) DateDialog(
        f.from ?: System.currentTimeMillis(),
        onPicked = { f = f.copy(from = startOfDay(it)) },
        onDismiss = { pickFrom = false }
    )
    if (pickTo) DateDialog(
        f.to ?: System.currentTimeMillis(),
        onPicked = { f = f.copy(to = endOfDay(it)) },
        onDismiss = { pickTo = false }
    )
}
