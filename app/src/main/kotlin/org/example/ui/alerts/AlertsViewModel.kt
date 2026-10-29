package org.example.ui.alerts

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
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.domain.model.Cell
import org.example.domain.model.Incident
import org.example.ui.components.parseTimestamp

data class AlertsUiState(
    val isLoading: Boolean = false,
    val incidents: List<Incident> = emptyList(),
    val cells: List<Cell> = emptyList(),
    val currentUserId: String? = null,
    /** Всё, что создано до этого момента, считается прочитанным. */
    val readAt: Long = 0L,
    val error: String? = null,
)

/**
 * Оповещения строятся из ленты инцидентов: новые, назначенные на пользователя и устранённые.
 * Отметка «Прочитать все» хранится в DataStore.
 */
class AlertsViewModel(
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
    private val settings: SettingsDataStore = ServiceLocator.settingsDataStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlertsUiState(currentUserId = authRepository.currentUserId()))
    val uiState: StateFlow<AlertsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { settings.alertsReadAt.collect { at -> _uiState.update { it.copy(readAt = at) } } }
        viewModelScope.launch {
            cellRepository.listCells().onSuccess { cells -> _uiState.update { it.copy(cells = cells) } }
        }
        load()
        viewModelScope.launch { incidentRepository.observeChanges().collect { load(quiet = true) } }
    }

    fun load(quiet: Boolean = false) {
        if (!quiet) _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            incidentRepository.listAll()
                .onSuccess { list ->
                    val sorted = list.sortedByDescending { parseTimestamp(it.createdAt)?.toEpochMilli() ?: 0L }.take(50)
                    _uiState.update { it.copy(isLoading = false, incidents = sorted) }
                }
                .onFailure { error ->
                    if (!quiet) {
                        _uiState.update { it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить оповещения") }
                    }
                }
        }
    }

    fun markAllRead() {
        viewModelScope.launch { settings.setAlertsReadAt(System.currentTimeMillis()) }
    }

    companion object {
        val Factory = viewModelFactory { initializer { AlertsViewModel() } }
    }
}
