package org.example.ui.auth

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
import org.example.data.local.SessionStore
import org.example.data.repository.UserRepository
import org.example.domain.auth.AuthValidation
import org.example.domain.model.User

/** Режим экрана: вход или регистрация. */
enum class AuthMode { Login, Register }

data class AuthUiState(
    val mode: AuthMode = AuthMode.Login,
    val email: String = "",
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

/**
 * Логика экрана регистрации и авторизации.
 * UI-слоем только заполняет поля и вызывает [submit].
 */
class AuthViewModel(
    private val userRepository: UserRepository = ServiceLocator.userRepository,
    private val sessionStore: SessionStore = ServiceLocator.sessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun switchMode(mode: AuthMode) {
        _uiState.update { it.copy(mode = mode, error = null) }
    }

    fun onEmailChange(value: String) = updateField(email = value)

    fun onUsernameChange(value: String) = updateField(username = value)

    fun onPasswordChange(value: String) = updateField(password = value)

    fun dismissError() = _uiState.update { it.copy(error = null) }

    /**
     * Регистрация (с сохранением UUIDv4 в БД) или вход.
     * При успехе сохраняет сессию и вызывает [onSuccess] (переход в главное меню).
     */
    fun submit(onSuccess: (User) -> Unit) {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = when (state.mode) {
                AuthMode.Register ->
                    userRepository.register(state.email, state.username, state.password, "inspector")

                AuthMode.Login ->
                    userRepository.login(state.username, state.password)
            }
            result
                .onSuccess { user ->
                    sessionStore.signIn(user.id)
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(user)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Ошибка авторизации")
                    }
                }
        }
    }

    private fun validate(state: AuthUiState): String? = when (state.mode) {
        AuthMode.Register ->
            AuthValidation.email(state.email)
                ?: AuthValidation.username(state.username)
                ?: AuthValidation.password(state.password)

        AuthMode.Login ->
            AuthValidation.loginUsername(state.username)
                ?: AuthValidation.loginPassword(state.password)
    }

    private fun updateField(email: String? = null, username: String? = null, password: String? = null) {
        _uiState.update {
            it.copy(
                email = email ?: it.email,
                username = username ?: it.username,
                password = password ?: it.password,
                error = null,
            )
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { AuthViewModel() }
        }
    }
}
