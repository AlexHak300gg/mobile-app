package org.example.ui.incidentdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.IncidentStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentDetailScreen(
    incidentId: String,
    onBack: () -> Unit,
    viewModel: IncidentDetailViewModel = viewModel(
        key = incidentId,
        factory = IncidentDetailViewModel.Factory(incidentId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Детали инцидента") },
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
                .verticalScroll(rememberScrollState())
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

                state.error != null && state.incident == null -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = state.error!!,
                                color = MaterialTheme.colorScheme.error,
                            )
                            OutlinedButton(onClick = viewModel::load) { Text("Повторить") }
                        }
                    }
                }

                state.incident != null -> {
                    val incident = state.incident!!

                    DetailCard(title = "Тип инцидента") {
                        Text(
                            text = incident.type.label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }

                    DetailCard(title = "Ячейка") {
                        Text(
                            text = state.cellNumber?.let { "Ячейка №$it" } ?: "—",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }

                    DetailCard(title = "Статус") {
                        StatusChip(incident.status)
                    }

                    DetailCard(title = "Описание") {
                        Text(
                            text = incident.description,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    DetailCard(title = "Время создания") {
                        Text(
                            text = incident.createdAt ?: "Неизвестно",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    if (incident.latitude != null && incident.longitude != null) {
                        DetailCard(title = "Геометка") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "%.6f, %.6f".format(incident.latitude, incident.longitude),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }

                    DetailCard(title = "Медиа") {
                        Text(
                            text = if (incident.mediaUrl != null) "Прикреплено" else "Отсутствует",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (incident.mediaUrl != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    if (incident.aiAnalysis != null) {
                        DetailCard(title = "AI-анализ") {
                            Text(
                                text = incident.aiAnalysis,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    if (incident.status != IncidentStatus.RESOLVED) {
                        if (state.isResolving) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            Button(
                                onClick = viewModel::resolve,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Text("  Завершить инцидент")
                            }
                        }
                    }
                }
            }

            state.error?.takeIf { state.incident != null }?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun DetailCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
private fun StatusChip(status: IncidentStatus) {
    val (text, color) = when (status) {
        IncidentStatus.PENDING -> "Ожидает" to Color(0xFFB45309)
        IncidentStatus.ACCEPTED -> "В работе" to Color(0xFF1D4ED8)
        IncidentStatus.RESOLVED -> "Завершён" to Color(0xFF15803D)
        else -> status.value to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
    )
}
