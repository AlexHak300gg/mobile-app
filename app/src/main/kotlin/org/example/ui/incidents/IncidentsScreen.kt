package org.example.ui.incidents

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentsScreen(
    onBack: () -> Unit,
    onIncidentClick: (String) -> Unit = {},
    viewModel: IncidentsViewModel = viewModel(factory = IncidentsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Активные инциденты") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            FilterBar(
                filter = state.filter,
                searchQuery = state.searchQuery,
                selectedType = state.selectedType,
                onFilterChange = viewModel::setFilter,
                onSearchChange = viewModel::setSearchQuery,
                onTypeSelect = viewModel::selectType,
            )

            when {
                state.isLoading && state.incidents.isEmpty() -> CenterBox { CircularProgressIndicator() }

                state.error != null && state.incidents.isEmpty() -> CenterBox {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = viewModel::retry) { Text("Повторить") }
                    }
                }

                !state.hasActive -> CenterBox {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Нет активных инцидентов",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.filteredIncidents, key = { it.id }) { incident ->
                        IncidentCard(
                            incident = incident,
                            isAccepting = state.acceptingId == incident.id,
                            onClick = { onIncidentClick(incident.id) },
                            onAccept = { viewModel.accept(incident.id) },
                        )
                    }
                }
            }

            state.error?.takeIf { state.incidents.isNotEmpty() }?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterBar(
    filter: IncidentFilter,
    searchQuery: String,
    selectedType: IncidentType?,
    onFilterChange: (IncidentFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onTypeSelect: (IncidentType?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Поиск") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filter == IncidentFilter.ALL,
                onClick = { onFilterChange(IncidentFilter.ALL) },
                label = { Text("Все") },
            )
            FilterChip(
                selected = filter == IncidentFilter.PENDING,
                onClick = { onFilterChange(IncidentFilter.PENDING) },
                label = { Text("Ожидают") },
            )
            FilterChip(
                selected = filter == IncidentFilter.ACCEPTED,
                onClick = { onFilterChange(IncidentFilter.ACCEPTED) },
                label = { Text("В работе") },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            IncidentType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { onTypeSelect(if (selectedType == type) null else type) },
                    label = { Text(type.label) },
                )
            }
        }
    }
}

@Composable
private fun IncidentCard(
    incident: Incident,
    isAccepting: Boolean,
    onClick: () -> Unit,
    onAccept: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusLabel(incident.status)
                Text(
                    text = incident.createdAt ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = incident.type.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )

            Text(
                text = incident.description,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp),
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = mediaText(incident.mediaUrl),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (incident.status == IncidentStatus.PENDING) {
                    Button(onClick = onAccept, enabled = !isAccepting) {
                        if (isAccepting) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(4.dp),
                                color = Color.White,
                            )
                        } else {
                            Icon(Icons.Default.Done, contentDescription = null)
                            Text(
                                text = "  Принять в работу",
                                modifier = Modifier.padding(start = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLabel(status: IncidentStatus) {
    val (text, color) = when (status) {
        IncidentStatus.PENDING -> "Ожидает" to Color(0xFFB45309)
        IncidentStatus.ACCEPTED -> "В работе" to Color(0xFF1D4ED8)
        else -> status.value to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
}

private fun mediaText(mediaUrl: String?): String =
    if (mediaUrl.isNullOrBlank()) "Без медиа" else "С медиа"

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}
