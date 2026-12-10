package org.example.ui.incidents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.example.core.ServiceLocator
import org.example.data.repository.AuthRepository
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.domain.model.Cell
import org.example.domain.model.Incident
import org.example.ui.components.Severity
import org.example.ui.components.severityOf
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType

enum class IncidentFilter { ALL, MINE, CRITICAL, PENDING, ACCEPTED, BY_TYPE }

data class IncidentsUiState(
    val isLoading: Boolean = false,
    val incidents: List<Incident> = emptyList(),
    val acceptingId: String? = null,
    val error: String? = null,
    val filter: IncidentFilter = IncidentFilter.ALL,
    val selectedType: IncidentType? = null,
    val searchQuery: String = "",
    val currentUserId: String? = null,
    /** Ячейки — для подписи «Корпус | A-6» в карточке. */
    val cells: List<Cell> = emptyList(),
) {
    val hasActive: Boolean get() = incidents.isNotEmpty()

    val filteredIncidents: List<Incident>
        get() = incidents.filter { incident ->
            val matchesFilter = when (filter) {
                IncidentFilter.ALL -> true
                IncidentFilter.MINE -> currentUserId != null &&
                    (incident.assignedTo == currentUserId || incident.reporterId == currentUserId)
                IncidentFilter.CRITICAL -> severityOf(incident.type) == Severity.Critical
                IncidentFilter.PENDING -> incident.status == IncidentStatus.PENDING
                IncidentFilter.ACCEPTED -> incident.status == IncidentStatus.ACCEPTED
                IncidentFilter.BY_TYPE -> selectedType == null || incident.type == selectedType
            }
            val matchesSearch = searchQuery.isBlank() ||
                incident.description.contains(searchQuery, ignoreCase = true) ||
                incident.type.label.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
}

class IncidentsViewModel(
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IncidentsUiState())
    val uiState: StateFlow<IncidentsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        _uiState.update { it.copy(currentUserId = authRepository.currentUserId()) }
        viewModelScope.launch {
            cellRepository.listCells().onSuccess { cells -> _uiState.update { it.copy(cells = cells) } }
        }
        load()
        viewModelScope.launch {
            incidentRepository.observeChanges().catch { }.collect { load(quiet = true) }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(10_000)
                // Realtime не присылает обновление строки, которая стала невидимой по RLS.
                if (loadJob?.isActive != true) load(quiet = true)
            }
        }
    }

    fun load(quiet: Boolean = false) {
        if (!quiet) _uiState.update { it.copy(isLoading = true, error = null) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            incidentRepository.listAll()
                .onSuccess { incidents -> _uiState.update { it.copy(isLoading = false, incidents = incidents, error = null) } }
                .onFailure { error ->
                    if (quiet && !_uiState.value.isLoading) return@launch
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить инциденты")
                    }
                }
        }
    }

    fun retry() = load()

    fun setFilter(filter: IncidentFilter) = _uiState.update { it.copy(filter = filter) }

    fun setSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }

    fun selectType(type: IncidentType?) = _uiState.update {
        it.copy(selectedType = type, filter = if (type != null) IncidentFilter.BY_TYPE else IncidentFilter.ALL)
    }

    fun accept(incidentId: String) {
        val userId = authRepository.currentUserId()
        if (userId == null) {
            _uiState.update { it.copy(error = "Требуется авторизация") }
            return
        }
        if (_uiState.value.acceptingId != null) return
        _uiState.update { it.copy(acceptingId = incidentId, error = null) }
        viewModelScope.launch {
            incidentRepository.accept(incidentId, userId)
                .onSuccess {
                    _uiState.update { it.copy(acceptingId = null) }
                    load(quiet = true)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            acceptingId = null,
                            error = error.message ?: "Не удалось принять в работу",
                        )
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    companion object {
        val Factory = viewModelFactory { initializer { IncidentsViewModel() } }
    }
}
