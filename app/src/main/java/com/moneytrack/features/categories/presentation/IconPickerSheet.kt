package com.moneytrack.features.categories.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneytrack.app.theme.AppRadius
import com.moneytrack.app.theme.AppSpacing
import com.moneytrack.features.categories.domain.CategoryIcons

/**
 * Pemilih ikon (Tugas 3, bonus): grid ikon di bottom sheet + kolom pencarian.
 * Pencarian mencocokkan nama ikon, mis. "gas" → local_gas_station.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerSheet(selected: String, tint: Color, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase().replace(' ', '_')
        if (q.isEmpty()) CategoryIcons.names else CategoryIcons.names.filter { q in it }
    }
    val cs = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = AppSpacing.xl), verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
            Text("Pilih Ikon", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari ikon…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
            if (filtered.isEmpty()) {
                Text(
                    "Tidak ada ikon yang cocok",
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.xxxl)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(76.dp),
                    modifier = Modifier.heightIn(max = 420.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = AppSpacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    items(filtered, key = { it }) { name ->
                        val isSelected = name == selected
                        Column(
                            Modifier
                                .clickable { onSelect(name); onDismiss() }
                                .background(if (isSelected) tint.copy(alpha = 0.15f) else Color.Transparent, RoundedCornerShape(AppRadius.md))
                                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) tint else cs.outline, RoundedCornerShape(AppRadius.md))
                                .padding(AppSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                CategoryIcons.fromName(name),
                                contentDescription = name,
                                tint = if (isSelected) tint else cs.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                name.replace('_', ' '),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
