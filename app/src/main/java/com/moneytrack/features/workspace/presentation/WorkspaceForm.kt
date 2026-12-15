package com.moneytrack.features.workspace.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Isian nama + tipe workspace, dipakai di layar onboarding dan dialog tambah. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceForm(name: String, onNameChange: (String) -> Unit, type: String, onTypeChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onNameChange(it.take(32)) },
        label = { Text("Nama workspace") },
        placeholder = { Text("Contoh: Keuangan Rumah") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    val options = listOf("personal" to "Pribadi", "family" to "Keluarga")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = type == value,
                onClick = { onTypeChange(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size)
            ) { Text(label) }
        }
    }
}
