package org.example.ui.camera

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Главное меню: превью камеры, переключатель «Фото»/«Видео»,
 * кнопка затвора, таймер записи (лимит 60 секунд) и загрузка медиа в Storage.
 */
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    onCaptured: (String) -> Unit,
    viewModel: CameraViewModel = viewModel(factory = CameraViewModel.factory(onCaptured)),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        if (!state.hasPermission) {
            PermissionRationale(
                onRequest = { permissionLauncher.launch(CameraViewModel.REQUIRED_PERMISSIONS) },
            )
        } else {
            TopPanel(
                message = state.message ?: if (state.isCameraReady) "" else "Запуск камеры…",
                onBack = onBack,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            BottomPanel(
                state = state,
                onModeSelected = viewModel::setMode,
                onShutter = viewModel::onShutterClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp),
            )

            if (state.isUploading) {
                UploadingOverlay(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun TopPanel(
    message: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = Color.White,
            )
        }
        Text(
            text = message,
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UploadingOverlay(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(PaddingValues(24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Color.White)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Загрузка медиа…", color = Color.White)
    }
}

@Composable
private fun BottomPanel(
    state: CameraUiState,
    onModeSelected: (CaptureMode) -> Unit,
    onShutter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Переключатель режимов «Фото» / «Видео»
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip(
                text = "Фото",
                selected = state.mode == CaptureMode.Photo,
                onClick = { onModeSelected(CaptureMode.Photo) },
            )
            ModeChip(
                text = "Видео",
                selected = state.mode == CaptureMode.Video,
                onClick = { onModeSelected(CaptureMode.Video) },
            )
        }

        // Таймер обратного отсчёта во время записи
        if (state.isRecording) {
            Text(
                text = state.countdownText,
                color = Color(0xFFFF5252),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Monospace,
            )
        }

        ShutterButton(
            isVideoMode = state.mode == CaptureMode.Video,
            isRecording = state.isRecording,
            enabled = state.isCameraReady,
            onClick = onShutter,
        )
    }
}

@Composable
private fun ModeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (selected) Color.Black else Color.White,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

/** Кнопка затвора: белый круг для фото, красный для видео, квадрат — идёт запись. */
@Composable
private fun ShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val background = when {
        isVideoMode -> Color(0xFFE53935)
        else -> Color.White
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(background.copy(alpha = if (enabled) 1f else 0.4f))
            .border(4.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
    ) {
        if (isVideoMode && isRecording) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White),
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
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRequest) {
            Text("Разрешить")
        }
    }
}
