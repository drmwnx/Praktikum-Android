package com.moneytrack.features.transactions.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar
import java.util.TimeZone

data class PickerOption(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val trailing: String? = null,
    val tint: Color? = null
)

/** Dropdown generik untuk memilih akun / kategori. [allLabel] menambah opsi "semua". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownPicker(
    label: String,
    options: List<PickerOption>,
    selectedId: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allLabel: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.id == selectedId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected?.label ?: allLabel ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            leadingIcon = selected?.let { o -> { Icon(o.icon, contentDescription = null) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            supportingText = if (options.isEmpty()) {
                { Text("Belum ada pilihan") }
            } else null,
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allLabel != null) {
                DropdownMenuItem(text = { Text(allLabel) }, onClick = { onSelected(null); expanded = false })
            }
            options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.label) },
                    leadingIcon = {
                        if (o.tint != null) Icon(o.icon, contentDescription = null, tint = o.tint)
                        else Icon(o.icon, contentDescription = null)
                    },
                    trailingIcon = o.trailing?.let { t -> { Text(t) } },
                    onClick = { onSelected(o.id); expanded = false }
                )
            }
        }
    }
}

/**
 * DatePicker Material 3 bekerja dalam UTC, sedangkan transaksi disimpan dalam waktu lokal,
 * jadi tanggal dikonversi dua arah. Jam dari [initial] dipertahankan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: Long, onPicked: (Long) -> Unit, onDismiss: () -> Unit) {
    val local = Calendar.getInstance().apply { timeInMillis = initial }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = utc.timeInMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    utc.timeInMillis = millis
                    local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
                    onPicked(local.timeInMillis)
                }
                onDismiss()
            }) { Text("Pilih") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    ) { DatePicker(state) }
}
