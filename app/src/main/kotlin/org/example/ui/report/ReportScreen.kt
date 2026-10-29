package org.example.ui.report

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.IncidentType
import org.example.domain.model.Location
import org.example.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    appViewModel: AppViewModel = viewModel(),
    viewModel: ReportViewModel = viewModel(factory = ReportViewModel.Factory(appViewModel)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новый отчёт") },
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
            IncidentTypeSelector(
                selectedType = state.incidentType,
                onSelect = viewModel::selectIncidentType,
            )

            LocationSelector(
                locations = state.locations,
                selectedLocationId = state.selectedLocationId,
                isLoading = state.isLocationsLoading,
                onSelect = viewModel::selectLocation,
            )

            CellSelector(
                cells = state.cells,
                selectedCellId = state.selectedCellId,
                isLoading = state.isCellsLoading,
                onSelect = viewModel::selectCell,
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Описание") },
                minLines = 4,
                maxLines = 8,
                enabled = !state.isSubmitting,
                supportingText = { Text("Качество описания: ${state.descriptionQuality}") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )

            GeoTagToggle(
                includeGeoTag = state.includeGeoTag,
                isLocating = state.isLocating,
                latitude = state.latitude,
                longitude = state.longitude,
                onToggle = viewModel::setIncludeGeoTag,
                onRequestLocation = viewModel::requestLocation,
            )

            MediaStatus(
                mediaPath = state.mediaPath,
                onTakePhoto = viewModel::takePhoto,
            )

            state.error?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.isSubmitting) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Button(
                    onClick = { viewModel.submit { onSubmitted() } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Отправить отчёт")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncidentTypeSelector(
    selectedType: IncidentType,
    onSelect: (IncidentType) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedType.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Тип инцидента *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            IncidentType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.label) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationSelector(
    locations: List<Location>,
    selectedLocationId: String?,
    isLoading: Boolean,
    onSelect: (String?) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val selected = locations.firstOrNull { it.id == selectedLocationId }
    val label = if (isLoading) "Загрузка мест…" else "Место обнаружения"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected?.let { "${it.type.label}: ${it.name}" }.orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = !isLoading,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            locations.forEach { location ->
                DropdownMenuItem(
                    text = { Text("${location.type.label}: ${location.name}") },
                    onClick = {
                        onSelect(location.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun CellSelector(
    cells: List<org.example.domain.model.Cell>,
    selectedCellId: String?,
    isLoading: Boolean,
    onSelect: (String?) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Ячейка *",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isLoading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cells.forEach { cell ->
                    FilterChip(
                        selected = cell.id == selectedCellId,
                        onClick = { onSelect(cell.id) },
                        label = { Text("№${cell.number}") },
                    )
                }
            }

            val selected = cells.firstOrNull { it.id == selectedCellId }
            Text(
                text = selected?.let { "Выбрана: ячейка №${it.number}" } ?: "Выберите номер ячейки",
                style = MaterialTheme.typography.bodySmall,
                color = if (selected != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun GeoTagToggle(
    includeGeoTag: Boolean,
    isLocating: Boolean,
    latitude: Double?,
    longitude: Double?,
    onToggle: (Boolean) -> Unit,
    onRequestLocation: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                text = "Геометка",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = includeGeoTag,
                onCheckedChange = onToggle,
            )
        }
        if (includeGeoTag) {
            if (isLocating) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                OutlinedButton(
                    onClick = onRequestLocation,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Определить местоположение")
                }
            }
            if (latitude != null && longitude != null) {
                Text(
                    text = "%.6f, %.6f".format(latitude, longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MediaStatus(mediaPath: String?, onTakePhoto: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            text = if (mediaPath != null) "Медиа прикреплено" else "Медиа не прикреплено",
            style = MaterialTheme.typography.bodyMedium,
            color = if (mediaPath != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onTakePhoto) {
            Text(if (mediaPath != null) "Снять повторно" else "Снять фото / видео")
        }
    }
}
