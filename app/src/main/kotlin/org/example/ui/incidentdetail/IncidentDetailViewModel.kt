package org.example.ui.incidentdetail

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
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus

data class IncidentDetailUiState(
    val isLoading: Boolean = false,
    val incident: Incident? = null,
    val cellNumber: Int? = null,
    val error: String? = null,
    val isResolving: Boolean = false,
) {
    val isResolved: Boolean get() = incident?.status == IncidentStatus.RESOLVED
}

class IncidentDetailViewModel(
    private val incidentId: String,
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IncidentDetailUiState())
    val uiState: StateFlow<IncidentDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            incidentRepository.findById(incidentId)
                .onSuccess { incident ->
                    if (incident == null) {
                        _uiState.update {
                            it.copy(isLoading = false, error = "Инцидент не найден")
                        }
                    } else {
                        _uiState.update { it.copy(incident = incident) }
                        loadCellNumber(incident.cellId)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить инцидент")
                    }
                }
        }
    }

    private suspend fun loadCellNumber(cellId: String) {
        cellRepository.listCells()
            .onSuccess { cells ->
                _uiState.update {
                    it.copy(isLoading = false, cellNumber = cells.firstOrNull { c -> c.id == cellId }?.number)
                }
            }
            .onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
    }

    fun resolve() {
        if (_uiState.value.isResolving) return
        _uiState.update { it.copy(isResolving = true, error = null) }
        viewModelScope.launch {
            incidentRepository.resolve(incidentId)
                .onSuccess {
                    _uiState.update { it.copy(isResolving = false) }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isResolving = false, error = error.message ?: "Не удалось завершить инцидент")
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    companion object {
        fun Factory(incidentId: String) = viewModelFactory {
            initializer { IncidentDetailViewModel(incidentId = incidentId) }
        }
    }
}
