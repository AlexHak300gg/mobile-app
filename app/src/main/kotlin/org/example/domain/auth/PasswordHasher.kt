package org.example.domain.auth

import java.security.MessageDigest

/**
 * Хеширование пароля для локальной БД: SHA-256 с индивидуальной солью.
 * Пароль в открытом виде нигде не сохраняется.
 */
object PasswordHasher {

    /** Новая случайная соль (хранится рядом с хешем в таблице users). */
    fun newSalt(): String = UuidGenerator.v4()

    /** Хеш пароля в виде hex-строки: SHA-256(salt + password). */
    fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((salt + password).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /** Проверка пароля по сохранённой соли и хешу. */
    fun matches(password: String, salt: String, expectedHash: String): Boolean =
        hash(password, salt) == expectedHash
}
