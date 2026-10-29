package org.example.ui.report

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.core.ServiceLocator
import org.example.domain.model.IncidentType
import org.example.ui.AppViewModel
import org.example.ui.components.BackHeader
import org.example.ui.components.CellNaming
import org.example.ui.components.FixButton
import org.example.ui.components.FixButtonStyle
import org.example.ui.components.FixChip
import org.example.ui.components.FixIcons
import org.example.ui.components.FixSelectField
import org.example.ui.components.MetaRow
import org.example.ui.components.SectionLabel
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Критичность из макета. В БД пока нет поля — значение живёт только в форме. */
private enum class ReportSeverity(val label: String) { Low("Низкая"), Medium("Средняя"), High("Высокая") }

/** Форма отчёта об инциденте (макет «4 · Отчёт об инциденте»). */
@Composable
fun ReportScreen(
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    appViewModel: AppViewModel = viewModel(),
    viewModel: ReportViewModel = viewModel(factory = ReportViewModel.Factory(appViewModel)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentCellId by appViewModel.currentCellId.collectAsStateWithLifecycle()
    val geoEnabled by ServiceLocator.settingsDataStore.geoTagEnabled.collectAsState(initial = false)
    val c = Fix.colors

    var severity by rememberSaveable { mutableStateOf(ReportSeverity.High) }
    var typeMenu by remember { mutableStateOf(false) }
    var cellMenu by remember { mutableStateOf(false) }

    // Ячейка, открытая на сетке, подставляется автоматически.
    LaunchedEffect(currentCellId, state.cells) {
        if (currentCellId != null && state.cells.any { it.id == currentCellId }) viewModel.selectCell(currentCellId)
    }
    // Геометка включается из настроек («Геолокация»).
    val context = LocalContext.current
    LaunchedEffect(geoEnabled) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (geoEnabled && granted && !state.includeGeoTag) {
            viewModel.setIncludeGeoTag(true)
            viewModel.requestLocation()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!text.isNullOrBlank()) {
                val joined = listOf(state.description.trim(), text.trim()).filter { it.isNotEmpty() }.joinToString(" ")
                viewModel.onDescriptionChange(joined)
            }
        }
    }

    val labels = remember(state.cells) { CellNaming.labels(state.cells) }
    val selectedLabel = state.selectedCellId?.let { labels[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BackHeader(title = "Отчёт об инциденте", onBack = onBack)

        // Ячейка (нажатие — выбор другой)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.primaryContainer)
                    .clickable { cellMenu = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FixIcons.Pin, contentDescription = null, tint = c.link, modifier = Modifier.size(20.dp))
                if (selectedLabel != null) {
                    MetaRow(
                        parts = listOf(selectedLabel.building, "ячейка ${selectedLabel.code}"),
                        style = FixType.bodyMedium,
                        color = c.text,
                    )
                } else {
                    Text(
                        if (state.isCellsLoading) "Загрузка ячеек…" else "Выберите ячейку",
                        style = FixType.bodyMedium,
                        color = c.text,
                    )
                }
            }
            DropdownMenu(expanded = cellMenu, onDismissRequest = { cellMenu = false }) {
                state.cells.forEach { cell ->
                    val l = labels[cell.id]
                    DropdownMenuItem(
                        text = {
                            if (l != null) {
                                MetaRow(parts = listOf(l.building, l.code), style = FixType.body, color = c.text)
                            } else {
                                Text("Ячейка №${cell.number}", style = FixType.body, color = c.text)
                            }
                        },
                        onClick = {
                            viewModel.selectCell(cell.id)
                            appViewModel.selectCell(cell.id)
                            cellMenu = false
                        },
                    )
                }
            }
        }

        // Тип инцидента
        Box {
            FixSelectField(
                label = "Тип инцидента",
                value = state.incidentType.label,
                placeholder = "Выберите тип",
                onClick = { typeMenu = true },
            )
            DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                IncidentType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type.label, style = FixType.body) },
                        onClick = {
                            viewModel.selectIncidentType(type)
                            typeMenu = false
                        },
                    )
                }
            }
        }

        // Критичность
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Критичность")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportSeverity.entries.forEach { s ->
                    FixChip(s.label, selected = severity == s, onClick = { severity = s }, modifier = Modifier.weight(1f))
                }
            }
        }

        // Описание + голосовой ввод
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Описание")
            val shape = RoundedCornerShape(8.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .clip(shape)
                    .background(c.surface)
                    .border(1.dp, c.border, shape)
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicTextField(
                    value = state.description,
                    onValueChange = viewModel::onDescriptionChange,
                    enabled = !state.isSubmitting,
                    textStyle = FixType.body.copy(color = c.text),
                    cursorBrush = SolidColor(c.primary),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (state.description.isEmpty()) {
                                Text("Опишите инцидент или надиктуйте голосом", style = FixType.body, color = c.textTertiary)
                            }
                            inner()
                        }
                    },
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c.primary)
                            .clickable {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Опишите инцидент")
                                runCatching { speechLauncher.launch(intent) }
                            },
                    ) {
                        Icon(FixIcons.Mic, contentDescription = "Голосовой ввод", tint = c.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Фото и видео
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Фото и видео")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.mediaPath != null) {
                    MediaTile(filled = true, onClick = viewModel::takePhoto)
                }
                MediaTile(filled = false, onClick = viewModel::takePhoto)
            }
        }

        Spacer(Modifier.height(8.dp))

        state.error?.let { message ->
            Text(message, style = FixType.body, color = c.danger, modifier = Modifier.clickable(onClick = viewModel::dismissError))
        }

        FixButton(
            text = "Отправить отчёт",
            onClick = { viewModel.submit { onSubmitted() } },
            loading = state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )
        FixButton(
            text = "Инцидентов нет",
            onClick = onBack,
            style = FixButtonStyle.Secondary,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Плитка медиа 72×72: заполненная — прикреплённый снимок, пустая с «+» — снять ещё. */
@Composable
private fun MediaTile(filled: Boolean, onClick: () -> Unit) {
    val c = Fix.colors
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(72.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(c.surfaceMuted) else Modifier.border(1.5.dp, c.border, shape))
            .clickable(onClick = onClick),
    ) {
        Icon(
            if (filled) FixIcons.Image else FixIcons.Plus,
            contentDescription = if (filled) "Прикреплённое медиа" else "Добавить фото или видео",
            tint = c.textSecondary,
            modifier = Modifier.size(24.dp),
        )
    }
}
