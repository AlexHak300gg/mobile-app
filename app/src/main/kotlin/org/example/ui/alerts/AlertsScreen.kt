package org.example.ui.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.ui.components.CellLabel
import org.example.ui.components.CellNaming
import org.example.ui.components.FixIcons
import org.example.ui.components.MetaRow
import org.example.ui.components.OutlinedCard
import org.example.ui.components.StateMessage
import org.example.ui.components.parseTimestamp
import org.example.ui.components.timeShort
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Лента оповещений (макет «6 · Оповещения»). */
@Composable
fun AlertsScreen(
    onIncidentClick: (String) -> Unit,
    viewModel: AlertsViewModel = viewModel(factory = AlertsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors
    val labels = remember(state.cells) { CellNaming.labels(state.cells) }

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
            Text("Оповещения", style = FixType.title, color = c.text)
            Text(
                "Прочитать все",
                style = FixType.bodyMedium,
                color = c.link,
                modifier = Modifier.clickable(onClick = viewModel::markAllRead),
            )
        }

        when {
            state.isLoading && state.incidents.isEmpty() -> StateMessage("Загрузка оповещений…", loading = true)
            state.error != null && state.incidents.isEmpty() -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = { viewModel.load() },
            )
            state.incidents.isEmpty() -> StateMessage("Оповещений пока нет")
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.incidents, key = { it.id }) { incident ->
                    val unread = (parseTimestamp(incident.createdAt)?.toEpochMilli() ?: 0L) > state.readAt
                    AlertCard(
                        incident = incident,
                        label = labels[incident.cellId],
                        currentUserId = state.currentUserId,
                        unread = unread,
                        onClick = { onIncidentClick(incident.id) },
                    )
                }
            }
        }
    }
}

private data class AlertLook(
    val title: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val meta: List<String>,
)

@Composable
private fun AlertCard(
    incident: Incident,
    label: CellLabel?,
    currentUserId: String?,
    unread: Boolean,
    onClick: () -> Unit,
) {
    val c = Fix.colors
    val look = when {
        incident.status == IncidentStatus.RESOLVED -> AlertLook(
            "Инцидент устранён", FixIcons.Check, c.success, c.successContainer,
            listOfNotNull(incident.type.label, label?.code),
        )
        incident.status == IncidentStatus.ACCEPTED && incident.assignedTo == currentUserId -> AlertLook(
            "Вам назначена задача", FixIcons.Task, c.link, c.primaryContainer,
            listOfNotNull(incident.type.label, label?.code),
        )
        incident.status == IncidentStatus.ACCEPTED -> AlertLook(
            "Инцидент принят в работу", FixIcons.Bell, c.textSecondary, c.surfaceMuted,
            listOfNotNull(incident.type.label, label?.code),
        )
        else -> AlertLook(
            "Новый инцидент: ${incident.type.label.lowercase()}", FixIcons.Alert, c.danger, c.dangerContainer,
            listOfNotNull(label?.building, label?.code),
        )
    }

    OutlinedCard(onClick = onClick, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(look.iconBg),
            ) {
                Icon(look.icon, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(look.title, style = FixType.bodyMedium, color = c.text)
                MetaRow(parts = look.meta)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(timeShort(incident.createdAt), style = FixType.caption, color = c.textTertiary)
                if (unread) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c.primary))
                }
            }
        }
    }
}
