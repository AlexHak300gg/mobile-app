package org.example.data

/**
 * Режим работы с данными приложения.
 *
 * Сейчас приложение работает только с локальной БД (SQLite + файлы), поэтому
 * [LOCAL_ONLY] = true, а весь Supabase-код лежит в неиспользуемой ветке.
 * Чтобы вернуть Supabase: поставить [LOCAL_ONLY] = false и задать
 * supabase.url / supabase.anonKey в local.properties (или переменные окружения).
 */
object AppDataSource {

    /** true — все репозитории работают локально, без подключения к Supabase. */
    const val LOCAL_ONLY = false
}