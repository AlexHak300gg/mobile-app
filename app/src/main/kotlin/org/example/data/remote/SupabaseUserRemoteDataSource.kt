package org.example.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.example.data.SupabaseClientProvider
import org.example.domain.model.User

/** Строка таблицы profiles (Supabase/Postgres). */
@Serializable
internal data class ProfileDto(
    val id: String,
    val email: String,
    val username: String,
)

/**
 * Удалённый источник данных Supabase: аккаунт (GoTrue) + таблица `profiles`.
 *
 * ВНИМАНИЕ: класс никогда не используется, пока RemoteSyncConfig.isEnabled == false.
 * Ожидаемая схема БД Supabase:
 *   create table profiles (
 *     id uuid primary key,
 *     email text not null,
 *     username text unique not null,
 *     created_at timestamptz default now()
 *   );
 */
class SupabaseUserRemoteDataSource {

    private val client: SupabaseClient get() = SupabaseClientProvider.client

    /** Регистрация в GoTrue и создание профиля с ролью. */
    suspend fun signUp(user: User, plainPassword: String, role: String) {
        client.auth.signUpWith(Email) {
            email = user.email
            password = plainPassword
            data = buildJsonObject {
                put("local_id", user.id)
                put("username", user.username)
                put("role", role)
            }
        }
        upsertProfile(user)
    }

    /** Вход по username: сначала ищем email в profiles, затем авторизуемся в GoTrue. */
    suspend fun signIn(username: String, plainPassword: String) {
        val profile = findProfile(username)
            ?: error("Профиль «$username» не найден в Supabase")
        client.auth.signInWith(Email) {
            email = profile.email
            password = plainPassword
        }
    }

    /** Обновление профиля (например, после смены username). */
    suspend fun updateProfile(user: User) {
        upsertProfile(user)
    }

    /** Смена пароля текущего аккаунта GoTrue. */
    suspend fun updatePassword(plainPassword: String) {
        client.auth.updateUser { password = plainPassword }
    }

    private suspend fun upsertProfile(user: User) {
        client.postgrest[TABLE_PROFILES].upsert(
            ProfileDto(
                id = user.id,
                email = user.email,
                username = user.username,
            ),
        )
    }

    private suspend fun findProfile(username: String): ProfileDto? =
        client.postgrest[TABLE_PROFILES]
            .select { filter { eq(COL_USERNAME, username) } }
            .decodeSingleOrNull()

    private companion object {
        const val TABLE_PROFILES = "profiles"
        const val COL_USERNAME = "username"
    }
}
