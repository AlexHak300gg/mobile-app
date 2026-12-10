package org.example.ui.incidents

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.ui.components.BadgeTone
import org.example.ui.components.CellLabel
import org.example.ui.components.CellNaming
import org.example.ui.components.FixBadge
import org.example.ui.components.FixButton
import org.example.ui.components.FixButtonStyle
import org.example.ui.components.FixChip
import org.example.ui.components.MetaRow
import org.example.ui.components.OutlinedCard
import org.example.ui.components.StateMessage
import org.example.ui.components.severityOf
import org.example.ui.components.timeAgo
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Список активных инцидентов (макет «5 · Активные инциденты»). */
@Composable
fun IncidentsScreen(
    onIncidentClick: (Incident) -> Unit = {},
    canManage: Boolean,
    viewModel: IncidentsViewModel = viewModel(factory = IncidentsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors
    val labels = remember(state.cells) { CellNaming.labels(state.cells) }
    val openCount = state.incidents.count { it.status != IncidentStatus.RESOLVED }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Инциденты",
                style = FixType.title,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            FixBadge("$openCount открыто", BadgeTone.Info)
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FixChip("Все", state.filter == IncidentFilter.ALL, { viewModel.setFilter(IncidentFilter.ALL) })
            FixChip("Мои", state.filter == IncidentFilter.MINE, { viewModel.setFilter(IncidentFilter.MINE) })
            FixChip("Критичные", state.filter == IncidentFilter.CRITICAL, { viewModel.setFilter(IncidentFilter.CRITICAL) })
        }

        when {
            state.isLoading && state.incidents.isEmpty() -> StateMessage("Загрузка инцидентов…", loading = true)

            state.error != null && state.incidents.isEmpty() -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = viewModel::retry,
            )

            state.filteredIncidents.isEmpty() -> StateMessage(
                if (state.hasActive) "Нет инцидентов по фильтру" else "Нет инцидентов",
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(state.filteredIncidents, key = { it.id }) { incident ->
                    IncidentCard(
                        incident = incident,
                        label = labels[incident.cellId],
                        canAccept = canManage && (incident.assignedTo == null || incident.assignedTo == state.currentUserId),
                        isAccepting = state.acceptingId == incident.id,
                        onClick = { onIncidentClick(incident) },
                        onAccept = { viewModel.accept(incident.id) },
                    )
                }
            }
        }

        state.error?.takeIf { state.incidents.isNotEmpty() }?.let { message ->
            Text(message, style = FixType.caption, color = c.danger, modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun IncidentCard(
    incident: Incident,
    label: CellLabel?,
    canAccept: Boolean,
    isAccepting: Boolean,
    onClick: () -> Unit,
    onAccept: () -> Unit,
) {
    val c = Fix.colors
    val severity = severityOf(incident.type)
    OutlinedCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    incident.type.label,
                    style = FixType.subtitle,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                FixBadge(severity.label, severity.tone)
            }

            MetaRow(
                parts = listOfNotNull(label?.building, label?.code, timeAgo(incident.createdAt)),
                style = FixType.body,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    incident.status == IncidentStatus.PENDING && canAccept -> FixButton(
                        text = "Принять",
                        onClick = onAccept,
                        large = false,
                        loading = isAccepting,
                        modifier = Modifier.weight(1f),
                    )
                    incident.status == IncidentStatus.ACCEPTED -> FixBadge("В работе", BadgeTone.Info)
                    incident.status == IncidentStatus.RESOLVED -> FixBadge("Устранён", BadgeTone.Info)
                    else -> FixBadge("Ожидает", BadgeTone.Info)
                }
                FixButton(
                    text = "Подробнее",
                    onClick = onClick,
                    style = FixButtonStyle.Outline,
                    large = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
