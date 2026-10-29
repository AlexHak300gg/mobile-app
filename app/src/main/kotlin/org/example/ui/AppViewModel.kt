package org.example.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.example.core.ServiceLocator
import org.example.ui.components.MainTab

sealed interface AppScreen {
    data object Auth : AppScreen
    data object Cells : AppScreen
    data object Camera : AppScreen
    data object Report : AppScreen
    data object Incidents : AppScreen
    data object Alerts : AppScreen
    data object Settings : AppScreen
    data class IncidentDetail(val incidentId: String) : AppScreen
    data class CellDetail(val cellId: String, val cellNumber: Int) : AppScreen
}

/** Вкладка нижней панели, к которой относится экран (null — экран без панели). */
val AppScreen.tab: MainTab?
    get() = when (this) {
        AppScreen.Cells -> MainTab.Cells
        AppScreen.Incidents -> MainTab.Incidents
        AppScreen.Alerts -> MainTab.Alerts
        AppScreen.Settings -> MainTab.Settings
        else -> null
    }

class AppViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    private val _screen = MutableStateFlow<AppScreen>(
        if (authRepository.isLoggedIn()) AppScreen.Cells else AppScreen.Auth,
    )
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _pendingMediaPath = MutableStateFlow<String?>(null)
    val pendingMediaPath: StateFlow<String?> = _pendingMediaPath.asStateFlow()

    /** Ячейка, с которой работает оператор (последняя открытая) — подставляется в камеру и отчёт. */
    private val _currentCellId = MutableStateFlow<String?>(null)
    val currentCellId: StateFlow<String?> = _currentCellId.asStateFlow()

    /** Последняя вкладка — туда возвращаемся из камеры и подэкранов. */
    private var lastTab: AppScreen = AppScreen.Cells

    private fun go(screen: AppScreen) {
        if (screen.tab != null) lastTab = screen
        _screen.update { screen }
    }

    fun openAuth() = go(AppScreen.Auth)

    /** Главный экран после входа — сетка ячеек. */
    fun openHome() = go(AppScreen.Cells)
    fun openCells() = go(AppScreen.Cells)
    fun openCamera() = go(AppScreen.Camera)
    fun openReport() = go(AppScreen.Report)
    fun openIncidents() = go(AppScreen.Incidents)
    fun openAlerts() = go(AppScreen.Alerts)
    fun openSettings() = go(AppScreen.Settings)
    fun openIncidentDetail(incidentId: String) = go(AppScreen.IncidentDetail(incidentId))

    fun openCellDetail(cellId: String, cellNumber: Int) {
        _currentCellId.value = cellId
        go(AppScreen.CellDetail(cellId, cellNumber))
    }

    fun selectCell(cellId: String?) {
        _currentCellId.value = cellId
    }

    /** Назад из подэкрана — на последнюю вкладку. */
    fun back() = go(lastTab)

    fun openTab(tab: MainTab) = when (tab) {
        MainTab.Cells -> openCells()
        MainTab.Camera -> openCamera()
        MainTab.Incidents -> openIncidents()
        MainTab.Alerts -> openAlerts()
        MainTab.Settings -> openSettings()
    }

    fun onMediaCaptured(path: String) {
        _pendingMediaPath.value = path
        openReport()
    }

    fun clearPendingMedia() {
        _pendingMediaPath.value = null
    }
}
