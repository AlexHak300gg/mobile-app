package org.example.data.local

import android.content.Context
import androidx.core.content.edit

/** Текущая авторизованная сессия: id пользователя хранится между запусками. */
class SessionStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** UUID текущего пользователя или null, если никто не вошёл. */
    fun currentUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun signIn(userId: String) {
        prefs.edit { putString(KEY_USER_ID, userId) }
    }

    fun signOut() {
        prefs.edit { remove(KEY_USER_ID) }
    }

    private companion object {
        const val PREFS_NAME = "session"
        const val KEY_USER_ID = "current_user_id"
    }
}
