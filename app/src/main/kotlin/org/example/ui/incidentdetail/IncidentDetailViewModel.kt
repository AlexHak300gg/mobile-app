package org.example.ui.incidentdetail

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.example.core.ServiceLocator
import org.example.data.repository.AuthRepository
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.data.repository.MediaRepository
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import java.io.File
import java.net.URL

/** Медиа инцидента на экране деталей: фото (bitmap) либо видео (uri для VideoView). */
data class IncidentMediaUiState(
    val isVideo: Boolean,
    val isLoading: Boolean = true,
    val uri: String? = null,
    val image: ImageBitmap? = null,
) {
    val failed: Boolean get() = !isLoading && uri == null && image == null
}

data class IncidentDetailUiState(
    val isLoading: Boolean = false,
    val incident: Incident? = null,
    val cellNumber: Int? = null,
    val error: String? = null,
    val isAccepting: Boolean = false,
    val isResolving: Boolean = false,
    val media: IncidentMediaUiState? = null,
) {
    val isResolved: Boolean get() = incident?.status == IncidentStatus.RESOLVED
    val isPending: Boolean get() = incident?.status == IncidentStatus.PENDING

    /** Кнопка действия: «Приступить к работе» для нового, «Закончить работу» для принятого. */
    val action: DetailAction? get() = when {
        incident == null -> null
        incident.status == IncidentStatus.PENDING -> DetailAction.ACCEPT
        incident.status == IncidentStatus.ACCEPTED -> DetailAction.RESOLVE
        else -> null
    }
}

enum class DetailAction { ACCEPT, RESOLVE }

class IncidentDetailViewModel(
    private val incidentId: String,
    initialIncident: Incident? = null,
    private val incidentRepository: IncidentRepository = ServiceLocator.incidentRepository,
    private val cellRepository: CellRepository = ServiceLocator.cellRepository,
    private val authRepository: AuthRepository = ServiceLocator.authRepository,
    private val mediaRepository: MediaRepository = ServiceLocator.mediaRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        IncidentDetailUiState(
            incident = initialIncident,
            isLoading = initialIncident == null,
        ),
    )
    val uiState: StateFlow<IncidentDetailUiState> = _uiState.asStateFlow()

    /** URL/путь медиа, уже загруженный на экран (чтобы не декодировать повторно). */
    private var loadedMediaUrl: String? = null

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            incidentRepository.findById(incidentId)
                .onSuccess { incident ->
                    when {
                        incident != null -> {
                            _uiState.update { it.copy(incident = incident) }
                            loadCellNumber(incident.cellId)
                            loadMedia(incident.mediaUrl)
                        }
                        else -> _uiState.update {
                            it.copy(incident = null, isLoading = false, error = "Инцидент не найден или недоступен")
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, error = error.message ?: "Не удалось загрузить инцидент")
                    }
                }
        }
    }

    private suspend fun loadCellNumber(cellId: String) {
        cellRepository.listCells()
            .onSuccess { cells ->
                _uiState.update {
                    it.copy(isLoading = false, cellNumber = cells.firstOrNull { c -> c.id == cellId }?.number)
                }
            }
            .onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
    }

    /** «Приступить к работе»: pending → accepted, инцидент назначается текущему пользователю. */
    fun accept() {
        if (_uiState.value.isAccepting) return
        val userId = authRepository.currentUserId()
        if (userId == null) {
            _uiState.update { it.copy(error = "Требуется авторизация") }
            return
        }
        _uiState.update { it.copy(isAccepting = true, error = null) }
        viewModelScope.launch {
            incidentRepository.accept(incidentId, userId)
                .onSuccess {
                    _uiState.update { it.copy(isAccepting = false) }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isAccepting = false, error = error.message ?: "Не удалось принять в работу")
                    }
                }
        }
    }

    /** «Закончить работу»: accepted → resolved. */
    fun resolve() {
        if (_uiState.value.isResolving) return
        _uiState.update { it.copy(isResolving = true, error = null) }
        viewModelScope.launch {
            incidentRepository.resolve(incidentId)
                .onSuccess {
                    _uiState.update { it.copy(isResolving = false) }
                    load()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isResolving = false, error = error.message ?: "Не удалось завершить инцидент")
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null) }

    // ---------------------------------------------------------------------
    // Медиа: фото показывается картинкой, видео — плеером.
    // ---------------------------------------------------------------------

    private fun loadMedia(mediaUrl: String?) {
        if (mediaUrl.isNullOrBlank()) {
            loadedMediaUrl = null
            _uiState.update { it.copy(media = null) }
            return
        }
        if (mediaUrl == loadedMediaUrl && _uiState.value.media?.isLoading == false) return
        loadedMediaUrl = mediaUrl

        val isVideo = mediaUrl.isVideo()
        _uiState.update { it.copy(media = IncidentMediaUiState(isVideo = isVideo)) }
        viewModelScope.launch {
            // Относительный путь → file:// (локальный режим) или подписанная ссылка (Supabase Storage).
            val uri = resolveMediaUri(mediaUrl)
            if (isVideo) {
                _uiState.update {
                    it.copy(media = IncidentMediaUiState(isVideo = true, isLoading = false, uri = uri))
                }
            } else {
                val bitmap = uri?.let { withContext(Dispatchers.IO) { decodeBitmap(it) } }
                _uiState.update {
                    it.copy(
                        media = IncidentMediaUiState(
                            isVideo = false,
                            isLoading = false,
                            uri = uri,
                            image = bitmap?.asImageBitmap(),
                        ),
                    )
                }
            }
        }
    }

    /** Приводит значение incidents.media_url к ссылке, которую умеет открывать экран. */
    private suspend fun resolveMediaUri(mediaUrl: String): String? {
        val isAbsolute = listOf("http://", "https://", "file://", "content://").any { mediaUrl.startsWith(it) }
        if (isAbsolute) return mediaUrl
        return mediaRepository.signedUrl(mediaUrl).getOrNull()
    }

    /** Декодирует фото с даунсемплом, чтобы кадр с камеры не переполнил память. */
    private fun decodeBitmap(uri: String): Bitmap? = runCatching {
        val bytes = when {
            uri.startsWith("http://") || uri.startsWith("https://") ->
                URL(uri).openConnection().apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                }.getInputStream().use { it.readBytes() }
            uri.startsWith("file://") ->
                File(uri.removePrefix("file://")).takeIf { it.exists() }?.readBytes()
            else ->
                File(uri).takeIf { it.exists() }?.readBytes()
        } ?: return@runCatching null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }.getOrNull()

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_BITMAP_SIDE) sample *= 2
        return sample
    }

    private fun String.isVideo(): Boolean =
        substringBefore('?').substringAfterLast('.', "").lowercase() in VIDEO_EXTENSIONS

    companion object {
        private const val MAX_BITMAP_SIDE = 1280
        private val VIDEO_EXTENSIONS = setOf("mp4", "mov", "m4v", "webm", "3gp", "mkv")

        fun Factory(incidentId: String, initialIncident: Incident?) = viewModelFactory {
            initializer {
                IncidentDetailViewModel(incidentId = incidentId, initialIncident = initialIncident)
            }
        }
    }
}
