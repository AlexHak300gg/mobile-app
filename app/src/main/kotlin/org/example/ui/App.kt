package org.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.core.ServiceLocator
import org.example.ui.alerts.AlertsScreen
import org.example.ui.auth.LoginScreen
import org.example.ui.camera.CameraScreen
import org.example.ui.celldetail.CellDetailScreen
import org.example.ui.cells.CellsScreen
import org.example.ui.components.FixTabBar
import org.example.ui.incidentdetail.IncidentDetailScreen
import org.example.ui.incidents.IncidentsScreen
import org.example.ui.report.ReportScreen
import org.example.ui.settings.SettingsScreen
import org.example.ui.theme.Fix
import org.example.ui.theme.MobileAppTheme
import org.example.ui.theme.ThemeMode

@Composable
fun App() {
    val themeValue by ServiceLocator.settingsDataStore.themeMode.collectAsState(initial = "system")
    MobileAppTheme(themeMode = ThemeMode.from(themeValue)) {
        val viewModel: AppViewModel = viewModel()
        val screen by viewModel.screen.collectAsStateWithLifecycle()

        // Цвет иконок статус-бара и навигации — под тему приложения (камера всегда тёмная).
        val view = LocalView.current
        val lightBars = !Fix.colors.isDark && screen != AppScreen.Camera
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }
        }

        val isRoot = screen == AppScreen.Cells || screen == AppScreen.Auth
        BackHandler(enabled = !isRoot) {
            when {
                screen == AppScreen.Report -> {
                    viewModel.clearPendingMedia()
                    viewModel.back()
                }
                screen.tab != null -> viewModel.openCells()
                else -> viewModel.back()
            }
        }

        // Камера рисует себя на весь экран (тёмный градиент под статус-баром).
        if (screen == AppScreen.Camera) {
            CameraScreen(
                onBack = viewModel::back,
                onCaptured = viewModel::onMediaCaptured,
                onOpenSettings = viewModel::openSettings,
                appViewModel = viewModel,
            )
            return@MobileAppTheme
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Fix.colors.background)
                .statusBarsPadding(),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ScreenContent(screen, viewModel)
            }
            screen.tab?.let { tab ->
                FixTabBar(selected = tab, onSelect = viewModel::openTab)
            }
        }
    }
}

@Composable
private fun ScreenContent(screen: AppScreen, viewModel: AppViewModel) {
    when (screen) {
        AppScreen.Auth -> LoginScreen(onLoggedIn = viewModel::openHome)

        AppScreen.Cells -> CellsScreen(onCellClick = viewModel::openCellDetail)

        AppScreen.Camera -> Unit // отрисовывается выше

        AppScreen.Report -> ReportScreen(
            onBack = {
                viewModel.clearPendingMedia()
                viewModel.back()
            },
            onSubmitted = {
                viewModel.clearPendingMedia()
                viewModel.openIncidents()
            },
        )

        AppScreen.Incidents -> IncidentsScreen(onIncidentClick = viewModel::openIncidentDetail)

        AppScreen.Alerts -> AlertsScreen(onIncidentClick = viewModel::openIncidentDetail)

        is AppScreen.IncidentDetail -> IncidentDetailScreen(
            incidentId = screen.incidentId,
            onBack = viewModel::back,
        )

        is AppScreen.CellDetail -> CellDetailScreen(
            cellId = screen.cellId,
            cellNumber = screen.cellNumber,
            onBack = viewModel::openCells,
            onReport = viewModel::openCamera,
        )

        AppScreen.Settings -> SettingsScreen(onSignedOut = viewModel::openAuth)
    }
}
