package org.example.ui.incidentdetail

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
import org.example.domain.model.IncidentStatus
import org.example.ui.components.BackHeader
import org.example.ui.components.BadgeTone
import org.example.ui.components.FixBadge
import org.example.ui.components.FixButton
import org.example.ui.components.MutedCard
import org.example.ui.components.StateMessage
import org.example.ui.components.formatDateTime
import org.example.ui.components.severityOf
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Детали инцидента — в стиле макета (серые плашки «подпись / значение»). */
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
    val c = Fix.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackHeader(title = "Детали инцидента", onBack = onBack)

        val incident = state.incident
        when {
            state.isLoading -> StateMessage("Загрузка…", loading = true)

            state.error != null && incident == null -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = viewModel::load,
            )

            incident != null -> {
                val severity = severityOf(incident.type)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(incident.type.label, style = FixType.heading, color = c.text, modifier = Modifier.weight(1f))
                    FixBadge(severity.label, severity.tone)
                }

                val (statusText, statusTone) = when (incident.status) {
                    IncidentStatus.PENDING -> "Ожидает" to BadgeTone.Warning
                    IncidentStatus.ACCEPTED -> "В работе" to BadgeTone.Info
                    IncidentStatus.RESOLVED -> "Устранён" to BadgeTone.Success
                    IncidentStatus.UNKNOWN -> incident.status.value to BadgeTone.Neutral
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FixBadge(statusText, statusTone)
                    FixBadge(if (incident.mediaUrl != null) "Есть медиа" else "Без медиа", BadgeTone.Neutral)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field("Ячейка", state.cellNumber?.let { "№$it" } ?: "—", Modifier.weight(1f))
                    Field("Время", formatDateTime(incident.createdAt), Modifier.weight(1f))
                }

                Field("Описание", incident.description.ifBlank { "—" })

                if (incident.latitude != null && incident.longitude != null) {
                    Field("Геометка", "%.6f, %.6f".format(incident.latitude, incident.longitude))
                }

                incident.aiAnalysis?.let { Field("Результат ИИ", it) }

                if (incident.status != IncidentStatus.RESOLVED) {
                    FixButton(
                        text = "Завершить инцидент",
                        onClick = viewModel::resolve,
                        loading = state.isResolving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        state.error?.takeIf { state.incident != null }?.let { message ->
            Text(message, style = FixType.caption, color = c.danger)
        }
    }
}

/** Плашка «подпись / значение» (как «Параметры» в макете десктопа). */
@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Fix.colors
    MutedCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = FixType.caption, color = c.textSecondary)
            Text(value, style = FixType.bodyMedium, color = c.text)
        }
    }
}
