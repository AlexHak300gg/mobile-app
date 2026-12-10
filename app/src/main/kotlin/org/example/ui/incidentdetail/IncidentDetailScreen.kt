package org.example.ui.incidentdetail

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.domain.model.Incident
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

/**
 * Детали инцидента — в стиле макета (серые плашки «подпись / значение»).
 * [incident] приходит из списка, поэтому экран открывается мгновенно,
 * а view-model дополнительно обновляет данные из репозитория.
 */
@Composable
fun IncidentDetailScreen(
    incident: Incident,
    onBack: () -> Unit,
    canManage: Boolean,
    viewModel: IncidentDetailViewModel = viewModel(
        key = incident.id,
        factory = IncidentDetailViewModel.Factory(incident.id, incident),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = Fix.colors

    // Экран может быть открыт повторно на живой view-model — обновляем статус из БД.
    LaunchedEffect(incident.id) { viewModel.load() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackHeader(title = "Детали инцидента", onBack = onBack)

        val current = state.incident
        when {
            current != null -> IncidentContent(
                incident = current,
                state = state,
                canManage = canManage,
                onAccept = viewModel::accept,
                onResolve = viewModel::resolve,
            )

            state.isLoading -> StateMessage("Загрузка…", loading = true)

            state.error != null -> StateMessage(
                text = state.error!!,
                isError = true,
                actionText = "Повторить",
                onAction = viewModel::load,
            )
        }

        state.error?.takeIf { current != null }?.let { message ->
            Text(message, style = FixType.caption, color = c.danger)
        }
    }
}

@Composable
private fun IncidentContent(
    incident: Incident,
    state: IncidentDetailUiState,
    canManage: Boolean,
    onAccept: () -> Unit,
    onResolve: () -> Unit,
) {
    val severity = severityOf(incident.type)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(incident.type.label, style = FixType.heading, color = Fix.colors.text, modifier = Modifier.weight(1f))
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

    state.media?.let { MediaBlock(it) }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field("Ячейка", state.cellNumber?.let { "№$it" } ?: "—", Modifier.weight(1f))
        Field("Время", formatDateTime(incident.createdAt), Modifier.weight(1f))
    }

    Field("Описание", incident.description.ifBlank { "—" })

    if (incident.latitude != null && incident.longitude != null) {
        Field("Геометка", "%.6f, %.6f".format(incident.latitude, incident.longitude))
    }

    incident.aiAnalysis?.let { Field("Результат ИИ", it) }

    // Кнопки работы с инцидентом: сначала принять, затем завершить.
    when (state.action.takeIf { canManage }) {
        DetailAction.ACCEPT -> FixButton(
            text = "Приступить к работе",
            onClick = onAccept,
            loading = state.isAccepting,
            modifier = Modifier.fillMaxWidth(),
        )
        DetailAction.RESOLVE -> FixButton(
            text = "Закончить работу",
            onClick = onResolve,
            loading = state.isResolving,
            modifier = Modifier.fillMaxWidth(),
        )
        null -> Unit
    }
}

/** Фото или видео инцидента (если медиа есть). */
@Composable
private fun MediaBlock(media: IncidentMediaUiState) {
    val c = Fix.colors
    when {
        media.isLoading -> MutedCard {
            Text("Загрузка медиа…", style = FixType.body, color = c.textSecondary)
        }

        media.isVideo && media.uri != null -> VideoPlayer(media.uri)

        !media.isVideo && media.image != null -> Photo(media.image)

        media.failed -> MutedCard {
            Text("Не удалось загрузить медиа", style = FixType.body, color = c.textSecondary)
        }
    }
}

@Composable
private fun Photo(image: ImageBitmap) {
    Image(
        bitmap = image,
        contentDescription = "Фото инцидента",
        contentScale = ContentScale.FillWidth,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
    )
}

@Composable
private fun VideoPlayer(uri: String) {
    AndroidView(
        factory = { context ->
            VideoView(context).apply {
                setMediaController(MediaController(context))
            }
        },
        update = { view ->
            if (view.tag != uri) {
                view.tag = uri
                view.setVideoURI(Uri.parse(uri))
                view.setOnPreparedListener { player ->
                    player.isLooping = true
                    player.start()
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(12.dp)),
    )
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
