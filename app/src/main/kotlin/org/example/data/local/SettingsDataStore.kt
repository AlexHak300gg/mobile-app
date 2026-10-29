package org.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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

    /** Автоматическая геометка в отчёте (метка ячейки + GPS). */
    val geoTagEnabled: Flow<Boolean> = context.settingsDataStore.data
        .map { it[KEY_GEO_TAG] ?: true }

    suspend fun setGeoTagEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_GEO_TAG] = enabled }
    }

    /** Тема: light / dark / system. */
    val themeMode: Flow<String> = context.settingsDataStore.data
        .map { it[KEY_THEME] ?: "system" }

    suspend fun setThemeMode(mode: String) {
        context.settingsDataStore.edit { it[KEY_THEME] = mode }
    }

    /** Разрешение видео: 720p / 1080p / 4K. */
    val cameraResolution: Flow<String> = context.settingsDataStore.data
        .map { it[KEY_RESOLUTION] ?: "1080p" }

    suspend fun setCameraResolution(value: String) {
        context.settingsDataStore.edit { it[KEY_RESOLUTION] = value }
    }

    /** Вспышка: Авто / Вкл / Выкл. */
    val flashMode: Flow<String> = context.settingsDataStore.data
        .map { it[KEY_FLASH] ?: "Авто" }

    suspend fun setFlashMode(value: String) {
        context.settingsDataStore.edit { it[KEY_FLASH] = value }
    }

    /** Момент «Прочитать все» в оповещениях (epoch millis). */
    val alertsReadAt: Flow<Long> = context.settingsDataStore.data
        .map { it[KEY_ALERTS_READ_AT] ?: 0L }

    suspend fun setAlertsReadAt(millis: Long) {
        context.settingsDataStore.edit { it[KEY_ALERTS_READ_AT] = millis }
    }

    private companion object {
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEY_GEO_TAG = booleanPreferencesKey("geo_tag_enabled")
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_RESOLUTION = stringPreferencesKey("camera_resolution")
        val KEY_FLASH = stringPreferencesKey("flash_mode")
        val KEY_ALERTS_READ_AT = longPreferencesKey("alerts_read_at")
    }
}
