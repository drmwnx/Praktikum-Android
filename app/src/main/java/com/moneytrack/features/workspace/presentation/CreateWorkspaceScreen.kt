package com.moneytrack.features.workspace.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.FormScreen
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.profile.presentation.AuthViewModel

@Composable
fun CreateWorkspaceScreen(auth: AuthViewModel, profile: AppProfile) {
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("personal") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    FormScreen {
        Text("Hai, ${profile.displayName} 👋", style = MaterialTheme.typography.titleMedium)
        Text("Buat workspace pertama Anda. Workspace memisahkan data keuangan.")
        WorkspaceForm(name, { name = it }, type, { type = it })
        ErrorText(error)
        PrimaryButton("Buat Workspace", loading = submitting, onClick = {
            if (name.trim().length < 2) {
                error = "Nama minimal 2 karakter"
            } else {
                submitting = true
                auth.createWorkspace(name, type) { error = it; submitting = false }
            }
        })
    }
}
