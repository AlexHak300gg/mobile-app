package org.example.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.example.core.ServiceLocator

sealed interface AppScreen {
    data object Auth : AppScreen
    data object Home : AppScreen
    data object Cells : AppScreen
    data object Camera : AppScreen
    data object Report : AppScreen
    data object Incidents : AppScreen
    data object Settings : AppScreen
    data class IncidentDetail(val incidentId: String) : AppScreen
    data class CellDetail(val cellId: String, val cellNumber: Int) : AppScreen
}

class AppViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    private val _screen = MutableStateFlow<AppScreen>(
        if (authRepository.isLoggedIn()) AppScreen.Home else AppScreen.Auth,
    )
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _pendingMediaPath = MutableStateFlow<String?>(null)
    val pendingMediaPath: StateFlow<String?> = _pendingMediaPath.asStateFlow()

    fun openAuth() = _screen.update { AppScreen.Auth }
    fun openHome() = _screen.update { AppScreen.Home }
    fun openCells() = _screen.update { AppScreen.Cells }
    fun openCamera() = _screen.update { AppScreen.Camera }
    fun openReport() = _screen.update { AppScreen.Report }
    fun openIncidents() = _screen.update { AppScreen.Incidents }
    fun openSettings() = _screen.update { AppScreen.Settings }
    fun openIncidentDetail(incidentId: String) = _screen.update { AppScreen.IncidentDetail(incidentId) }
    fun openCellDetail(cellId: String, cellNumber: Int) = _screen.update { AppScreen.CellDetail(cellId, cellNumber) }

    fun onMediaCaptured(path: String) {
        _pendingMediaPath.value = path
        openReport()
    }

    fun clearPendingMedia() {
        _pendingMediaPath.value = null
    }
}
