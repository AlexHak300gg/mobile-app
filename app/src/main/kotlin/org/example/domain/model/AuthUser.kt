package org.example.domain.model

/** Профиль авторизованного пользователя (Supabase Auth + таблица profiles). */
data class AuthUser(
    val id: String,
    val email: String,
    val fullName: String,
    val role: String,
)
