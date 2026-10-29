package org.example.data.repository

import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import org.example.core.resultOf
import org.example.data.SupabaseClientProvider
import kotlin.time.Duration.Companion.hours

/** Загрузка фото/видео инцидентов в Storage bucket `media`. */
interface MediaRepository {

    /** Путь вида `<user_id>/staging/<timestamp>.<ext>` (первая папка = владелец). */
    fun buildStagingPath(userId: String, extension: String): String

    suspend fun upload(path: String, bytes: ByteArray, contentType: String): Result<String>

    /** Временная ссылка для приватного bucket. */
    suspend fun signedUrl(path: String): Result<String?>
}

class SupabaseMediaRepository : MediaRepository {

    private val client get() = SupabaseClientProvider.client

    override fun buildStagingPath(userId: String, extension: String): String {
        val ext = extension.removePrefix(".").lowercase().ifBlank { "bin" }
        return "$userId/$STAGING_DIR/${System.currentTimeMillis()}.$ext"
    }

    override suspend fun upload(
        path: String,
        bytes: ByteArray,
        contentType: String,
    ): Result<String> = resultOf {
        client.storage.from(BUCKET).upload(path, bytes) {
            upsert = true
            this.contentType = ContentType.parse(contentType)
        }
        path
    }

    override suspend fun signedUrl(path: String): Result<String?> = resultOf {
        client.storage.from(BUCKET).createSignedUrl(path, SIGNED_URL_TTL)
    }

    private companion object {
        const val BUCKET = "media"
        const val STAGING_DIR = "staging"
        val SIGNED_URL_TTL = 1.hours
    }
}
