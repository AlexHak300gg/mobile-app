package org.example.ui.celldetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.Sensor
import org.example.domain.model.SensorReading
import org.example.domain.model.SensorStatus
import org.example.ui.components.BackHeader
import org.example.ui.components.BadgeTone
import org.example.ui.components.FixBadge
import org.example.ui.components.FixButton
import org.example.ui.components.MetaRow
import org.example.ui.components.OutlinedCard
import org.example.ui.components.SectionLabel
import org.example.ui.components.StateMessage
import org.example.ui.components.severityOf
import org.example.ui.components.timeAgo
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ячейка: датчики и инциденты — в стиле макета. */
@Composable
fun CellDetailScreen(
    cellId: String,
    cellNumber: Int,
    onBack: () -> Unit,
    onReport: () -> Unit = {},
    viewModel: CellDetailViewModel = viewModel(
        key = cellId,
        factory = CellDetailViewModel.Factory(cellId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackHeader(title = "Ячейка №$cellNumber", onBack = onBack)

        when {
            state.isLoading -> StateMessage("Загрузка…", loading = true)

            state.error != null -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = viewModel::load,
            )

            else -> {
                FixButton(text = "Сообщить об инциденте", onClick = onReport, modifier = Modifier.fillMaxWidth())

                SectionLabel("Датчики")
                if (state.sensors.isEmpty()) {
                    Text("Датчики не установлены", style = FixType.body, color = c.textSecondary)
                } else {
                    state.sensors.forEach { sensor ->
                        SensorCard(sensor, state.readings[sensor.id].orEmpty())
                    }
                }

                SectionLabel("Инциденты")
                if (state.incidents.isEmpty()) {
                    Text("Инцидентов нет", style = FixType.body, color = c.textSecondary)
                } else {
                    state.incidents.forEach { IncidentRow(it) }
                }
            }
        }
    }
}

@Composable
private fun SensorCard(sensor: Sensor, readings: List<SensorReading>) {
    val c = Fix.colors
    OutlinedCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(sensor.type.label, style = FixType.subtitle, color = c.text)
                val tone = when (sensor.status) {
                    SensorStatus.ONLINE -> BadgeTone.Success
                    SensorStatus.OFFLINE -> BadgeTone.Neutral
                    SensorStatus.ERROR -> BadgeTone.Danger
                }
                FixBadge(sensor.status.label, tone)
            }
            val latest = readings.firstOrNull()
            if (latest != null) {
                Text("%.2f %s".format(latest.value, sensor.type.unit), style = FixType.title, color = c.link)
                MetaRow(parts = listOf("Последнее показание", formatTimestamp(latest.timestamp)))
                readings.drop(1).take(4).forEach { r ->
                    MetaRow(parts = listOf("%.2f %s".format(r.value, sensor.type.unit), formatTimestamp(r.timestamp)))
                }
            } else {
                Text("Нет показаний", style = FixType.body, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun IncidentRow(incident: Incident) {
    val c = Fix.colors
    val severity = severityOf(incident.type)
    OutlinedCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(incident.type.label, style = FixType.subtitle, color = c.text, modifier = Modifier.weight(1f))
                FixBadge(severity.label, severity.tone)
            }
            if (incident.description.isNotBlank()) {
                Text(incident.description, style = FixType.body, color = c.text)
            }
            val status = when (incident.status) {
                IncidentStatus.PENDING -> "Ожидает"
                IncidentStatus.ACCEPTED -> "В работе"
                IncidentStatus.RESOLVED -> "Устранён"
                IncidentStatus.UNKNOWN -> incident.status.value
            }
            MetaRow(parts = listOf(status, timeAgo(incident.createdAt)))
        }
    }
}

private fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault()).format(Date(millis))
