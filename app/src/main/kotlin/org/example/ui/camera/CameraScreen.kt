package org.example.ui.camera

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.core.ServiceLocator
import org.example.domain.model.Cell
import org.example.ui.AppViewModel
import org.example.ui.components.CellNaming
import org.example.ui.components.CircleIconButton
import org.example.ui.components.FixButton
import org.example.ui.components.FixIcons
import org.example.ui.components.MetaRow
import org.example.ui.components.Pill
import org.example.ui.theme.FixType

// Цвета оверлея камеры из макета — одинаковы в обеих темах.
private val OverlayGlass = Color.White.copy(alpha = 0.16f)
private val OverlayText = Color(0xFFF2F4F7)
private val OverlayDark = Color(0xFF2A2D30)
private val RecordRed = Color(0xFFFF6369)

/**
 * Камера (макет «3 · Камера»): превью, «Назад»/«Настройки», ячейка, переключатель «Фото»/«Видео»,
 * затвор и таймер записи (лимит 60 секунд). Медиа загружается в Storage и передаётся в отчёт.
 */
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    onCaptured: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
    appViewModel: AppViewModel = viewModel(),
    viewModel: CameraViewModel = viewModel(factory = CameraViewModel.factory(onCaptured)),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentCellId by appViewModel.currentCellId.collectAsStateWithLifecycle()
    val cells by produceState(initialValue = emptyList<Cell>()) {
        value = ServiceLocator.cellRepository.listCells().getOrNull().orEmpty()
    }
    val cellLabel = remember(cells, currentCellId) { currentCellId?.let { CellNaming.labels(cells)[it] } }

    val previewView = remember { PreviewView(context) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionState(context)
    }

    // Первый показ экрана: проверяем разрешения и при необходимости запрашиваем.
    LaunchedEffect(Unit) {
        if (!viewModel.refreshPermissionState(context)) {
            permissionLauncher.launch(CameraViewModel.REQUIRED_PERMISSIONS)
        }
    }

    // Камера живёт ровно столько, сколько открыт экран.
    DisposableEffect(lifecycleOwner) {
        viewModel.attachPreview(previewView)
        viewModel.bindToLifecycle(lifecycleOwner)

        // Перепроверка разрешений после возврата из системных настроек.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.unbind()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF4D525C), Color(0xFF171A1F)))),
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        if (!state.hasPermission) {
            PermissionRationale(
                onRequest = { permissionLauncher.launch(CameraViewModel.REQUIRED_PERMISSIONS) },
            )
            return@Box
        }

        // Верхняя панель
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(
                FixIcons.Back, "Назад", onBack,
                size = 44.dp, iconSize = 22.dp, background = OverlayGlass, tint = OverlayText,
            )
            val message = state.message ?: if (state.isCameraReady) null else "Запуск камеры…"
            if (message != null) {
                Text(
                    message,
                    style = FixType.captionMedium,
                    color = OverlayText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(Pill)
                        .background(OverlayGlass)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            CircleIconButton(
                FixIcons.Settings, "Настройки", onOpenSettings,
                size = 44.dp, iconSize = 22.dp, background = OverlayGlass, tint = OverlayText,
            )
        }

        // Нижняя панель
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isRecording) {
                Text(state.countdownText, style = FixType.heading, color = RecordRed)
            }

            if (cellLabel != null) {
                Row(
                    modifier = Modifier
                        .clip(Pill)
                        .background(OverlayGlass)
                        .padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(FixIcons.Pin, contentDescription = null, tint = OverlayText, modifier = Modifier.size(16.dp))
                    MetaRow(
                        parts = listOf(cellLabel.building, "ячейка ${cellLabel.code}"),
                        style = FixType.captionMedium,
                        color = OverlayText,
                    )
                }
            }

            ModeSwitch(
                mode = state.mode,
                enabled = !state.isRecording,
                onSelect = viewModel::setMode,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(OverlayGlass),
                ) {
                    Icon(FixIcons.Image, contentDescription = "Последний снимок", tint = OverlayText, modifier = Modifier.size(22.dp))
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    ShutterButton(
                        isVideoMode = state.mode == CaptureMode.Video,
                        isRecording = state.isRecording,
                        enabled = state.isCameraReady && !state.isUploading,
                        onClick = viewModel::onShutterClick,
                    )
                }
                Spacer(Modifier.width(48.dp))
            }
        }

        if (state.isUploading) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = Color.White)
                Text("Загрузка медиа…", style = FixType.bodyMedium, color = Color.White)
            }
        }
    }
}

/** Переключатель «Фото / Видео»: стеклянная пилюля, активный сегмент белый. */
@Composable
private fun ModeSwitch(mode: CaptureMode, enabled: Boolean, onSelect: (CaptureMode) -> Unit) {
    Row(
        modifier = Modifier
            .clip(Pill)
            .background(OverlayGlass)
            .padding(4.dp),
    ) {
        listOf(CaptureMode.Photo to "Фото", CaptureMode.Video to "Видео").forEach { (m, label) ->
            val selected = m == mode
            Text(
                text = label,
                style = FixType.bodyMedium,
                color = if (selected) OverlayDark else OverlayText,
                modifier = Modifier
                    .clip(Pill)
                    .background(if (selected) Color.White else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(m) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}

/** Затвор: белое кольцо 76 dp, внутри круг 58 dp (белый — фото, красный — видео), квадрат — идёт запись. */
@Composable
private fun ShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(4.dp, Color.White, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        val inner = if (isVideoMode) RecordRed else Color.White
        if (isVideoMode && isRecording) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(inner),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(inner.copy(alpha = if (enabled) 1f else 0.4f)),
            )
        }
    }
}

@Composable
private fun PermissionRationale(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Для съёмки разрешите доступ к камере и микрофону",
            color = Color.White,
            style = FixType.body,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        FixButton(text = "Разрешить", onClick = onRequest, large = false)
    }
}
