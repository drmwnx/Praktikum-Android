package com.moneytrack.features.accounts.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppControl
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.utils.RupiahInputFormatter
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.features.accounts.domain.AccountType

/**
 * Form tambah / edit akun.
 * [accountId] null → mode tambah; berisi → mode edit (data lama dimuat dulu).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountFormScreen(
    workspaceId: String,
    accountId: String?,
    onDone: () -> Unit,
    vm: AccountViewModel = viewModel()
) {
    val isEdit = accountId != null
    var name by rememberSaveable { mutableStateOf("") }
    var typeCode by rememberSaveable { mutableStateOf(AccountType.CASH.code) }
    var balance by rememberSaveable { mutableStateOf("Rp 0") }
    var initialized by rememberSaveable(accountId) { mutableStateOf(!isEdit) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }

    // Mode edit: muat data akun sekali (tidak diulang saat layar diputar).
    LaunchedEffect(accountId) {
        if (accountId != null && !initialized) {
            val account = vm.find(accountId)
            if (account == null) {
                onDone()
            } else {
                name = account.name
                typeCode = account.type
                balance = CurrencyFormatter.format(account.openingBalance)
                initialized = true
            }
        }
    }

    fun submit() {
        nameError = if (name.isBlank()) "Nama wajib diisi" else null
        val amount = CurrencyFormatter.parse(balance)
        balanceError = if (amount == null) "Masukkan nominal" else null
        if (nameError != null || amount == null) return

        loading = true
        error = null
        val finish: (String?) -> Unit = { result ->
            loading = false
            if (result == null) onDone() else error = result
        }
        if (accountId != null) vm.update(accountId, name, typeCode, amount, finish)
        else vm.create(workspaceId, name, typeCode, amount, finish)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Akun" else "Akun Baru") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { confirmArchive = true }, enabled = !loading) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Arsipkan")
                        }
                    }
                }
            )
        }
    ) { inner ->
        if (!initialized) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32); nameError = null },
                    label = { Text("Nama Akun") },
                    placeholder = { Text("Contoh: BCA Utama") },
                    leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
                    supportingText = { Text(nameError ?: "${name.length}/32") },
                    isError = nameError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipe Akun", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    AccountType.entries.forEach { t ->
                        FilterChip(
                            selected = typeCode == t.code,
                            onClick = { typeCode = t.code },
                            label = { Text(t.label) },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = balance,
                    // Formatter live: 5000000 → "Rp 5.000.000"
                    onValueChange = { balance = RupiahInputFormatter.format(it); balanceError = null },
                    label = { Text("Saldo Awal") },
                    leadingIcon = { Icon(Icons.Outlined.Payments, contentDescription = null) },
                    supportingText = { Text(balanceError ?: "Saldo yang ada di akun ini saat ini") },
                    isError = balanceError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )

                ErrorText(error)

                Button(
                    onClick = ::submit,
                    enabled = !loading,
                    shape = AppControl.Shape,
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpacing.sm).height(AppControl.Height)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (isEdit) "Simpan" else "Buat Akun")
                }
            }
        }
    }

    if (confirmArchive && accountId != null) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text("Arsipkan akun?") },
            text = { Text("Akun tidak dihapus permanen — hanya dinonaktifkan. Histori transaksi tetap aman.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmArchive = false
                        loading = true
                        vm.archive(accountId) { result ->
                            loading = false
                            if (result == null) onDone() else error = result
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Arsipkan") }
            },
            dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Batal") } }
        )
    }
}
