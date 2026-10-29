package org.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.ui.auth.LoginScreen
import org.example.ui.camera.CameraScreen
import org.example.ui.cells.CellsScreen
import org.example.ui.celldetail.CellDetailScreen
import org.example.ui.home.HomeScreen
import org.example.ui.incidentdetail.IncidentDetailScreen
import org.example.ui.incidents.IncidentsScreen
import org.example.ui.report.ReportScreen
import org.example.ui.settings.SettingsScreen
import org.example.ui.theme.MobileAppTheme

@Composable
fun App() {
    MobileAppTheme {
        val viewModel: AppViewModel = viewModel()
        val screen by viewModel.screen.collectAsStateWithLifecycle()

        val isRoot = screen == AppScreen.Home || screen == AppScreen.Auth
        BackHandler(enabled = !isRoot) {
            if (screen == AppScreen.Report) viewModel.clearPendingMedia()
            viewModel.openHome()
        }

        when (screen) {
            AppScreen.Auth -> LoginScreen(onLoggedIn = viewModel::openHome)

            AppScreen.Home -> HomeScreen(
                onOpenCells = viewModel::openCells,
                onOpenCamera = viewModel::openCamera,
                onOpenReport = viewModel::openReport,
                onOpenIncidents = viewModel::openIncidents,
                onOpenSettings = viewModel::openSettings,
            )

            AppScreen.Cells -> CellsScreen(
                onBack = viewModel::openHome,
                onCellClick = viewModel::openCellDetail,
            )

            AppScreen.Camera -> CameraScreen(
                onBack = viewModel::openHome,
                onCaptured = viewModel::onMediaCaptured,
            )

            AppScreen.Report -> ReportScreen(
                onBack = {
                    viewModel.clearPendingMedia()
                    viewModel.openHome()
                },
                onSubmitted = {
                    viewModel.clearPendingMedia()
                    viewModel.openIncidents()
                },
            )

            AppScreen.Incidents -> IncidentsScreen(
                onBack = viewModel::openHome,
                onIncidentClick = viewModel::openIncidentDetail,
            )

            is AppScreen.IncidentDetail -> {
                val detailScreen = screen as AppScreen.IncidentDetail
                IncidentDetailScreen(
                    incidentId = detailScreen.incidentId,
                    onBack = viewModel::openIncidents,
                )
            }

            is AppScreen.CellDetail -> {
                val detailScreen = screen as AppScreen.CellDetail
                CellDetailScreen(
                    cellId = detailScreen.cellId,
                    cellNumber = detailScreen.cellNumber,
                    onBack = viewModel::openCells,
                )
            }

            AppScreen.Settings -> SettingsScreen(
                onBack = viewModel::openHome,
                onSignedOut = viewModel::openAuth,
            )
        }
    }
}
