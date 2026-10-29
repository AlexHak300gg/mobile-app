package org.example.ui.celldetail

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
import org.example.data.repository.IncidentRepository
import org.example.data.repository.SensorRepository
import org.example.data.repository.SensorReadingRepository
import org.example.domain.model.Cell
import org.example.domain.model.Incident
import org.example.domain.model.Sensor
import org.example.domain.model.SensorReading

data class CellDetailUiState(
    val isLoading: Boolean = false,
    val cell: Cell? = null,
    val sensors: List<Sensor> = emptyList(),
    val readings: Map<String, List<SensorReading>> = emptyMap(),
    val incidents: List<Incident> = emptyList(),
    val error: String? = null,
) {
    val hasSensors: Boolean get() = sensors.isNotEmpty()
    val hasReadings: Boolean get() = readings.values.any { it.isNotEmpty() }
    val hasIncidents: Boolean get() = incidents.isNotEmpty()
}

class CellDetailViewModel(
    private val cellId: String,
    private val sensorRepository: SensorRepository = ServiceLocator.sensorRepository,
    private val sensorReadingRepository: SensorReadingRepository = ServiceLocator.sensorReadingRepository,
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CellDetailUiState())
    val uiState: StateFlow<CellDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val sensorsResult = sensorRepository.listByCell(cellId)
            val incidentsResult = incidentRepository.listByCell(cellId)

            sensorsResult
                .onSuccess { sensors ->
                    val readingsMap = mutableMapOf<String, List<SensorReading>>()
                    for (sensor in sensors) {
                        val readingsResult = sensorReadingRepository.listBySensor(sensor.id, 20)
                        readingsResult.onSuccess { readings ->
                            readingsMap[sensor.id] = readings
                        }
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sensors = sensors,
                            readings = readingsMap,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить данные")
                    }
                }

            incidentsResult
                .onSuccess { incidents ->
                    _uiState.update { it.copy(incidents = incidents) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(error = error.message ?: "Не удалось загрузить инциденты")
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    companion object {
        fun Factory(cellId: String) = viewModelFactory {
            initializer { CellDetailViewModel(cellId = cellId) }
        }
    }
}
