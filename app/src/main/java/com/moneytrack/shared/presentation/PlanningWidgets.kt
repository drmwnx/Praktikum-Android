package com.moneytrack.shared.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.moneytrack.core.utils.CurrencyFormatter
import com.moneytrack.core.utils.RupiahInputFormatter
import com.moneytrack.features.budgets.domain.BudgetPeriod
import com.moneytrack.features.budgets.domain.BudgetStatus
import com.moneytrack.features.budgets.domain.BudgetUsage

@Composable
fun statusColor(status: BudgetStatus): Color = when (status) {
    BudgetStatus.SAFE -> Color(0xFF16A34A)
    BudgetStatus.WARNING -> Color(0xFFF59E0B)
    BudgetStatus.DANGER, BudgetStatus.OVER -> MaterialTheme.colorScheme.error
}

/** Hijau < 70%, kuning 70–<90%, merah ≥ 90%. */
@Composable
fun BudgetProgressBar(usage: BudgetUsage, showLabels: Boolean = true) {
    val color = statusColor(usage.status)
    Column(Modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { (usage.percentage / 100).toFloat().coerceIn(0f, 1f) },
            color = color,
            modifier = Modifier.fillMaxWidth()
        )
        if (showLabels) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${usage.percentage.toInt()}%", style = MaterialTheme.typography.bodySmall, color = color)
                Text(
                    if (usage.isOverLimit) "Lebih ${CurrencyFormatter.format(-usage.remaining)}"
                    else "Sisa ${CurrencyFormatter.format(usage.remaining)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Isian rupiah dengan kursor selalu di akhir. */
@Composable
fun RupiahField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = TextFieldValue(value, TextRange(value.length)),
        onValueChange = { onValueChange(RupiahInputFormatter.format(it.text)) },
        label = { Text(label) },
        placeholder = { Text("Rp 0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun MonthStepper(month: Long, onChange: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(BudgetPeriod.addMonths(month, -1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
        }
        Text(
            BudgetPeriod.label(month, BudgetPeriod.endOfMonth(month)),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = { onChange(BudgetPeriod.addMonths(month, 1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
        }
    }
}

@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
}
