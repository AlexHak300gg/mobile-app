package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.AppDatabase
import org.example.data.local.SessionStore
import org.example.data.local.UserDao
import org.example.data.local.UserRow
import org.example.domain.auth.PasswordHasher
import org.example.domain.auth.UuidGenerator
import org.example.domain.model.AuthUser

/** Аутентификация только через локальную БД: сессии хранятся в SessionStore. */
class LocalAuthRepository(
    private val userDao: UserDao,
    private val sessionStore: SessionStore,
) : AuthRepository {

    override suspend fun signUp(
        fullName: String,
        email: String,
        password: String,
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        resultOf {
            val normalizedEmail = email.trim()
            if (userDao.findByEmail(normalizedEmail) != null) {
                error("Пользователь с таким email уже зарегистрирован")
            }
            val salt = PasswordHasher.newSalt()
            val row = UserRow(
                id = UuidGenerator.v4(),
                email = normalizedEmail,
                username = deriveUsername(normalizedEmail),
                fullName = fullName.trim(),
                role = AppDatabase.ROLE_INSPECTOR,
                passwordSalt = salt,
                passwordHash = PasswordHasher.hash(password, salt),
                createdAt = System.currentTimeMillis(),
            )
            userDao.insert(row)
            sessionStore.signIn(row.id)
            row.toAuthUser()
        }
    }

    override suspend fun signIn(email: String, password: String): Result<AuthUser> =
        withContext(Dispatchers.IO) {
            resultOf {
                val row = userDao.findByEmail(email.trim())
                    ?: error("Пользователь с таким email не найден")
                // Одинаковый текст для неизвестного email и неверного пароля.
                if (!PasswordHasher.matches(password, row.passwordSalt, row.passwordHash)) {
                    error("Неверный email или пароль")
                }
                sessionStore.signIn(row.id)
                row.toAuthUser()
            }
        }

    override suspend fun signOut(): Result<Unit> {
        sessionStore.signOut()
        return Result.success(Unit)
    }

    override fun isLoggedIn(): Boolean = sessionStore.currentUserId() != null

    override fun currentUserId(): String? = sessionStore.currentUserId()

    override suspend fun currentUser(): AuthUser? = withContext(Dispatchers.IO) {
        sessionStore.currentUserId()?.let { userDao.findById(it)?.toAuthUser() }
    }

    /**
     * Локальному хранилищу нужен уникальный username: берём локальную часть
     * email, приводим к допустимым символам, при совпадении добавляем суффикс.
     */
    private fun deriveUsername(email: String): String {
        val base = email.substringBefore('@')
            .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
            .ifBlank { "user" }
        var candidate = base
        var suffix = 1
        while (userDao.findByUsername(candidate) != null) {
            candidate = "$base${suffix++}"
        }
        return candidate
    }
}