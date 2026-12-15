package com.moneytrack.features.profile.presentation

import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.database.tables.Workspace

/** State machine autentikasi. `sealed` → `when` wajib menangani semua kasus. */
sealed interface AuthState {
    data object Loading : AuthState
    data object NeedsOnboarding : AuthState
    data class NeedsPin(val profile: AppProfile) : AuthState
    data class NeedsWorkspace(val profile: AppProfile) : AuthState
    data class Ready(val profile: AppProfile, val workspace: Workspace) : AuthState
}
