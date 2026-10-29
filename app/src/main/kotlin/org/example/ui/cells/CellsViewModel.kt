package org.example.ui.cells

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.core.ServiceLocator
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.domain.model.Cell
import org.example.domain.model.Incident

data class CellsUiState(
    val isLoading: Boolean = false,
    val cells: List<Cell> = emptyList(),
    /** Активные инциденты — по ним ячейка подсвечивается «Внимание»/«Инцидент». */
    val activeIncidents: List<Incident> = emptyList(),
    val selectedGroup: Int = 0,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val error: String? = null,
)

/** Загрузка ячеек и активных инцидентов из Supabase. */
class CellsViewModel(
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CellsUiState())
    val uiState: StateFlow<CellsUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            incidentRepository.observeChanges().collect { loadIncidents() }
        }
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val incidents = async { incidentRepository.listActive().getOrNull() }
            cellRepository.listCells()
                .onSuccess { cells ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            cells = cells,
                            activeIncidents = incidents.await() ?: it.activeIncidents,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить ячейки")
                    }
                }
        }
    }

    private suspend fun loadIncidents() {
        incidentRepository.listActive().onSuccess { list ->
            _uiState.update { it.copy(activeIncidents = list) }
        }
    }

    fun selectGroup(index: Int) = _uiState.update { it.copy(selectedGroup = index) }

    fun toggleSearch() = _uiState.update { it.copy(isSearchOpen = !it.isSearchOpen, searchQuery = "") }

    fun setSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }

    companion object {
        val Factory = viewModelFactory { initializer { CellsViewModel() } }
    }
}
