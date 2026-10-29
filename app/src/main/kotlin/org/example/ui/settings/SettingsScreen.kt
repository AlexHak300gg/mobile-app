package org.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.ui.components.Avatar
import org.example.ui.components.FACTORY_NAME
import org.example.ui.components.FixChip
import org.example.ui.components.FixIcons
import org.example.ui.components.FixToggle
import org.example.ui.components.MetaRow
import org.example.ui.components.MutedCard
import org.example.ui.components.SectionLabel
import org.example.ui.components.roleLabel
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType
import org.example.ui.theme.ThemeMode

/** Настройки (макет «7 · Настройки»). */
@Composable
fun SettingsScreen(
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Настройки", style = FixType.title, color = c.text)

        // Профиль
        MutedCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
            Avatar(state.user?.fullName, size = 44.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    state.user?.fullName?.ifBlank { null } ?: state.user?.email ?: "—",
                    style = FixType.subtitle,
                    color = c.text,
                )
                MetaRow(parts = listOf(roleLabel(state.user?.role), FACTORY_NAME))
            }
        }

        SectionLabel("Общие")
        ToggleRow(
            title = "Звуковые уведомления",
            subtitle = "Щелчок затвора и сигнал записи видео",
            checked = state.soundEnabled,
            onChange = viewModel::setSoundEnabled,
        )
        ToggleRow(
            title = "Геолокация",
            subtitle = "Определять ячейку по метке и GPS",
            checked = state.geoTagEnabled,
            onChange = viewModel::setGeoTagEnabled,
        )

        SectionLabel("Камера")
        ValueRow("Разрешение", state.resolution, onClick = viewModel::cycleResolution)
        ValueRow("Вспышка", state.flashMode, onClick = viewModel::cycleFlash)

        SectionLabel("Оформление")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FixChip(
                    text = mode.label,
                    selected = state.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        ValueRow("Язык интерфейса", "Русский", onClick = null)

        Spacer(Modifier.height(6.dp))
        MutedCard(onClick = { viewModel.signOut(onSignedOut) }) {
            Text("Выйти из аккаунта", style = FixType.bodyMedium, color = c.danger, modifier = Modifier.weight(1f))
            if (state.isSigningOut) {
                CircularProgressIndicator(color = c.danger, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            }
        }

        state.error?.let { message ->
            Text(message, style = FixType.caption, color = c.danger)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = Fix.colors
    MutedCard {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = FixType.bodyMedium, color = c.text)
            Text(subtitle, style = FixType.caption, color = c.textSecondary)
        }
        FixToggle(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ValueRow(title: String, value: String, onClick: (() -> Unit)?) {
    val c = Fix.colors
    MutedCard(onClick = onClick) {
        Text(title, style = FixType.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, style = FixType.body, color = c.textSecondary)
            Icon(FixIcons.Chev, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}
