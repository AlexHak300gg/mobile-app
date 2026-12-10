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
import org.example.data.repository.AuthRepository
import org.example.domain.auth.AuthValidation
import org.example.domain.model.AuthUser

/** Режим экрана входа: вход или регистрация. */
enum class LoginMode { Login, Register }

/** Роль пользователя: оператор обходит ячейки и создаёт инциденты,
 *  ремонтник принимает и устраняет инциденты. */
enum class UserRole(val label: String, val dbRole: String) {
    OPERATOR("Оператор", "inspector"),
    REPAIRMAN("Ремонтник", "operator"),
}

data class LoginUiState(
    val mode: LoginMode = LoginMode.Login,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val role: UserRole = UserRole.OPERATOR,
    val isLoading: Boolean = false,
    val error: String? = null,
)

/** Авторизация через Supabase Auth (email + пароль). */
class LoginViewModel(
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun switchMode(mode: LoginMode) = _uiState.update { it.copy(mode = mode, error = null) }

    fun onFullNameChange(value: String) = _uiState.update { it.copy(fullName = value, error = null) }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }

    fun onRoleChange(role: UserRole) = _uiState.update { it.copy(role = role, error = null) }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    fun submit(onSuccess: (AuthUser) -> Unit) {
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
                LoginMode.Register ->
                    authRepository.signUp(state.fullName, state.email, state.password, state.role.dbRole)

                LoginMode.Login ->
                    authRepository.signIn(state.email, state.password)
            }
            result
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    onSuccess(it)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Ошибка авторизации")
                    }
                }
        }
    }

    private fun validate(state: LoginUiState): String? = when (state.mode) {
        LoginMode.Register -> {
            if (state.fullName.isBlank()) "Введите ФИО"
            else AuthValidation.email(state.email)
                ?: AuthValidation.password(state.password)
        }

        LoginMode.Login -> AuthValidation.email(state.email)
            ?: AuthValidation.loginPassword(state.password)
    }

    companion object {
        val Factory = viewModelFactory { initializer { LoginViewModel() } }
    }
}
