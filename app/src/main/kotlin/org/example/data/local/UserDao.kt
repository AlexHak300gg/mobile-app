package org.example.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteConstraintException
import org.example.domain.model.AuthUser
import org.example.domain.model.User

/**
 * Внутренняя строка таблицы users: включает соль и хеш пароля,
 * поэтому не покидает data-слой.
 */
data class UserRow(
    val id: String,
    val email: String,
    val username: String,
    val fullName: String = "",
    val role: String = AppDatabase.ROLE_INSPECTOR,
    val passwordSalt: String,
    val passwordHash: String,
    val createdAt: Long,
) {
    fun toDomain(): User = User(id = id, email = email, username = username, createdAt = createdAt)

    /** Полный профиль для локальных экранов (ФИО + роль). */
    fun toAuthUser(): AuthUser =
        AuthUser(
            id = id,
            email = email,
            fullName = fullName.ifBlank { username },
            role = role,
        )
}

/** Работа с таблицей users в локальной БД. Все вызовы потокобезопасны SQLite. */
class UserDao(private val database: AppDatabase) {

    /** Сохраняет нового пользователя (id = UUIDv4 из репозитория). */
    fun insert(row: UserRow) {
        val values = ContentValues().apply {
            put(AppDatabase.COL_ID, row.id)
            put(AppDatabase.COL_EMAIL, row.email)
            put(AppDatabase.COL_USERNAME, row.username)
            put(AppDatabase.COL_FULL_NAME, row.fullName)
            put(AppDatabase.COL_ROLE, row.role)
            put(AppDatabase.COL_PASSWORD_SALT, row.passwordSalt)
            put(AppDatabase.COL_PASSWORD_HASH, row.passwordHash)
            put(AppDatabase.COL_CREATED_AT, row.createdAt)
        }
        try {
            database.writableDatabase.insertOrThrow(AppDatabase.TABLE_USERS, null, values)
        } catch (e: SQLiteConstraintException) {
            // Уникальные столбцы: id, email, username.
            throw IllegalStateException("Пользователь с такими данными уже существует", e)
        }
    }

    fun findByEmail(email: String): UserRow? =
        query("${AppDatabase.COL_EMAIL} = ?", arrayOf(email.trim()))

    fun findByUsername(username: String): UserRow? =
        query("${AppDatabase.COL_USERNAME} = ?", arrayOf(username))

    fun findById(id: String): UserRow? =
        query("${AppDatabase.COL_ID} = ?", arrayOf(id))

    /** Последние регистрации (для подсказок и отладки в локальном режиме). */
    fun listRecent(limit: Int = 20): List<UserRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_USERS,
                null,
                null,
                null,
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
                limit.toString(),
            )
            .use { cursor -> readAll(cursor) }

    private fun query(where: String, args: Array<String>): UserRow? =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_USERS,
                null,
                where,
                args,
                null,
                null,
                null,
            )
            .use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                readAll(cursor).firstOrNull()
            }

    /** Обновляет username для пользователя с [id]. */
    fun updateUsername(id: String, username: String) {
        val values = ContentValues().apply { put(AppDatabase.COL_USERNAME, username) }
        try {
            database.writableDatabase.update(
                AppDatabase.TABLE_USERS,
                values,
                "${AppDatabase.COL_ID} = ?",
                arrayOf(id),
            )
        } catch (e: SQLiteConstraintException) {
            throw IllegalStateException("Имя пользователя уже занято", e)
        }
    }

    /** Обновляет соль и хеш пароля (соль генерируется заново). */
    fun updatePassword(id: String, salt: String, hash: String) {
        val values = ContentValues().apply {
            put(AppDatabase.COL_PASSWORD_SALT, salt)
            put(AppDatabase.COL_PASSWORD_HASH, hash)
        }
        database.writableDatabase.update(
            AppDatabase.TABLE_USERS,
            values,
            "${AppDatabase.COL_ID} = ?",
            arrayOf(id),
        )
    }

    private fun readAll(cursor: android.database.Cursor): List<UserRow> {
        val rows = mutableListOf<UserRow>()
        while (cursor.moveToNext()) {
            rows += UserRow(
                id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_ID)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_EMAIL)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_USERNAME)),
                fullName = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_FULL_NAME)),
                role = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_ROLE)),
                passwordSalt = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_PASSWORD_SALT)),
                passwordHash = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_PASSWORD_HASH)),
                createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_CREATED_AT)),
            )
        }
        return rows
    }
}