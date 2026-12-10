package org.example.data.repository

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import org.example.core.resultOf
import org.example.data.SupabaseClientProvider
import org.example.data.remote.dto.ProfileDto
import org.example.domain.model.AuthUser

/** Аутентификация и профиль пользователя через Supabase Auth + public.profiles. */
interface AuthRepository {

    suspend fun signUp(fullName: String, email: String, password: String, role: String): Result<AuthUser>

    suspend fun signIn(email: String, password: String): Result<AuthUser>

    suspend fun signOut(): Result<Unit>

    /** Есть ли активная сессия (синхронно, для выбора стартового экрана). */
    fun isLoggedIn(): Boolean

    /** Текущий идентификатор пользователя (синхронно, для формирования путей в Storage). */
    fun currentUserId(): String?

    /** Текущий пользователь с профилем (роль, ФИО) или null. */
    suspend fun currentUser(): AuthUser?
}

class SupabaseAuthRepository : AuthRepository {

    private val client get() = SupabaseClientProvider.client

    override suspend fun signUp(fullName: String, email: String, password: String, role: String): Result<AuthUser> =
        resultOf {
            check(SupabaseClientProvider.isConfigured) { CONNECTION_HINT }
            client.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
                data = buildJsonObject {
                    put("full_name", fullName.trim())
                    put("role", role)
                }
            }
            loadCurrentUser() ?: error("Подтвердите email и войдите в приложение")
        }

    override suspend fun signIn(email: String, password: String): Result<AuthUser> =
        resultOf {
            check(SupabaseClientProvider.isConfigured) { CONNECTION_HINT }
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            loadCurrentUser() ?: error("Профиль пользователя не найден")
        }

    override suspend fun signOut(): Result<Unit> = resultOf {
        client.auth.signOut()
    }

    override fun isLoggedIn(): Boolean = client.auth.currentSessionOrNull() != null

    override fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    override suspend fun currentUser(): AuthUser? = resultOf {
        if (!SupabaseClientProvider.isConfigured) return@resultOf null
        client.auth.awaitInitialization()
        loadCurrentUser()
    }.getOrNull()

    private suspend fun loadCurrentUser(): AuthUser? {
        val user = client.auth.currentUserOrNull() ?: return null
        val profile = client.postgrest[TABLE_PROFILES]
            .select { filter { eq(COL_ID, user.id) } }
            .decodeSingleOrNull<ProfileDto>() ?: error("Профиль пользователя не найден")

        val metadataName = (user.userMetadata?.get("full_name") as? JsonPrimitive)?.contentOrNull
        return AuthUser(
            id = user.id,
            email = user.email.orEmpty(),
            fullName = profile.fullName.takeIf { it.isNotBlank() }
                ?: metadataName
                ?: user.email.orEmpty().substringBefore('@'),
            role = profile.role,
        )
    }

    private companion object {
        const val TABLE_PROFILES = "profiles"
        const val COL_ID = "id"
        const val CONNECTION_HINT = "Настройте адрес Supabase и публичный ключ при сборке приложения"
    }
}
