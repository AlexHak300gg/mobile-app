package org.example.ui.camera

import android.Manifest
import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recording
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.core.ServiceLocator
import org.example.data.local.SettingsDataStore
import org.example.data.repository.AuthRepository
import org.example.data.repository.MediaRepository
import org.example.domain.sound.ShutterSoundPlayer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CaptureMode { Photo, Video }

data class CameraUiState(
    val mode: CaptureMode = CaptureMode.Photo,
    val hasPermission: Boolean = false,
    val isCameraReady: Boolean = false,
    val isRecording: Boolean = false,
    val isUploading: Boolean = false,
    val secondsLeft: Int = VIDEO_MAX_SECONDS,
    val message: String? = null,
) {
    /** Обратный отсчёт записи в формате мм:сс. */
    val countdownText: String
        get() = String.format(Locale.ROOT, "%02d:%02d", secondsLeft / 60, secondsLeft % 60)

    companion object {
        /** Жёсткий лимит длительности видео. */
        const val VIDEO_MAX_SECONDS = 60
    }
}

/**
 * Логика главного меню: режимы «Фото»/«Видео», затвор, ограничение записи 60 секундами.
 * Вся работа с CameraX выполняется здесь, UI только отрисовывает состояние.
 * После съёмки файл загружается в Supabase Storage, путь передаётся в форму отчёта.
 */
