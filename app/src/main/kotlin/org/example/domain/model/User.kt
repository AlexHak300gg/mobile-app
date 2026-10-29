package org.example.domain.model

/**
 * Публичная модель пользователя.
 * Соль и хеш пароля сюда не входят — они остаются внутри data-слоя.
 */
data class User(
    /** Уникальный UUIDv4, сгенерированный при регистрации. Неизменяем. */
    val id: String,
    val email: String,
    val username: String,
    val createdAt: Long,
)
