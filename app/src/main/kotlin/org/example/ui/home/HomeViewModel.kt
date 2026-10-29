package org.example.ui.home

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
import org.example.domain.model.AuthUser

/** Лёгкая логика главного меню: показ имени и роли текущего пользователя. */
class HomeViewModel(
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(user = authRepository.currentUser()) }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { HomeViewModel() } }
    }
}

data class HomeUiState(
    val user: AuthUser? = null,
)