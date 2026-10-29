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
import org.example.ui.theme.ThemeMode
import org.example.data.local.SettingsDataStore
import org.example.data.repository.AuthRepository
import org.example.domain.model.AuthUser

data class SettingsUiState(
    val user: AuthUser? = null,
    val soundEnabled: Boolean = true,
    val geoTagEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val resolution: String = "1080p",
    val flashMode: String = "Авто",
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
        viewModelScope.launch {
            settingsDataStore.geoTagEnabled.collect { v -> _uiState.update { it.copy(geoTagEnabled = v) } }
        }
        viewModelScope.launch {
            settingsDataStore.themeMode.collect { v -> _uiState.update { it.copy(themeMode = ThemeMode.from(v)) } }
        }
        viewModelScope.launch {
            settingsDataStore.cameraResolution.collect { v -> _uiState.update { it.copy(resolution = v) } }
        }
        viewModelScope.launch {
            settingsDataStore.flashMode.collect { v -> _uiState.update { it.copy(flashMode = v) } }
        }
        loadUser()
    }

    fun setGeoTagEnabled(enabled: Boolean) {
        _uiState.update { it.copy(geoTagEnabled = enabled) }
        viewModelScope.launch { settingsDataStore.setGeoTagEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { settingsDataStore.setThemeMode(mode.value) }
    }

    /** Перебор значений по нажатию на строку: 720p → 1080p → 4K. */
    fun cycleResolution() {
        val next = RESOLUTIONS[(RESOLUTIONS.indexOf(_uiState.value.resolution) + 1) % RESOLUTIONS.size]
        _uiState.update { it.copy(resolution = next) }
        viewModelScope.launch { settingsDataStore.setCameraResolution(next) }
    }

    /** Авто → Вкл → Выкл. */
    fun cycleFlash() {
        val next = FLASH_MODES[(FLASH_MODES.indexOf(_uiState.value.flashMode) + 1) % FLASH_MODES.size]
        _uiState.update { it.copy(flashMode = next) }
        viewModelScope.launch { settingsDataStore.setFlashMode(next) }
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
        val RESOLUTIONS = listOf("720p", "1080p", "4K")
        val FLASH_MODES = listOf("Авто", "Вкл", "Выкл")
        val Factory = viewModelFactory { initializer { SettingsViewModel() } }
    }
}