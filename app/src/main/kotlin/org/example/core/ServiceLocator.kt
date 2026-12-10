package org.example.core

import android.app.Application
import org.example.data.AppDataSource
import org.example.data.local.AppDatabase
import org.example.data.local.SessionStore
import org.example.data.local.SettingsDataStore
import org.example.data.local.SettingsStore
import org.example.data.repository.AuthRepository
import org.example.data.repository.CellRepository
import org.example.data.repository.IncidentRepository
import org.example.data.repository.LocalAuthRepository
import org.example.data.repository.LocalCellRepository
import org.example.data.repository.LocalIncidentRepository
import org.example.data.repository.LocalLocationRepository
import org.example.data.repository.LocalMediaRepository
import org.example.data.repository.LocalSensorRepository
import org.example.data.repository.LocalSensorReadingRepository
import org.example.data.repository.LocationRepository
import org.example.data.repository.MediaRepository
import org.example.data.repository.SensorRepository
import org.example.data.repository.SensorReadingRepository
import org.example.data.repository.SupabaseAuthRepository
import org.example.data.repository.SupabaseCellRepository
import org.example.data.repository.SupabaseIncidentRepository
import org.example.data.repository.SupabaseMediaRepository
import org.example.data.repository.UserRepository
import org.example.data.repository.UserRepositoryProvider

/**
 * Простая точка сборки зависимостей (без внешних DI-библиотек).
 * Инициализируется один раз в MobileApp.onCreate.
 */
object ServiceLocator {

    lateinit var application: Application
        private set

    private var initialized = false

    /** Локальная БД (единственный экземпляр). */
    val database: AppDatabase get() = AppDatabase.get()

    /** Текущая сессия (id авторизованного пользователя). */
    val sessionStore: SessionStore by lazy { SessionStore(application) }

    /** Настройки приложения (звук). */
    val settingsStore: SettingsStore by lazy { SettingsStore(application) }

    /** Настройки на DataStore (актуальное хранилище). */
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }

    /**
     * Аутентификация: локальная БД (по умолчанию) либо Supabase Auth.
     * Переключение — через [AppDataSource.LOCAL_ONLY].
     */
    val authRepository: AuthRepository by lazy {
        if (AppDataSource.LOCAL_ONLY) {
            LocalAuthRepository(database.userDao, sessionStore)
        } else {
            SupabaseAuthRepository()
        }
    }

    /** Справочник ячеек: локальная БД либо Supabase. */
    val cellRepository: CellRepository by lazy {
        if (AppDataSource.LOCAL_ONLY) {
            LocalCellRepository(database.cellDao)
        } else {
            SupabaseCellRepository()
        }
    }

    /** Инциденты: локальная БД (CRUD + опрос) либо Supabase (CRUD + Realtime). */
    val incidentRepository: IncidentRepository by lazy {
        if (AppDataSource.LOCAL_ONLY) {
            LocalIncidentRepository(database.incidentDao, sessionStore, database.userDao)
        } else {
            SupabaseIncidentRepository()
        }
    }

    /** Медиа: файлы приложения (по умолчанию) либо Supabase Storage. */
    val mediaRepository: MediaRepository by lazy {
        if (AppDataSource.LOCAL_ONLY) {
            LocalMediaRepository(application)
        } else {
            SupabaseMediaRepository()
        }
    }

    /** Справочник мест обнаружения (птичники, цеха, участки). */
    val locationRepository: LocationRepository by lazy {
        LocalLocationRepository(database.locationDao)
    }

    /** Датчики в локальной БД. */
    val sensorRepository: SensorRepository by lazy {
        LocalSensorRepository(database.sensorDao)
    }

    /** Показания датчиков в локальной БД. */
    val sensorReadingRepository: SensorReadingRepository by lazy {
        LocalSensorReadingRepository(database.sensorReadingDao)
    }

    /** Репозиторий пользователей (локальный или с Supabase-декоратором). */
    val userRepository: UserRepository by lazy { UserRepositoryProvider.create(database.userDao) }

    /** Вызывается при старте приложения: здесь же создаётся локальная БД. */
    fun init(app: Application) {
        if (initialized) return
        application = app
        initialized = true
        // Инициализация локальной базы данных при старте.
        AppDatabase.initialize(app)
    }
}
