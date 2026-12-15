package com.moneytrack.features.onboarding.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.FormScreen
import com.moneytrack.core.widgets.PrimaryButton

@Composable
fun CreateProfileScreen(name: String, onNameChange: (String) -> Unit, onNext: () -> Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    FormScreen {
        Text("Siapa yang akan menggunakan MoneyTrack?", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { onNameChange(it.take(32)); error = null },
            label = { Text("Nama") },
            placeholder = { Text("Contoh: Budi") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        ErrorText(error)
        PrimaryButton("Lanjut", onClick = {
            if (name.trim().length < 2) error = "Nama minimal 2 karakter" else onNext()
        })
    }
}
