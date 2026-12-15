package com.moneytrack.features.categories.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.database.tables.Tag
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.features.categories.data.TagRepository
import com.moneytrack.shared.presentation.EmptyState

/** Kelola tag: tambah, ganti nama, hapus. Tag dipakai di transaksi mulai Pertemuan 4. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagManagementScreen(workspaceId: String, onBack: () -> Unit, vm: CategoryViewModel = viewModel()) {
    val flow = remember(workspaceId) { vm.watchTags(workspaceId) }
    val tags by flow.collectAsStateWithLifecycle<List<Tag>?>(initialValue = null)
    var editing by remember { mutableStateOf<Tag?>(null) }   // tag yang diedit
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Tag?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kelola Tag") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, contentDescription = "Tag baru") }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            val list = tags
            when {
                list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                list.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Label,
                    title = "Belum ada tag",
                    subtitle = "Tag membantu mengelompokkan transaksi lintas kategori."
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AppSpacing.xl, top = AppSpacing.xl, end = AppSpacing.xl, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    items(list, key = { it.id }) { tag ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                                leadingContent = { Icon(Icons.Outlined.Label, contentDescription = null) },
                                headlineContent = { Text(tag.name) },
                                trailingContent = {
                                    androidx.compose.foundation.layout.Row {
                                        IconButton(onClick = { editing = tag }) { Icon(Icons.Outlined.Edit, contentDescription = "Ubah") }
                                        IconButton(onClick = { deleting = tag }) { Icon(Icons.Outlined.Delete, contentDescription = "Hapus") }
                                    }
                                }
                            )
                        }
                    }
                }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.BottomCenter).padding(AppSpacing.lg)) }
        }
    }

    if (adding || editing != null) {
        TagDialog(
            existing = editing,
            onDismiss = { adding = false; editing = null },
            onSave = { name, onError ->
                vm.saveTag(workspaceId, editing, name) { result ->
                    if (result == null) { adding = false; editing = null } else onError(result)
                }
            }
        )
    }

    deleting?.let { tag ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus tag?") },
            text = { Text("Tag \"${tag.name}\" akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    vm.deleteTag(tag.id) { message = it }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun TagDialog(existing: Tag?, onDismiss: () -> Unit, onSave: (String, (String) -> Unit) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val max = TagRepository.MAX_NAME

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tag Baru" else "Ubah Tag") },
        text = {
            FormColumn {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(max); error = null },
                    label = { Text("Nama tag") },
                    singleLine = true,
                    supportingText = { Text("${name.length}/$max") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) error = "Nama wajib diisi" else onSave(name) { error = it }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun FormColumn(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm), content = content)
