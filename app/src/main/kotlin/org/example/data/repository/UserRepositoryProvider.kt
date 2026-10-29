package org.example.data.repository

import org.example.data.local.UserDao
import org.example.data.remote.RemoteSyncConfig
import org.example.data.remote.SupabaseUserRemoteDataSource

/** Сборка репозитория пользователей: локальная БД + (опционально) Supabase. */
object UserRepositoryProvider {

    fun create(userDao: UserDao): UserRepository {
        val local = LocalUserRepository(userDao)
        // Supabase подключается декоратором только после явного включения RemoteSyncConfig.
        if (!RemoteSyncConfig.isEnabled) return local
        return SyncedUserRepository(local, SupabaseUserRemoteDataSource())
    }
}
