package com.moneytrack.features.onboarding.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.features.backup.presentation.BackupSection
import com.moneytrack.features.profile.presentation.AuthViewModel

private enum class Step { WELCOME, CREATE_PROFILE, PIN_SETUP }

/** Welcome → Create Profile → PIN Setup. */
@Composable
fun OnboardingFlow(auth: AuthViewModel) {
    var step by rememberSaveable { mutableStateOf(Step.WELCOME) }
    var name by rememberSaveable { mutableStateOf("") }
    val profiles by auth.profiles.collectAsStateWithLifecycle()

    BackHandler(enabled = step != Step.WELCOME) {
        step = if (step == Step.PIN_SETUP) Step.CREATE_PROFILE else Step.WELCOME
    }

    when (step) {
        Step.WELCOME -> WelcomeScreen(
            profiles = profiles,
            onStart = { step = Step.CREATE_PROFILE },
            onSelectProfile = auth::selectProfile,
            extra = { BackupSection(showExport = false, onRestored = { auth.logoutAndForget() }) }
        )
        Step.CREATE_PROFILE -> CreateProfileScreen(
            name = name,
            onNameChange = { name = it },
            onNext = { step = Step.PIN_SETUP }
        )
        Step.PIN_SETUP -> PinSetupScreen(
            onSubmit = { pin, onError -> auth.createProfileAndLogin(name, pin, onError) }
        )
    }
}
