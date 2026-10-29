package org.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.core.ServiceLocator
import org.example.data.local.SettingsDataStore
import org.example.data.repository.AuthRepository
import org.example.domain.model.AuthUser

data class SettingsUiState(
    val user: AuthUser? = null,
    val soundEnabled: Boolean = true,
    val isSigningOut: Boolean = false,
    val error: String? = null,
)

/** Настройки: профиль из Supabase, звук из DataStore и выход из аккаунта. */
class SettingsViewModel(
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
    private val settingsDataStore: SettingsDataStore = ServiceLocator.settingsDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsDataStore.soundEnabled.collect { enabled ->
                _uiState.update { it.copy(soundEnabled = enabled) }
            }
        }
        loadUser()
    }

    private fun loadUser() {
        viewModelScope.launch {
            _uiState.update { it.copy(user = authRepository.currentUser()) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(soundEnabled = enabled) }
        viewModelScope.launch { settingsDataStore.setSoundEnabled(enabled) }
    }

    fun signOut(onSignedOut: () -> Unit) {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true, error = null) }
        viewModelScope.launch {
            authRepository.signOut()
                .onSuccess {
                    _uiState.update { it.copy(isSigningOut = false) }
                    onSignedOut()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isSigningOut = false, error = error.message ?: "Не удалось выйти")
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    companion object {
        val Factory = viewModelFactory { initializer { SettingsViewModel() } }
    }
}