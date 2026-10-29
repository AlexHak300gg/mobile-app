package org.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

/** Настройки приложения на DataStore Preferences. */
class SettingsDataStore(private val context: Context) {

    /** Звук затвора и старта записи. Включён по умолчанию. */
    val soundEnabled: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_SOUND_ENABLED] ?: true }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_SOUND_ENABLED] = enabled }
    }

    private companion object {
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }
}
