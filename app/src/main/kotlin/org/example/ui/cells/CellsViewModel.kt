package org.example.ui.cells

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
import org.example.data.repository.CellRepository
import org.example.domain.model.Cell

data class CellsUiState(
    val isLoading: Boolean = false,
    val cells: List<Cell> = emptyList(),
    val error: String? = null,
)

/** Загрузка списка ячеек из Supabase. */
class CellsViewModel(
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CellsUiState())
    val uiState: StateFlow<CellsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            cellRepository.listCells()
                .onSuccess { cells -> _uiState.update { it.copy(isLoading = false, cells = cells) } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить ячейки")
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { CellsViewModel() } }
    }
}