package org.example.domain.auth

/** Правила проверки полей форм. Возвращают текст ошибки или null, если всё корректно. */
object AuthValidation {

    const val MIN_PASSWORD_LENGTH = 6
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_USERNAME_LENGTH = 32

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME_REGEX = Regex("^[A-Za-z0-9_.]+$")

    /** Проверка email при регистрации. */
    fun email(value: String): String? = when {
        value.isBlank() -> "Введите email"
        !EMAIL_REGEX.matches(value.trim()) -> "Некорректный email"
        else -> null
    }

    /** Проверка нового username (регистрация и смена имени). */
    fun username(value: String): String? = when {
        value.isBlank() -> "Введите имя пользователя"
        value.trim().length < MIN_USERNAME_LENGTH ->
            "Имя пользователя от $MIN_USERNAME_LENGTH символов"
        value.trim().length > MAX_USERNAME_LENGTH ->
            "Имя пользователя не длиннее $MAX_USERNAME_LENGTH символов"
        !USERNAME_REGEX.matches(value.trim()) -> "Разрешены только буквы, цифры, «_» и «.»"
        else -> null
    }

    /** Проверка пароля при регистрации/смене. */
    fun password(value: String): String? = when {
        value.isBlank() -> "Введите пароль"
        value.length < MIN_PASSWORD_LENGTH ->
            "Пароль от $MIN_PASSWORD_LENGTH символов"
        else -> null
    }

    /** Проверка username на форме входа. */
    fun loginUsername(value: String): String? =
        if (value.isBlank()) "Введите имя пользователя" else null

    /** Проверка пароля на форме входа. */
    fun loginPassword(value: String): String? =
        if (value.isBlank()) "Введите пароль" else null
}
