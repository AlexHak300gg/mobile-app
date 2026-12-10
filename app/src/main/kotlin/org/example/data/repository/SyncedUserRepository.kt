package org.example.data.repository

import org.example.core.resultOf
import org.example.data.remote.SupabaseUserRemoteDataSource
import org.example.domain.model.User

/**
 * Декоратор: сначала локальная БД (источник истины), затем дублирование в Supabase.
 * Ошибки сети/Supabase не прерывают работу приложения.
 *
 * Класс подключается только при RemoteSyncConfig.isEnabled == true.
 */
class SyncedUserRepository(
    private val local: UserRepository,
    private val remote: SupabaseUserRemoteDataSource,
) : UserRepository {

    override suspend fun register(email: String, username: String, password: String, role: String): Result<User> =
        local.register(email, username, password, role).onSuccess { user ->
            resultOf { remote.signUp(user, password, role) }
        }

    override suspend fun login(username: String, password: String): Result<User> =
        local.login(username, password).onSuccess {
            resultOf { remote.signIn(username, password) }
        }

    override suspend fun changePassword(userId: String, newPassword: String): Result<Unit> =
        local.changePassword(userId, newPassword).onSuccess {
            resultOf { remote.updatePassword(newPassword) }
        }

    override suspend fun changeUsername(userId: String, newUsername: String): Result<User> =
        local.changeUsername(userId, newUsername).onSuccess { user ->
            resultOf { remote.updateProfile(user) }
        }

    override suspend fun findById(userId: String): User? = local.findById(userId)
}
