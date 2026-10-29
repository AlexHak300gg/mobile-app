package org.example.data.local

import android.content.Context
import androidx.core.content.edit

/** Настройки приложения (звук затвора и старта записи). */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Звук включён по умолчанию. */
    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUND_ENABLED, enabled) }
    }

    private companion object {
        const val PREFS_NAME = "settings"
        const val KEY_SOUND_ENABLED = "sound_enabled"
    }
}
