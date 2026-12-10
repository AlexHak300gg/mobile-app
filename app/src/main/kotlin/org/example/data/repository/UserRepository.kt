package org.example.data.repository

import org.example.domain.model.User

/**
 * Контракт работы с пользователями.
 * Реализация по умолчанию — локальная БД; Supabase добавляется декоратором
 * (см. data/remote/RemoteSyncConfig.kt).
 */
interface UserRepository {

    /** Регистрация: генерирует UUIDv4 и сохраняет пользователя с ролью. */
    suspend fun register(email: String, username: String, password: String, role: String): Result<User>

    /** Вход: только username + пароль. */
    suspend fun login(username: String, password: String): Result<User>

    /** Смена пароля для пользователя с [userId]. */
    suspend fun changePassword(userId: String, newPassword: String): Result<Unit>

    /** Смена username для пользователя с [userId]. */
    suspend fun changeUsername(userId: String, newUsername: String): Result<User>

    /** Пользователь по id (null, если не найден). */
    suspend fun findById(userId: String): User?
}
