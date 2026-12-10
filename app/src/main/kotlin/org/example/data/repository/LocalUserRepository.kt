package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.UserDao
import org.example.data.local.UserRow
import org.example.domain.auth.AuthValidation
import org.example.domain.auth.PasswordHasher
import org.example.domain.auth.UuidGenerator
import org.example.domain.model.User

/** Работа с пользователями только через локальную БД. */
class LocalUserRepository(private val userDao: UserDao) : UserRepository {

    /** Регистрация: новый UUIDv4 + соль/хеш пароля, запись в локальную БД с ролью. */
    override suspend fun register(email: String, username: String, password: String, role: String): Result<User> =
        withContext(Dispatchers.IO) {
            resultOf {
                val normalizedUsername = username.trim()
                if (userDao.findByUsername(normalizedUsername) != null) {
                    error("Пользователь с таким именем уже существует")
                }
                val salt = PasswordHasher.newSalt()
                val row = UserRow(
                    id = UuidGenerator.v4(),
                    email = email.trim(),
                    username = normalizedUsername,
                    passwordSalt = salt,
                    passwordHash = PasswordHasher.hash(password, salt),
                    role = role,
                    createdAt = System.currentTimeMillis(),
                )
                userDao.insert(row)
                row.toDomain()
            }
        }

    /** Вход по username и паролю. */
    override suspend fun login(username: String, password: String): Result<User> =
        withContext(Dispatchers.IO) {
            resultOf {
                val row = userDao.findByUsername(username.trim())
                if (row == null || !PasswordHasher.matches(password, row.passwordSalt, row.passwordHash)) {
                    // Одинаковый текст для неверного логина и неверного пароля.
                    error("Неверное имя пользователя или пароль")
                }
                row.toDomain()
            }
        }

    /** Смена пароля: соль генерируется заново, старый пароль больше не действует. */
    override suspend fun changePassword(userId: String, newPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf {
                require(newPassword.length >= AuthValidation.MIN_PASSWORD_LENGTH) {
                    "Пароль от ${AuthValidation.MIN_PASSWORD_LENGTH} символов"
                }
                val salt = PasswordHasher.newSalt()
                userDao.updatePassword(userId, salt, PasswordHasher.hash(newPassword, salt))
            }
        }

    /** Смена username с проверкой уникальности. */
    override suspend fun changeUsername(userId: String, newUsername: String): Result<User> =
        withContext(Dispatchers.IO) {
            resultOf {
                val normalized = newUsername.trim()
                val existing = userDao.findByUsername(normalized)
                if (existing != null && existing.id != userId) error("Имя пользователя уже занято")
                userDao.updateUsername(userId, normalized)
                userDao.findById(userId)?.toDomain() ?: error("Пользователь не найден")
            }
        }

    override suspend fun findById(userId: String): User? = withContext(Dispatchers.IO) {
        userDao.findById(userId)?.toDomain()
    }
}