class CameraViewModel(
    private val app: Application = ServiceLocator.application,
    private val settingsDataStore: SettingsDataStore = ServiceLocator.settingsDataStore,
    private val mediaRepository: MediaRepository = ServiceLocator.mediaRepository,
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
    private val onCaptured: (String) -> Unit = {},
) : ViewModel() {

    private val controller = LifecycleCameraController(app)
    private val mainExecutor = ContextCompat.getMainExecutor(app)
    private val soundPlayer = ShutterSoundPlayer(app)

    private var lifecycleOwner: LifecycleOwner? = null
    private var isBound = false
    private var activeRecording: Recording? = null
    private var countdownJob: Job? = null
    private var soundEnabled = true

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsDataStore.soundEnabled.collect { soundEnabled = it }
        }
    }

    /** Привязывает превью (PreviewView) к контроллеру камеры. */
    fun attachPreview(previewView: PreviewView) {
        previewView.setController(controller)
    }

    /** Привязывает камеру к жизненному циклу экрана (вызывается из UI). */
    fun bindToLifecycle(owner: LifecycleOwner) {
        lifecycleOwner = owner
        bindIfPossible()
    }

    /**
     * Перепроверяет разрешения камеры и микрофона.
     * Возвращает true, если всё выдано.
     */
    fun refreshPermissionState(context: Context): Boolean {
        val granted = REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (granted != _uiState.value.hasPermission) {
            _uiState.update { it.copy(hasPermission = granted) }
        }
        if (granted) bindIfPossible() else unbindCamera()
        return granted
    }

    /** Отвязывает камеру при уходе с экрана (и останавливает запись, если идёт). */
    fun unbind() {
        stopRecording()
        unbindCamera()
        _uiState.update { it.copy(isCameraReady = false, isRecording = false) }
    }

    /** Переключение режима «Фото» / «Видео». */
    fun setMode(mode: CaptureMode) {
        val current = _uiState.value
        if (current.isRecording || current.mode == mode) return
        _uiState.update { it.copy(mode = mode, message = null) }
        // VideoCapture включаем только на время съёмки — так выше доступное разрешение фото.
        val useCases = if (mode == CaptureMode.Video) {
            CameraController.VIDEO_CAPTURE
        } else {
            CameraController.IMAGE_CAPTURE
        }
        runCatching { controller.setEnabledUseCases(useCases) }
            .onFailure { error ->
                _uiState.update { it.copy(message = "Не удалось переключить режим: ${error.message}") }
            }
    }

    /** Кнопка затвора: фото — снимок, видео — старт/остановка записи. */
    fun onShutterClick() {
        val state = _uiState.value
        if (!state.hasPermission || !state.isCameraReady) return
        when (state.mode) {
            CaptureMode.Photo -> takePhoto()
            CaptureMode.Video -> if (state.isRecording) stopRecording() else startRecording()
        }
    }

    private fun bindIfPossible() {
        val owner = lifecycleOwner ?: return
        if (isBound || !_uiState.value.hasPermission) return

        _uiState.update { it.copy(isCameraReady = false) }
        controller.bindToLifecycle(owner)
        isBound = true

        // Камера готова к съёмке только после завершения инициализации.
        val future = controller.initializationFuture
        future.addListener(
            {
                val ready = try {
                    future.get()
                    true
                } catch (e: Exception) {
                    false
                }
                _uiState.update {
                    it.copy(
                        isCameraReady = ready,
                        message = if (ready) it.message else "Камера недоступна",
                    )
                }
            },
            mainExecutor,
        )
    }

    private fun unbindCamera() {
        if (!isBound) return
        controller.unbind()
        isBound = false
    }

    /** Фото: сигнал затвора + сохранение в галерею (Pictures/MobileApp). */
    private fun takePhoto() {
        playIfEnabled(soundPlayer::playShutter)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            app.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues(
                prefix = "IMG",
                extension = ".jpg",
                directory = Environment.DIRECTORY_PICTURES,
                mimeType = "image/jpeg",
            ),
        ).build()

        runCatching {
            controller.takePicture(outputOptions, mainExecutor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                    results.savedUri?.let { handleSavedUri(it, EXT_JPG, MIME_JPEG) }
                        ?: _uiState.update { it.copy(message = "Фото сохранено, но URL недоступен") }
                }

                override fun onError(exception: ImageCaptureException) {
                    onCaptureConfigError("фото", exception.message)
                }
            })
        }.onFailure { error ->
            onCaptureConfigError("фото", error.message)
        }
    }

    /** Старт записи видео: сигнал + запуск отсчёта 60 секунд. */
    private fun startRecording() {
        playIfEnabled(soundPlayer::playRecordStart)
        val audioGranted = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val options = MediaStoreOutputOptions.Builder(
            app.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        )
            .setContentValues(
                contentValues(
                    prefix = "VID",
                    extension = ".mp4",
                    directory = Environment.DIRECTORY_MOVIES,
                    mimeType = "video/mp4",
                ),
            )
            // Жёсткая страховка на случай, если отсчёт не сработает.
            .setDurationLimitMillis(CameraUiState.VIDEO_MAX_SECONDS * 1000L)
            .build()

        runCatching {
            activeRecording = controller.startRecording(
                options,
                AudioConfig.create(audioGranted),
                mainExecutor,
            ) { event -> onVideoRecordEvent(event) }
        }.onFailure { error ->
            _uiState.update { it.copy(message = "Не удалось начать запись: ${error.message}") }
        }
    }

    /** Обработка событий записи: старт отсчёта и итог сохранения. */
    private fun onVideoRecordEvent(event: VideoRecordEvent) {
        when (event) {
            is VideoRecordEvent.Start -> startCountdown()
            is VideoRecordEvent.Finalize -> onRecordingFinalized(event)
            else -> Unit
        }
    }
    private fun startCountdown() {
        _uiState.update {
            it.copy(isRecording = true, secondsLeft = CameraUiState.VIDEO_MAX_SECONDS, message = null)
        }
        countdownJob = viewModelScope.launch {
            repeat(CameraUiState.VIDEO_MAX_SECONDS) { index ->
                delay(1_000)
                _uiState.update { it.copy(secondsLeft = CameraUiState.VIDEO_MAX_SECONDS - (index + 1)) }
            }
            // Лимит истёк — останавливаем запись автоматически.
            stopRecording()
        }
    }

    /** Останавливает активную запись (вручную или по истечении 60 секунд). */
    private fun stopRecording() {
        countdownJob?.cancel()
        countdownJob = null
        activeRecording?.stop()
        activeRecording = null
    }

    private fun onRecordingFinalized(event: VideoRecordEvent.Finalize) {
        countdownJob?.cancel()
        countdownJob = null
        activeRecording = null
        val hasError = event.hasError()
        if (!hasError || event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED) {
            handleSavedUri(event.outputResults.outputUri, EXT_MP4, MIME_MP4)
        } else {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    secondsLeft = CameraUiState.VIDEO_MAX_SECONDS,
                    message = "Ошибка записи (код ${event.error})",
                )
            }
        }
    }

    private fun onCaptureConfigError(what: String, detail: String?) {
        val tail = detail?.let { ": $it" }.orEmpty()
        onCancelUploadState("Ошибка $what$tail")
    }

    /** Чтение файла из MediaStore и загрузка в Supabase Storage. */
    private fun handleSavedUri(uri: Uri, extension: String, contentType: String) {
        val userId = authRepository.currentUserId()
        if (userId == null) {
            _uiState.update { it.copy(message = "Требуется авторизация") }
            return
        }
        val bytes = uri.readBytes()
        if (bytes == null) {
            _uiState.update { it.copy(message = "Не удалось прочитать файл") }
            return
        }
        _uiState.update { it.copy(isUploading = true, message = "Загрузка медиа…") }
        viewModelScope.launch {
            val path = mediaRepository.buildStagingPath(userId, extension)
            mediaRepository.upload(path, bytes, contentType)
                .onSuccess { uploadedPath ->
                    _uiState.update {
                        it.copy(isUploading = false, message = "Медиа загружено")
                    }
                    onCaptured(uploadedPath)
                }
                .onFailure { error ->
                    onCancelUploadState("Ошибка загрузки: ${error.message}")
                }
        }
    }

    private fun onCancelUploadState(message: String) {
        _uiState.update { it.copy(isUploading = false, message = message) }
    }

    private fun Uri.readBytes(): ByteArray? = runCatching {
        app.contentResolver.openInputStream(this)?.use { it.readBytes() }
    }.getOrNull()

    private fun playIfEnabled(sound: () -> Unit) {
        if (soundEnabled) sound()
    }

    /** Общие метаданные файла для MediaStore (имя по таймстампу + каталог приложения). */
    private fun contentValues(
        prefix: String,
        extension: String,
        directory: String,
        mimeType: String,
    ): ContentValues {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${prefix}_$timestamp$extension"
        return ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$directory/$MEDIA_FOLDER")
            } else {
                // До Android 10 файл кладём в публичную папку вручную.
                val folder = File(Environment.getExternalStoragePublicDirectory(directory), MEDIA_FOLDER)
                folder.mkdirs()
                put(MediaStore.MediaColumns.DATA, File(folder, fileName).absolutePath)
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        runCatching { activeRecording?.stop() }
        runCatching { controller.unbind() }
        soundPlayer.release()
    }

    companion object {
        /** Разрешения, необходимые для съёмки. */
        val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
        )

        private const val MEDIA_FOLDER = "MobileApp"
        private const val EXT_JPG = "jpg"
        private const val EXT_MP4 = "mp4"
        private const val MIME_JPEG = "image/jpeg"
        private const val MIME_MP4 = "video/mp4"

        fun factory(onCaptured: (String) -> Unit) = viewModelFactory {
            initializer { CameraViewModel(onCaptured = onCaptured) }
        }
    }
}
