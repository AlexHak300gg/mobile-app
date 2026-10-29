package org.example.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import java.io.File

/**
 * Локальное хранение медиа: файл пишется в приватный каталог приложения
 * (filesDir/local_media/...), без загрузки в Supabase Storage.
 */
class LocalMediaRepository(private val context: Context) : MediaRepository {

    override fun buildStagingPath(userId: String, extension: String): String {
        val ext = extension.removePrefix(".").lowercase().ifBlank { "bin" }
        return "$userId/$STAGING_DIR/${System.currentTimeMillis()}.$ext"
    }

    override suspend fun upload(
        path: String,
        bytes: ByteArray,
        contentType: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        resultOf {
            val file = resolve(path)
            file.parentFile?.mkdirs()
            file.writeBytes(bytes)
            path
        }
    }

    /** Возвращает file://-ссылку на локальный файл (или null, если его нет). */
    override suspend fun signedUrl(path: String): Result<String?> = withContext(Dispatchers.IO) {
        resultOf {
            resolve(path).takeIf { it.exists() }?.let { Uri.fromFile(it).toString() }
        }
    }

    /** Разрешает относительный путь в файл внутри приватного каталога приложения. */
    private fun resolve(path: String): File =
        File(context.filesDir, "$ROOT_DIR/${path.removePrefix("/")}")

    private companion object {
        const val ROOT_DIR = "local_media"
        const val STAGING_DIR = "staging"
    }
}