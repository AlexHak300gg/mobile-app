package org.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.core.ServiceLocator
import org.example.domain.model.Incident
import org.example.domain.model.AuthUser
import org.example.ui.components.MainTab

sealed interface AppScreen {
    data object Loading : AppScreen
    data object Auth : AppScreen
    data object Cells : AppScreen
    data object Camera : AppScreen
    data object Report : AppScreen
    data object Incidents : AppScreen
    data object Alerts : AppScreen
    data object Settings : AppScreen

    /** Инцидент передаётся целиком: экран открывается мгновенно, без ожидания загрузки. */
    data class IncidentDetail(val incident: Incident) : AppScreen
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

/** Роль пользователя determines, какие экраны и вкладки доступны. */
enum class AppRole {
    OPERATOR,   // обходит ячейки, создаёт инциденты (в БД — inspector)
    REPAIRMAN,  // принимает и устраняет инциденты (в БД — operator)
    ADMIN,
}

private fun appRole(role: String): AppRole = when (role) {
    "operator" -> AppRole.REPAIRMAN
    "admin" -> AppRole.ADMIN
    else -> AppRole.OPERATOR
}

class AppViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    /** Роль текущего пользователя (определяется при старте). */
    private val _role = MutableStateFlow<AppRole?>(null)
    val role: StateFlow<AppRole?> = _role.asStateFlow()

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.Loading)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _pendingMediaPath = MutableStateFlow<String?>(null)
    val pendingMediaPath: StateFlow<String?> = _pendingMediaPath.asStateFlow()

    /** Ячейка, с которой работает оператор (последняя открытая). */
    private val _currentCellId = MutableStateFlow<String?>(null)
    val currentCellId: StateFlow<String?> = _currentCellId.asStateFlow()

    /** Последняя вкладка — туда возвращаемся из камеры и подэкранов. */
    private var lastTab: AppScreen = AppScreen.Cells

    init {
        viewModelScope.launch {
            val user = authRepository.currentUser()
            if (user == null) openAuth() else onLoggedIn(user)
        }
    }

    private fun go(screen: AppScreen) {
        if (screen.tab != null) lastTab = screen
        _screen.update { screen }
    }

    fun openAuth() {
        _role.value = null
        _currentCellId.value = null
        clearPendingMedia()
        go(AppScreen.Auth)
    }

    fun onLoggedIn(user: AuthUser) {
        _role.value = appRole(user.role)
        openHome()
    }

    /** Главный экран после входа — зависит от роли. */
    fun openHome() = go(if (_role.value == AppRole.REPAIRMAN) AppScreen.Incidents else AppScreen.Cells)

    fun openCells() = go(AppScreen.Cells)
    fun openCamera() = go(AppScreen.Camera)
    fun openReport() = go(AppScreen.Report)
    fun openIncidents() = go(AppScreen.Incidents)
    fun openAlerts() = go(AppScreen.Alerts)
    fun openSettings() = go(AppScreen.Settings)
    fun openIncidentDetail(incident: Incident) = go(AppScreen.IncidentDetail(incident))

    fun openCellDetail(cellId: String, cellNumber: Int) {
        _currentCellId.value = cellId
        go(AppScreen.CellDetail(cellId, cellNumber))
    }

    fun selectCell(cellId: String?) {
        _currentCellId.value = cellId
    }

    /** Назад из подэкрана — на последнюю вкладку. */
    fun back() = go(lastTab)

    /** Вкладки нижней панели зависят от роли. */
    fun availableTabs(): List<MainTab> = when (_role.value) {
        AppRole.REPAIRMAN -> listOf(MainTab.Incidents, MainTab.Settings)
        else -> listOf(MainTab.Cells, MainTab.Camera, MainTab.Incidents, MainTab.Settings)
    }

    /** Может ли текущий пользователь создавать инциденты (только оператор). */
    fun canCreateIncidents(): Boolean = _role.value != AppRole.REPAIRMAN

    /** Может ли текущий пользователь принимать/устранять инциденты (только ремонтник). */
    fun canManageIncidents(): Boolean = _role.value == AppRole.REPAIRMAN || _role.value == AppRole.ADMIN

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
