package com.moneytrack.features.profile.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.database.tables.Workspace
import com.moneytrack.core.security.SecureStorage
import com.moneytrack.features.profile.data.ProfileRepository
import com.moneytrack.features.workspace.data.WorkspaceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Session disimpan di memori (ViewModel): aplikasi ditutup → wajib PIN lagi.
 * SecureStorage hanya mengingat profil terakhir.
 */
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val profileRepo = ProfileRepository(db)
    private val workspaceRepo = WorkspaceRepository(db)
    val storage = SecureStorage(app)

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    private val _profiles = MutableStateFlow<List<AppProfile>>(emptyList())
    val profiles: StateFlow<List<AppProfile>> = _profiles.asStateFlow()

    private val _workspaces = MutableStateFlow<List<Workspace>>(emptyList())
    val workspaces: StateFlow<List<Workspace>> = _workspaces.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = storage.activeProfileId?.let { profileRepo.findById(it) }
            if (profile != null) _state.value = AuthState.NeedsPin(profile) else showOnboarding()
        }
    }

    private suspend fun showOnboarding() {
        storage.activeProfileId = null
        _profiles.value = profileRepo.getAll()
        _state.value = AuthState.NeedsOnboarding
    }

    private suspend fun enter(profile: AppProfile) {
        storage.activeProfileId = profile.id
        val list = workspaceRepo.forProfile(profile.id)
        _workspaces.value = list
        _state.value = if (list.isEmpty()) {
            AuthState.NeedsWorkspace(profile)
        } else {
            AuthState.Ready(profile, list.first())
        }
    }

    fun createProfileAndLogin(name: String, pin: String, onError: (String) -> Unit) = launchSafely(onError) {
        enter(profileRepo.createProfile(name, pin))
    }

    /** Verifikasi PIN. Setelah 5 kali salah, terkunci 30 detik. */
    fun unlock(profile: AppProfile, pin: String, onError: (String) -> Unit) = launchSafely(onError) {
        val wait = storage.lockedUntil(profile.id) - System.currentTimeMillis()
        if (wait > 0) {
            onError("Terlalu banyak percobaan. Tunggu ${wait / 1000 + 1} detik.")
        } else if (profileRepo.verifyPin(profile.id, pin)) {
            storage.setFailedAttempts(profile.id, 0)
            enter(profile)
        } else {
            val failed = storage.failedAttempts(profile.id) + 1
            if (failed >= MAX_ATTEMPTS) {
                storage.setFailedAttempts(profile.id, 0)
                storage.setLockedUntil(profile.id, System.currentTimeMillis() + LOCK_MILLIS)
                onError("Terlalu banyak percobaan. Tunggu 30 detik.")
            } else {
                storage.setFailedAttempts(profile.id, failed)
                onError("PIN salah (percobaan ke-$failed)")
            }
        }
    }

    fun unlockWithBiometric(profile: AppProfile) = launchSafely({}) { enter(profile) }

    fun createWorkspace(name: String, type: String, onError: (String) -> Unit) = launchSafely(onError) {
        val profile = when (val s = _state.value) {
            is AuthState.NeedsWorkspace -> s.profile
            is AuthState.Ready -> s.profile
            else -> return@launchSafely
        }
        val workspace = workspaceRepo.createWorkspace(name, type, profile.id)
        _workspaces.value = workspaceRepo.forProfile(profile.id)
        _state.value = AuthState.Ready(profile, workspace)
    }

    fun switchWorkspace(workspace: Workspace) {
        val s = _state.value
        if (s is AuthState.Ready) _state.value = s.copy(workspace = workspace)
    }

    /** Pilih profil yang sudah ada dari layar Welcome → tetap harus PIN. */
    fun selectProfile(profile: AppProfile) {
        _state.value = AuthState.NeedsPin(profile)
    }

    fun lock() {
        val s = _state.value
        if (s is AuthState.Ready) _state.value = AuthState.NeedsPin(s.profile)
    }

    /** Keluar penuh. Data di database TIDAK dihapus. */
    fun logoutAndForget() = launchSafely({}) { showOnboarding() }

    private fun launchSafely(onError: (String) -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.message ?: "Terjadi kesalahan")
            }
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCK_MILLIS = 30_000L
    }
}
