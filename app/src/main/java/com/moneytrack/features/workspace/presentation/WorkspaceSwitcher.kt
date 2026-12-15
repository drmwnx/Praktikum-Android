package com.moneytrack.features.workspace.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.features.profile.presentation.AuthState
import com.moneytrack.features.profile.presentation.AuthViewModel

/** Menu di AppBar: pindah workspace + "Tambah Workspace" (Tugas 2). */
@Composable
fun WorkspaceSwitcher(auth: AuthViewModel) {
    val state by auth.state.collectAsStateWithLifecycle()
    val workspaces by auth.workspaces.collectAsStateWithLifecycle()
    val active = (state as? AuthState.Ready)?.workspace ?: return
    var expanded by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }

    Box {
        TextButton(onClick = { expanded = true }) {
            Text(active.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Ganti workspace")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            workspaces.forEach { ws ->
                DropdownMenuItem(
                    text = { Text(ws.name) },
                    leadingIcon = {
                        Icon(
                            if (ws.type == "family") Icons.Outlined.FamilyRestroom else Icons.Outlined.Person,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (ws.id == active.id) Icon(Icons.Filled.Check, contentDescription = "Aktif")
                    },
                    onClick = { expanded = false; auth.switchWorkspace(ws) }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Tambah Workspace") },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                onClick = { expanded = false; adding = true }
            )
        }
    }
    if (adding) AddWorkspaceDialog(auth, onDismiss = { adding = false })
}

@Composable
private fun AddWorkspaceDialog(auth: AuthViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("personal") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Workspace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                WorkspaceForm(name, { name = it }, type, { type = it })
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.trim().length < 2) {
                    error = "Nama minimal 2 karakter"
                } else {
                    auth.createWorkspace(name, type) { error = it }
                    onDismiss()
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
