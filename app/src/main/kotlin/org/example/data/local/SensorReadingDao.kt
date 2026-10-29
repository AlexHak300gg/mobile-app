package org.example.data.local

import android.content.ContentValues
import org.example.domain.auth.UuidGenerator
import org.example.domain.model.SensorReading

data class SensorReadingRow(
    val id: String,
    val sensorId: String,
    val value: Double,
    val timestamp: Long,
) {
    fun toDomain(): SensorReading = SensorReading(
        id = id,
        sensorId = sensorId,
        value = value,
        timestamp = timestamp,
    )
}

class SensorReadingDao(private val database: AppDatabase) {

    fun insert(sensorId: String, value: Double, timestamp: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put(AppDatabase.COL_READING_ID, UuidGenerator.v4())
            put(AppDatabase.COL_READING_SENSOR_ID, sensorId)
            put(AppDatabase.COL_READING_VALUE, value)
            put(AppDatabase.COL_READING_TIMESTAMP, timestamp)
        }
        database.writableDatabase.insertOrThrow(AppDatabase.TABLE_SENSOR_READINGS, null, values)
    }

    fun listBySensor(sensorId: String, limit: Int = 100): List<SensorReadingRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_SENSOR_READINGS,
                null,
                "${AppDatabase.COL_READING_SENSOR_ID} = ?",
                arrayOf(sensorId),
                null,
                null,
                "${AppDatabase.COL_READING_TIMESTAMP} DESC",
                limit.toString(),
            )
            .use { cursor -> readAll(cursor) }

    fun listByCell(cellId: String, limit: Int = 200): List<SensorReadingRow> {
        val sql = """
            SELECT r.* FROM ${AppDatabase.TABLE_SENSOR_READINGS} r
            INNER JOIN ${AppDatabase.TABLE_SENSORS} s ON r.${AppDatabase.COL_READING_SENSOR_ID} = s.${AppDatabase.COL_SENSOR_ID}
            WHERE s.${AppDatabase.COL_SENSOR_CELL_ID} = ?
            ORDER BY r.${AppDatabase.COL_READING_TIMESTAMP} DESC
            LIMIT ?
        """.trimIndent()
        return database.readableDatabase
            .rawQuery(sql, arrayOf(cellId, limit.toString()))
            .use { cursor -> readAll(cursor) }
    }

    fun latestBySensor(sensorId: String): SensorReadingRow? =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_SENSOR_READINGS,
                null,
                "${AppDatabase.COL_READING_SENSOR_ID} = ?",
                arrayOf(sensorId),
                null,
                null,
                "${AppDatabase.COL_READING_TIMESTAMP} DESC",
                "1",
            )
            .use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                readAll(cursor).firstOrNull()
            }

    private fun readAll(cursor: android.database.Cursor): List<SensorReadingRow> {
        val rows = mutableListOf<SensorReadingRow>()
        while (cursor.moveToNext()) {
            rows += SensorReadingRow(
                id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_READING_ID)),
                sensorId = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_READING_SENSOR_ID)),
                value = cursor.getDouble(cursor.getColumnIndexOrThrow(AppDatabase.COL_READING_VALUE)),
                timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_READING_TIMESTAMP)),
            )
        }
        return rows
    }
}
