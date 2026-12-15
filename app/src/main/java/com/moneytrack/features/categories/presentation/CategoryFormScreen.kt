package com.moneytrack.features.categories.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppControl
import com.moneytrack.app.theme.AppRadius
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.features.categories.domain.CategoryColors
import com.moneytrack.features.categories.domain.CategoryIcons
import com.moneytrack.features.categories.domain.CategoryKind

/**
 * Form tambah / edit kategori. [categoryId] null → tambah.
 * Kategori sistem tidak bisa diedit/dihapus (ditolak juga di repository).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryFormScreen(
    workspaceId: String,
    categoryId: String?,
    initialType: String?,
    onDone: () -> Unit,
    vm: CategoryViewModel = viewModel()
) {
    val isEdit = categoryId != null
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(if (initialType in CategoryKind.all) initialType!! else CategoryKind.EXPENSE) }
    var icon by rememberSaveable { mutableStateOf("more_horiz") }
    var color by rememberSaveable { mutableStateOf(CategoryColors.palette.first().toArgb()) }
    var initialized by rememberSaveable(categoryId) { mutableStateOf(!isEdit) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(categoryId) {
        if (categoryId != null && !initialized) {
            val found = vm.findCategory(categoryId)
            if (found == null || found.isSystem) {
                onDone() // tidak ada / kategori sistem: tidak boleh diedit
            } else {
                name = found.name
                type = found.type
                icon = found.icon ?: "more_horiz"
                color = found.color ?: CategoryColors.palette.first().toArgb()
                initialized = true
            }
        }
    }

    fun submit() {
        nameError = if (name.isBlank()) "Nama wajib diisi" else null
        if (nameError != null) return
        loading = true
        error = null
        val finish: (String?) -> Unit = { result ->
            loading = false
            if (result == null) onDone() else error = result
        }
        if (categoryId != null) vm.updateCategory(categoryId, name, icon, color, finish)
        else vm.createCategory(workspaceId, name, type, icon, color, finish)
    }

    val tint = Color(color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Kategori" else "Kategori Baru") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { confirmDelete = true }, enabled = !loading) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Hapus")
                        }
                    }
                }
            )
        }
    ) { inner ->
        if (!initialized) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(
                Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(AppSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                // Pratinjau — ikut berubah saat warna / ikon dipilih
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(80.dp).background(tint.copy(alpha = 0.15f), RoundedCornerShape(AppRadius.xl)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(CategoryIcons.fromName(icon), contentDescription = null, tint = tint, modifier = Modifier.size(40.dp))
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32); nameError = null },
                    label = { Text("Nama Kategori") },
                    leadingIcon = { Icon(Icons.Outlined.Label, contentDescription = null) },
                    supportingText = { Text(nameError ?: "${name.length}/32") },
                    isError = nameError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isEdit) {
                    Text("Tipe", style = MaterialTheme.typography.labelLarge)
                    val options = listOf(
                        CategoryKind.EXPENSE to Icons.Filled.ArrowDownward,
                        CategoryKind.INCOME to Icons.Filled.ArrowUpward
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        options.forEachIndexed { i, (kind, kindIcon) ->
                            SegmentedButton(
                                selected = type == kind,
                                onClick = { type = kind },
                                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                                icon = { Icon(kindIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            ) { Text(CategoryKind.label(kind)) }
                        }
                    }
                }

                Text("Warna", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    CategoryColors.palette.forEach { c ->
                        val selected = c.toArgb() == color
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(c, CircleShape)
                                .then(if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = c.toArgb() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Filled.Check, contentDescription = "Dipilih", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Tugas 3: ikon dipilih lewat bottom sheet, bukan 25 ikon sekaligus
                Text("Ikon", style = MaterialTheme.typography.labelLarge)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(AppRadius.md))
                        .clickable { showIconPicker = true }
                        .padding(AppSpacing.md)
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Icon(CategoryIcons.fromName(icon), contentDescription = null, tint = tint)
                        Text(icon.replace('_', ' '), modifier = Modifier.weight(1f))
                        Text("Ganti", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }

                ErrorText(error)

                Button(
                    onClick = ::submit,
                    enabled = !loading,
                    shape = AppControl.Shape,
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpacing.sm).height(AppControl.Height)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (isEdit) "Simpan" else "Buat Kategori")
                }
            }
        }
    }

    if (showIconPicker) {
        IconPickerSheet(selected = icon, tint = tint, onSelect = { icon = it }, onDismiss = { showIconPicker = false })
    }

    if (confirmDelete && categoryId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus kategori?") },
            text = { Text("Kategori \"$name\" akan dihapus permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        loading = true
                        vm.deleteCategory(categoryId) { result ->
                            loading = false
                            if (result == null) onDone() else error = result
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}
