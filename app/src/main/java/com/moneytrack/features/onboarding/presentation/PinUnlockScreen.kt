package com.moneytrack.features.onboarding.presentation

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.security.BiometricService
import com.moneytrack.core.widgets.ErrorText
import com.moneytrack.core.widgets.FormScreen
import com.moneytrack.core.widgets.PinField
import com.moneytrack.core.widgets.PrimaryButton
import com.moneytrack.features.profile.presentation.AuthViewModel

@Composable
fun PinUnlockScreen(auth: AuthViewModel, profile: AppProfile) {
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun askBiometric() {
        val activity = context as? FragmentActivity ?: return
        BiometricService.authenticate(activity, "Buka MoneyTrack untuk ${profile.displayName}") {
            auth.unlockWithBiometric(profile)
        }
    }

    val biometricOn = remember(profile.id) {
        auth.storage.isBiometricEnabled(profile.id) && BiometricService.isAvailable(context)
    }
    LaunchedEffect(profile.id) { if (biometricOn) askBiometric() }

    fun verify() {
        if (pin.length != 6) {
            error = "PIN harus 6 digit angka"
            return
        }
        auth.unlock(profile, pin) { error = it; pin = "" }
    }

    FormScreen {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text("Halo, ${profile.displayName}", style = MaterialTheme.typography.headlineSmall)
        Text("Masukkan PIN untuk melanjutkan", color = MaterialTheme.colorScheme.onSurfaceVariant)
        PinField(pin, { pin = it }, "PIN", onDone = ::verify)
        ErrorText(error)
        PrimaryButton("Buka", ::verify)
        if (biometricOn) TextButton(onClick = ::askBiometric) { Text("Pakai biometrik") }
        TextButton(onClick = { auth.logoutAndForget() }) { Text("Ganti profil") }
    }
}
