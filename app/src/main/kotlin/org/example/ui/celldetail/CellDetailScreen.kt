package org.example.ui.celldetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import org.example.domain.model.SensorType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CellDetailScreen(
    cellId: String,
    cellNumber: Int,
    onBack: () -> Unit,
    viewModel: CellDetailViewModel = viewModel(
        key = cellId,
        factory = CellDetailViewModel.Factory(cellId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ячейка №$cellNumber") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                state.isLoading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.error != null -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(state.error!!, color = MaterialTheme.colorScheme.error)
                            Button(onClick = viewModel::load) { Text("Повторить") }
                        }
                    }
                }

                else -> {
                    Text(
                        text = "Датчики",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.sensors.isEmpty()) {
                        Text(
                            text = "Датчики не установлены",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.sensors.forEach { sensor ->
                            SensorCard(
                                sensor = sensor,
                                readings = state.readings[sensor.id] ?: emptyList(),
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Инциденты",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.incidents.isEmpty()) {
                        Text(
                            text = "Инцидентов нет",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.incidents.forEach { incident ->
                            IncidentRow(incident = incident)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorCard(
    sensor: Sensor,
    readings: List<SensorReading>,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sensor.type.label,
                    style = MaterialTheme.typography.bodyLarge,
                )
                SensorStatusChip(sensor.status)
            }

            if (readings.isNotEmpty()) {
                val latest = readings.first()
                Text(
                    text = "%.2f %s".format(latest.value, sensor.type.unit),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Последнее показание: ${formatTimestamp(latest.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (readings.size > 1) {
                    Text(
                        text = "Предыдущие:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    readings.drop(1).take(4).forEach { reading ->
                        Text(
                            text = "%.2f %s — %s".format(
                                reading.value,
                                sensor.type.unit,
                                formatTimestamp(reading.timestamp),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            } else {
                Text(
                    text = "Нет показаний",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SensorStatusChip(status: SensorStatus) {
    val (text, color) = when (status) {
        SensorStatus.ONLINE -> "Онлайн" to MaterialTheme.colorScheme.primary
        SensorStatus.OFFLINE -> "Офлайн" to MaterialTheme.colorScheme.onSurfaceVariant
        SensorStatus.ERROR -> "Ошибка" to MaterialTheme.colorScheme.error
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
}

@Composable
private fun IncidentRow(incident: Incident) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = incident.type.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                IncidentStatusChip(incident.status)
            }
            Text(
                text = incident.description,
                style = MaterialTheme.typography.bodyMedium,
            )
            incident.createdAt?.let { createdAt ->
                Text(
                    text = createdAt,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IncidentStatusChip(status: IncidentStatus) {
    val (text, color) = when (status) {
        IncidentStatus.PENDING -> "Ожидает" to MaterialTheme.colorScheme.tertiary
        IncidentStatus.ACCEPTED -> "В работе" to MaterialTheme.colorScheme.primary
        IncidentStatus.RESOLVED -> "Завершён" to MaterialTheme.colorScheme.secondary
        else -> status.value to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
    )
}

private fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("dd.MM.yy HH:mm:ss", Locale.getDefault()).format(Date(millis))
