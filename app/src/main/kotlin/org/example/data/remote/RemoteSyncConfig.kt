package org.example.data.remote

import org.example.data.SupabaseClientProvider

/**
 * Переключатель синхронизации с Supabase.
 *
 * Код удалённого источника данных написан и подключён (см.
 * SupabaseUserRemoteDataSource / SyncedUserRepository), но ВЫКЛЮЧЕН:
 * [SYNC_ENABLED] = false, поэтому приложение работает только с локальной БД.
 *
 * Чтобы включить: поставить SYNC_ENABLED = true И задать реальные
 * supabase.url / supabase.anonKey в local.properties (или переменные окружения).
 */
object RemoteSyncConfig {

    /** Главный выключатель: true — только по явной просьбе пользователя. */
    const val SYNC_ENABLED = false

    /** Работает удалённый источник: выключатель включён и ключи заданы. */
    val isEnabled: Boolean
        get() = SYNC_ENABLED && SupabaseClientProvider.isConfigured
}
