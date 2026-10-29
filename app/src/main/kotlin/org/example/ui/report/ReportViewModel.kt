package org.example.ui.report

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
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
import org.example.data.repository.IncidentRepository
import org.example.data.repository.LocationRepository
import org.example.domain.location.GeoPoint
import org.example.domain.location.LocationHelper
import org.example.domain.model.Cell
import org.example.domain.model.IncidentType
import org.example.domain.model.Location
import org.example.ui.AppViewModel

data class ReportUiState(
    val isCellsLoading: Boolean = false,
    val cells: List<Cell> = emptyList(),
    val selectedCellId: String? = null,
    val description: String = "",
    val mediaPath: String? = null,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val incidentType: IncidentType = IncidentType.OTHER,
    val isLocationsLoading: Boolean = false,
    val locations: List<Location> = emptyList(),
    val selectedLocationId: String? = null,
    val includeGeoTag: Boolean = false,
    val isLocating: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    val selectedCell: Cell?
        get() = cells.firstOrNull { it.id == selectedCellId }

    val selectedLocation: Location?
        get() = locations.firstOrNull { it.id == selectedLocationId }

    val descriptionQuality: String
        get() {
            val len = description.trim().length
            return when {
                len < 10 -> "Слишком короткое"
                len < 120 -> "Достаточное"
                else -> "Отличное"
            }
        }

    val isGeoTagAvailable: Boolean
        get() = includeGeoTag && latitude != null && longitude != null
}

class ReportViewModel(
    private val appViewModel: AppViewModel,
    private val app: Application = ServiceLocator.application,
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
    private val locationRepository: LocationRepository = ServiceLocator.locationRepository,
) : ViewModel() {

    private val locationHelper = LocationHelper(app)

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appViewModel.pendingMediaPath.collect { path ->
                _uiState.update { it.copy(mediaPath = path) }
            }
        }
        loadCells()
        loadLocations()
    }

    private fun loadCells() {
        _uiState.update { it.copy(isCellsLoading = true, error = null) }
        viewModelScope.launch {
            cellRepository.listCells()
                .onSuccess { cells ->
                    _uiState.update {
                        it.copy(
                            isCellsLoading = false,
                            cells = cells,
                            selectedCellId = it.selectedCellId ?: cells.firstOrNull()?.id,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isCellsLoading = false, error = error.message ?: "Ошибка") }
                }
        }
    }

    private fun loadLocations() {
        _uiState.update { it.copy(isLocationsLoading = true) }
        viewModelScope.launch {
            locationRepository.listLocations()
                .onSuccess { locations ->
                    _uiState.update {
                        it.copy(
                            isLocationsLoading = false,
                            locations = locations,
                            selectedLocationId = it.selectedLocationId ?: locations.firstOrNull()?.id,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLocationsLoading = false, error = error.message ?: "Ошибка загрузки мест") }
                }
        }
    }

    fun selectCell(cellId: String?) = _uiState.update { it.copy(selectedCellId = cellId, error = null) }

    fun selectLocation(locationId: String?) = _uiState.update { it.copy(selectedLocationId = locationId, error = null) }

    fun selectIncidentType(type: IncidentType) = _uiState.update { it.copy(incidentType = type, error = null) }

    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value, error = null) }

    fun setIncludeGeoTag(include: Boolean) {
        _uiState.update { it.copy(includeGeoTag = include) }
        if (include && !locationHelper.hasPermission()) {
            _uiState.update { it.copy(error = "Для геометки нужно разрешение на геолокацию") }
        }
    }

    fun requestLocation() {
        if (_uiState.value.isLocating) return
        if (!locationHelper.hasPermission()) {
            _uiState.update { it.copy(error = "Нет разрешения на геолокацию") }
            return
        }
        _uiState.update { it.copy(isLocating = true, error = null) }
        viewModelScope.launch {
            val geoPoint: GeoPoint? = locationHelper.getCurrentLocation()
            _uiState.update {
                it.copy(
                    isLocating = false,
                    latitude = geoPoint?.latitude,
                    longitude = geoPoint?.longitude,
                    error = if (geoPoint == null && it.includeGeoTag) "Не удалось определить местоположение" else null,
                )
            }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    fun takePhoto() = appViewModel.openCamera()

    fun submit(onCreated: (String) -> Unit) {
        val state = _uiState.value
        if (state.isSubmitting) return
        val cellId = state.selectedCellId
        if (cellId == null) {
            _uiState.update { it.copy(error = "Выберите ячейку") }
            return
        }
        if (state.description.isBlank()) {
            _uiState.update { it.copy(error = "Введите описание") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            val createResult = incidentRepository.create(
                cellId = cellId,
                description = state.description,
                mediaUrl = state.mediaPath,
                type = state.incidentType,
                latitude = if (state.includeGeoTag) state.latitude else null,
                longitude = if (state.includeGeoTag) state.longitude else null,
            )
            createResult
                .onSuccess { incident ->
                    incidentRepository.triggerAnalysis(incident.id)
                    _uiState.update { it.copy(isSubmitting = false) }
                    onCreated(incident.id)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isSubmitting = false, error = error.message ?: "Не удалось создать отчёт")
                    }
                }
        }
    }

    companion object {
        fun Factory(appViewModel: AppViewModel) = viewModelFactory {
            initializer { ReportViewModel(appViewModel = appViewModel) }
        }
    }
}
