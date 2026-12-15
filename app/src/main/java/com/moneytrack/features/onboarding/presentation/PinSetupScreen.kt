package com.moneytrack.features.onboarding.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.moneytrack.core.security.PinHasher
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.FormScreen
import com.moneytrack.core.widgets.PinField
import com.moneytrack.core.widgets.PrimaryButton

@Composable
fun PinSetupScreen(onSubmit: (pin: String, onError: (String) -> Unit) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    fun submit() {
        if (submitting) return
        error = when {
            !PinHasher.isValidPin(pin) -> "PIN harus 6 digit angka"
            pin != confirm -> "PIN tidak cocok"
            else -> null
        }
        if (error == null) {
            submitting = true
            onSubmit(pin) { error = it; submitting = false }
        }
    }

    FormScreen {
        Text("Buat PIN untuk mengamankan data", style = MaterialTheme.typography.titleMedium)
        PinField(pin, { pin = it }, "PIN (6 digit)")
        PinField(confirm, { confirm = it }, "Konfirmasi PIN", onDone = ::submit)
        ErrorText(error)
        PrimaryButton("Buat Profil", ::submit, loading = submitting)
    }
}
