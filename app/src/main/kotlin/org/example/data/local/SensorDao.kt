package org.example.data.local

import android.content.ContentValues
import org.example.domain.model.Sensor
import org.example.domain.model.SensorStatus
import org.example.domain.model.SensorType

data class SensorRow(
    val id: String,
    val cellId: String,
    val type: String,
    val status: String,
    val config: String,
) {
    fun toDomain(): Sensor = Sensor(
        id = id,
        cellId = cellId,
        type = SensorType.from(type),
        status = SensorStatus.from(status),
        config = parseConfig(config),
    )

    private fun parseConfig(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return json.removeSurrounding("{", "}").split(",").mapNotNull { pair ->
            val (key, value) = pair.split(":").map { it.trim().removeSurrounding("\"") }
            if (key.isNotBlank()) key to value else null
        }.toMap()
    }
}

class SensorDao(private val database: AppDatabase) {

    fun listByCell(cellId: String): List<SensorRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_SENSORS,
                null,
                "${AppDatabase.COL_SENSOR_CELL_ID} = ?",
                arrayOf(cellId),
                null,
                null,
                "${AppDatabase.COL_SENSOR_TYPE} ASC",
            )
            .use { cursor -> readAll(cursor) }

    fun findById(id: String): SensorRow? =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_SENSORS,
                null,
                "${AppDatabase.COL_SENSOR_ID} = ?",
                arrayOf(id),
                null,
                null,
                null,
            )
            .use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                readAll(cursor).firstOrNull()
            }

    fun insert(row: SensorRow) {
        val values = ContentValues().apply {
            put(AppDatabase.COL_SENSOR_ID, row.id)
            put(AppDatabase.COL_SENSOR_CELL_ID, row.cellId)
            put(AppDatabase.COL_SENSOR_TYPE, row.type)
            put(AppDatabase.COL_SENSOR_STATUS, row.status)
            put(AppDatabase.COL_SENSOR_CONFIG, row.config)
        }
        database.writableDatabase.insertOrThrow(AppDatabase.TABLE_SENSORS, null, values)
    }

    private fun readAll(cursor: android.database.Cursor): List<SensorRow> {
        val rows = mutableListOf<SensorRow>()
        while (cursor.moveToNext()) {
            rows += SensorRow(
                id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_SENSOR_ID)),
                cellId = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_SENSOR_CELL_ID)),
                type = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_SENSOR_TYPE)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_SENSOR_STATUS)),
                config = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_SENSOR_CONFIG)),
            )
        }
        return rows
    }
}
