package com.moneytrack.features.transactions.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppControl
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.utils.RupiahInputFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.accounts.domain.AccountType
import com.moneytrack.features.accounts.presentation.AccountWithBalance
import com.moneytrack.features.budgets.data.BudgetWithUsage
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.transactions.domain.TransactionType

/** Satu form dinamis untuk semua tipe. [refundFrom] berisi ID expense → mode refund. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormScreen(
    workspaceId: String,
    refundFrom: String?,
    onDone: () -> Unit,
    onBudgetWarning: (BudgetWithUsage) -> Unit = {},
    vm: TransactionViewModel = viewModel()
) {
    var type by rememberSaveable {
        mutableStateOf(if (refundFrom != null) TransactionType.REFUND else TransactionType.EXPENSE)
    }
    var amountText by rememberSaveable { mutableStateOf("") }
    var increase by rememberSaveable { mutableStateOf(false) } // arah penyesuaian
    var accountId by rememberSaveable { mutableStateOf<String?>(null) }
    var destinationId by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var date by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var note by rememberSaveable { mutableStateOf("") }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    var refundInfo by remember { mutableStateOf<String?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val accounts by remember(workspaceId) { vm.watchAccounts(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<AccountWithBalance>())
    val categories by remember(workspaceId) { vm.watchCategories(workspaceId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())

    LaunchedEffect(workspaceId) { vm.ensureSeeded(workspaceId) }
    LaunchedEffect(refundFrom) {
        val original = refundFrom?.let { vm.find(it) } ?: return@LaunchedEffect
        if (!prefilled) {
            accountId = original.accountId
            categoryId = original.categoryId
            prefilled = true
        }
        val remaining = original.amount - vm.refundedTotal(original.id)
        refundInfo = "Sisa yang bisa di-refund: ${CurrencyFormatter.format(remaining)}"
    }

    fun submit() {
        val raw = CurrencyFormatter.parse(amountText) ?: 0L
        val account = accounts.firstOrNull { it.account.id == accountId }?.account?.id
        if (account == null) {
            error = "Pilih akun"
            return
        }
        val amount = if (type == TransactionType.ADJUSTMENT && !increase) -raw else raw
        loading = true
        error = null
        vm.create(workspaceId, account, type, amount, date, destinationId, categoryId, note, refundFrom) { result, warning ->
            loading = false
            if (result == null) {
                warning?.let(onBudgetWarning)
                onDone()
            } else error = result
        }
    }

    val accountOptions = accounts.map {
        PickerOption(
            it.account.id, it.account.name, AccountType.fromCode(it.account.type).icon,
            trailing = CurrencyFormatter.compact(it.balance)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (refundFrom != null) "Refund" else "Transaksi Baru") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).imePadding()
                .verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            if (refundFrom == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    listOf(
                        TransactionType.EXPENSE, TransactionType.INCOME,
                        TransactionType.TRANSFER, TransactionType.ADJUSTMENT
                    ).forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                if (type != t) {
                                    type = t
                                    categoryId = null
                                    destinationId = null
                                    error = null
                                }
                            },
                            label = { Text(TransactionType.label(t)) }
                        )
                    }
                }
            }
            if (type == TransactionType.ADJUSTMENT) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    FilterChip(selected = !increase, onClick = { increase = false }, label = { Text("Kurangi saldo (−)") })
                    FilterChip(selected = increase, onClick = { increase = true }, label = { Text("Tambah saldo (+)") })
                }
            }
            OutlinedTextField(
                // Kursor selalu di akhir agar tidak melompat saat teks diformat ulang.
                value = TextFieldValue(amountText, TextRange(amountText.length)),
                onValueChange = { amountText = RupiahInputFormatter.format(it.text); error = null },
                label = { Text("Nominal") },
                placeholder = { Text("Rp 0") },
                supportingText = refundInfo?.let { info -> { Text(info) } },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            DropdownPicker(
                label = if (type == TransactionType.TRANSFER) "Dari Akun" else "Akun",
                options = accountOptions,
                selectedId = accountId,
                onSelected = {
                    accountId = it
                    if (destinationId == it) destinationId = null
                }
            )
            if (TransactionType.needsDestination(type)) {
                DropdownPicker(
                    label = "Ke Akun",
                    options = accountOptions.filter { it.id != accountId },
                    selectedId = destinationId,
                    onSelected = { destinationId = it }
                )
            }
            // Refund menampilkan kategori asal, tetapi tidak bisa diubah.
            if (TransactionType.needsCategory(type) || type == TransactionType.REFUND) {
                val wanted = if (type == TransactionType.REFUND) TransactionType.EXPENSE else type
                DropdownPicker(
                    label = "Kategori",
                    enabled = type != TransactionType.REFUND,
                    options = categories.filter { it.type == wanted }.map {
                        PickerOption(it.id, it.name, CategoryIcons.fromName(it.icon), tint = CategoryColors.fromValue(it.color))
                    },
                    selectedId = categoryId,
                    onSelected = { categoryId = it }
                )
            }
            OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Tanggal: ${formatDate(date)}")
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(100) },
                label = { Text("Catatan (opsional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            ErrorText(error)
            PrimaryButton("Simpan Transaksi", onClick = ::submit, loading = loading)
            Spacer(Modifier.height(AppControl.Height))
        }
    }

    if (pickDate) DateDialog(date, onPicked = { date = it }, onDismiss = { pickDate = false })
}
