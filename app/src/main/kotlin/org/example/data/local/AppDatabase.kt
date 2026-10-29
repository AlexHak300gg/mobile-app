package org.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    val userDao: UserDao by lazy { UserDao(this) }
    val cellDao: CellDao by lazy { CellDao(this) }
    val incidentDao: IncidentDao by lazy { IncidentDao(this) }
    val locationDao: LocationDao by lazy { LocationDao(this) }
    val sensorDao: SensorDao by lazy { SensorDao(this) }
    val sensorReadingDao: SensorReadingDao by lazy { SensorReadingDao(this) }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COL_ID TEXT PRIMARY KEY NOT NULL,
                $COL_EMAIL TEXT NOT NULL UNIQUE,
                $COL_USERNAME TEXT NOT NULL UNIQUE,
                $COL_FULL_NAME TEXT NOT NULL DEFAULT '',
                $COL_ROLE TEXT NOT NULL DEFAULT '$ROLE_INSPECTOR',
                $COL_PASSWORD_SALT TEXT NOT NULL,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_CELLS (
                $COL_ID TEXT PRIMARY KEY NOT NULL,
                $COL_FACTORY_ID TEXT NOT NULL DEFAULT 'local',
                $COL_NUMBER INTEGER NOT NULL UNIQUE,
                $COL_STATUS TEXT NOT NULL DEFAULT 'ok'
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_LOCATIONS (
                $COL_LOC_ID TEXT PRIMARY KEY NOT NULL,
                $COL_LOC_NAME TEXT NOT NULL,
                $COL_LOC_TYPE TEXT NOT NULL,
                $COL_LOC_PARENT_ID TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_SENSORS (
                $COL_SENSOR_ID TEXT PRIMARY KEY NOT NULL,
                $COL_SENSOR_CELL_ID TEXT NOT NULL,
                $COL_SENSOR_TYPE TEXT NOT NULL,
                $COL_SENSOR_STATUS TEXT NOT NULL DEFAULT 'online',
                $COL_SENSOR_CONFIG TEXT NOT NULL DEFAULT '{}',
                FOREIGN KEY ($COL_SENSOR_CELL_ID) REFERENCES $TABLE_CELLS ($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_SENSOR_READINGS (
                $COL_READING_ID TEXT PRIMARY KEY NOT NULL,
                $COL_READING_SENSOR_ID TEXT NOT NULL,
                $COL_READING_VALUE REAL NOT NULL,
                $COL_READING_TIMESTAMP INTEGER NOT NULL,
                FOREIGN KEY ($COL_READING_SENSOR_ID) REFERENCES $TABLE_SENSORS ($COL_SENSOR_ID) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_INCIDENTS (
                $COL_ID TEXT PRIMARY KEY NOT NULL,
                $COL_CELL_ID TEXT NOT NULL,
                $COL_REPORTER_ID TEXT NOT NULL,
                $COL_DESCRIPTION TEXT NOT NULL,
                $COL_MEDIA_URL TEXT,
                $COL_AI_ANALYSIS TEXT,
                $COL_STATUS TEXT NOT NULL DEFAULT 'pending',
                $COL_ASSIGNED_TO TEXT,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_INCIDENT_TYPE TEXT NOT NULL DEFAULT 'other',
                $COL_LATITUDE REAL,
                $COL_LONGITUDE REAL,
                FOREIGN KEY ($COL_CELL_ID) REFERENCES $TABLE_CELLS ($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        seedCells(db)
        seedLocations(db)
        seedSensors(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Локальный режим: при изменении схемы проще пересоздать БД,
        // чем аккуратно мигрировать (старый инкрементальный путь падал
        // на duplicate column при обновлении со старых версий).
        dropAll(db)
        onCreate(db)
    }

    private fun dropAll(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SENSOR_READINGS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SENSORS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_INCIDENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LOCATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CELLS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
    }

    private fun seedCells(db: SQLiteDatabase) {
        val statuses = listOf("ok", "occupied")
        for (number in 1..CELLS_SEED_COUNT) {
            db.execSQL(
                "INSERT INTO $TABLE_CELLS ($COL_ID, $COL_FACTORY_ID, $COL_NUMBER, $COL_STATUS) VALUES (?, ?, ?, ?)",
                arrayOf<Any>(
                    "$CELL_PREFIX$number",
                    "local",
                    number,
                    statuses[(number - 1) % statuses.size],
                ),
            )
        }
    }

    private fun seedLocations(db: SQLiteDatabase) {
        val locations = listOf(
            Triple("loc-poultry-1", "Птичник №1", "poultry_house"),
            Triple("loc-poultry-2", "Птичник №2", "poultry_house"),
            Triple("loc-shop-1", "Цех забоя", "shop"),
            Triple("loc-section-1", "Участок 1", "section"),
            Triple("loc-section-2", "Участок 2", "section"),
        )
        for ((id, name, type) in locations) {
            db.execSQL(
                "INSERT OR IGNORE INTO $TABLE_LOCATIONS ($COL_LOC_ID, $COL_LOC_NAME, $COL_LOC_TYPE, $COL_LOC_PARENT_ID) VALUES (?, ?, ?, ?)",
                arrayOf<Any?>(id, name, type, null),
            )
        }
    }

    private fun seedSensors(db: SQLiteDatabase) {
        val sensorTypes = listOf("temperature", "humidity", "ammonia", "co2", "light", "weight")
        for (cellNumber in 1..CELLS_SEED_COUNT) {
            val cellId = "$CELL_PREFIX$cellNumber"
            for ((index, type) in sensorTypes.withIndex()) {
                val sensorId = "sensor-$cellNumber-$type"
                db.execSQL(
                    "INSERT OR IGNORE INTO $TABLE_SENSORS ($COL_SENSOR_ID, $COL_SENSOR_CELL_ID, $COL_SENSOR_TYPE, $COL_SENSOR_STATUS, $COL_SENSOR_CONFIG) VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any>(sensorId, cellId, type, "online", "{}"),
                )
            }
        }
    }

    companion object {
        private const val DB_NAME = "mobile_app.db"
        private const val DB_VERSION = 4

        const val TABLE_USERS = "users"
        const val COL_ID = "id"
        const val COL_EMAIL = "email"
        const val COL_USERNAME = "username"
        const val COL_FULL_NAME = "full_name"
        const val COL_ROLE = "role"
        const val COL_PASSWORD_SALT = "password_salt"
        const val COL_PASSWORD_HASH = "password_hash"
        const val COL_CREATED_AT = "created_at"

        const val TABLE_CELLS = "cells"
        const val COL_FACTORY_ID = "factory_id"
        const val COL_NUMBER = "number"
        const val COL_STATUS = "status"

        const val TABLE_LOCATIONS = "locations"
        const val COL_LOC_ID = "id"
        const val COL_LOC_NAME = "name"
        const val COL_LOC_TYPE = "type"
        const val COL_LOC_PARENT_ID = "parent_id"

        const val TABLE_SENSORS = "sensors"
        const val COL_SENSOR_ID = "id"
        const val COL_SENSOR_CELL_ID = "cell_id"
        const val COL_SENSOR_TYPE = "type"
        const val COL_SENSOR_STATUS = "status"
        const val COL_SENSOR_CONFIG = "config"

        const val TABLE_SENSOR_READINGS = "sensor_readings"
        const val COL_READING_ID = "id"
        const val COL_READING_SENSOR_ID = "sensor_id"
        const val COL_READING_VALUE = "value"
        const val COL_READING_TIMESTAMP = "timestamp"

        const val TABLE_INCIDENTS = "incidents"
        const val COL_CELL_ID = "cell_id"
        const val COL_REPORTER_ID = "reporter_id"
        const val COL_DESCRIPTION = "description"
        const val COL_MEDIA_URL = "media_url"
        const val COL_AI_ANALYSIS = "ai_analysis"
        const val COL_ASSIGNED_TO = "assigned_to"
        const val COL_INCIDENT_TYPE = "incident_type"
        const val COL_LATITUDE = "latitude"
        const val COL_LONGITUDE = "longitude"

        const val ROLE_INSPECTOR = "inspector"
        const val ROLE_OPERATOR = "operator"
        const val ROLE_ADMIN = "admin"

        const val STATUS_PENDING = "pending"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_RESOLVED = "resolved"

        private const val CELL_PREFIX = "cell-"
        private const val CELLS_SEED_COUNT = 12

        @Volatile
        private var instance: AppDatabase? = null

        @Synchronized
        fun initialize(context: Context): AppDatabase = instance ?: run {
            val appContext = context.applicationContext
            val database = try {
                AppDatabase(appContext).also { it.readableDatabase }
            } catch (first: Exception) {
                // Повреждённая/несовместимая БД со старой установки:
                // удаляем и пробуем создать заново (локальные данные восстановимы).
                appContext.deleteDatabase(DB_NAME)
                AppDatabase(appContext).also { it.readableDatabase }
            }
            instance = database
            database
        }

        fun get(): AppDatabase =
            instance ?: error("БД не инициализирована: вызовите AppDatabase.initialize() при старте")
    }
}
