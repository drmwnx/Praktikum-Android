package com.moneytrack.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.router.AppShell
import com.moneytrack.app.theme.MoneyTrackTheme
import com.moneytrack.features.onboarding.presentation.OnboardingFlow
import com.moneytrack.features.onboarding.presentation.PinUnlockScreen
import com.moneytrack.features.onboarding.presentation.SplashScreen
import com.moneytrack.features.profile.presentation.AuthState
import com.moneytrack.features.profile.presentation.AuthViewModel
import com.moneytrack.features.profile.presentation.ProfileScreen
import com.moneytrack.features.workspace.presentation.CreateWorkspaceScreen
import com.moneytrack.features.workspace.presentation.WorkspaceSwitcher

/**
 * Root aplikasi sekaligus AUTH GATE (padanan redirect GoRouter):
 * layar utama hanya dibuat kalau state = Ready.
 */
@Composable
fun MoneyTrackApp(auth: AuthViewModel = viewModel()) {
    MoneyTrackTheme {
        val state by auth.state.collectAsStateWithLifecycle()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = state) {
                AuthState.Loading -> SplashScreen()
                AuthState.NeedsOnboarding -> OnboardingFlow(auth)
                is AuthState.NeedsPin -> key(s.profile.id) { PinUnlockScreen(auth, s.profile) }
                is AuthState.NeedsWorkspace -> CreateWorkspaceScreen(auth, s.profile)
                is AuthState.Ready -> AppShell(
                    workspaceId = s.workspace.id,
                    actions = { WorkspaceSwitcher(auth) },
                    profileContent = { navigate ->
                        ProfileScreen(auth, onNavigate = navigate) { WorkspaceSwitcher(auth) }
                    }
                )
            }
        }
    }
}
