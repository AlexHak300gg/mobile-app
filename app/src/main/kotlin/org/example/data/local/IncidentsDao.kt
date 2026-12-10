package org.example.data.local

import android.content.ContentValues
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IncidentRow(
    val id: String,
    val cellId: String,
    val reporterId: String,
    val description: String,
    val mediaUrl: String?,
    val aiAnalysis: String?,
    val status: String,
    val assignedTo: String?,
    val createdAt: Long,
    val type: String,
    val latitude: Double?,
    val longitude: Double?,
) {
    fun toDomain(): Incident = Incident(
        id = id,
        cellId = cellId,
        reporterId = reporterId,
        description = description,
        mediaUrl = mediaUrl,
        aiAnalysis = aiAnalysis,
        status = IncidentStatus.from(status),
        assignedTo = assignedTo,
        createdAt = formatDate(createdAt),
        type = IncidentType.from(type),
        latitude = latitude,
        longitude = longitude,
    )

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("dd.MM.yy HH:mm", Locale.getDefault()).format(Date(millis))
}

class IncidentDao(private val database: AppDatabase) {

    fun listActive(): List<IncidentRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                "${AppDatabase.COL_STATUS} IN (?, ?)",
                arrayOf(AppDatabase.STATUS_PENDING, AppDatabase.STATUS_ACCEPTED),
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
            )
            .use { cursor -> readAll(cursor) }

    fun listAll(): List<IncidentRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                null,
                null,
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
            )
            .use { cursor -> readAll(cursor) }

    fun listByStatus(status: String): List<IncidentRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                "${AppDatabase.COL_STATUS} = ?",
                arrayOf(status),
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
            )
            .use { cursor -> readAll(cursor) }

    fun listByType(type: String): List<IncidentRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                "${AppDatabase.COL_INCIDENT_TYPE} = ?",
                arrayOf(type),
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
            )
            .use { cursor -> readAll(cursor) }

    fun listByCell(cellId: String): List<IncidentRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                "${AppDatabase.COL_CELL_ID} = ?",
                arrayOf(cellId),
                null,
                null,
                "${AppDatabase.COL_CREATED_AT} DESC",
            )
            .use { cursor -> readAll(cursor) }

    fun findById(id: String): IncidentRow? =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_INCIDENTS,
                null,
                "${AppDatabase.COL_ID} = ?",
                arrayOf(id),
                null,
                null,
                null,
            )
            .use { cursor ->
                // moveToFirst() уже ставит курсор НА первую строку — читаем её
                // напрямую. Раньше здесь вызывался readAll(), начинающийся с
                // moveToNext(), из-за чего единственная строка пропускалась и
                // экран деталей всегда показывал «Инцидент не найден».
                if (cursor.moveToFirst()) readRow(cursor) else null
            }

    fun insert(row: IncidentRow) {
        val values = ContentValues().apply {
            put(AppDatabase.COL_ID, row.id)
            put(AppDatabase.COL_CELL_ID, row.cellId)
            put(AppDatabase.COL_REPORTER_ID, row.reporterId)
            put(AppDatabase.COL_DESCRIPTION, row.description)
            put(AppDatabase.COL_MEDIA_URL, row.mediaUrl)
            put(AppDatabase.COL_AI_ANALYSIS, row.aiAnalysis)
            put(AppDatabase.COL_STATUS, row.status)
            put(AppDatabase.COL_ASSIGNED_TO, row.assignedTo)
            put(AppDatabase.COL_CREATED_AT, row.createdAt)
            put(AppDatabase.COL_INCIDENT_TYPE, row.type)
            put(AppDatabase.COL_LATITUDE, row.latitude)
            put(AppDatabase.COL_LONGITUDE, row.longitude)
        }
        database.writableDatabase.insertOrThrow(AppDatabase.TABLE_INCIDENTS, null, values)
    }

    fun accept(id: String, assignedTo: String): Boolean {
        val values = ContentValues().apply {
            put(AppDatabase.COL_STATUS, AppDatabase.STATUS_ACCEPTED)
            put(AppDatabase.COL_ASSIGNED_TO, assignedTo)
        }
        return database.writableDatabase.update(
            AppDatabase.TABLE_INCIDENTS,
            values,
            "${AppDatabase.COL_ID} = ? AND ${AppDatabase.COL_STATUS} = ? AND " +
                "(${AppDatabase.COL_ASSIGNED_TO} IS NULL OR ${AppDatabase.COL_ASSIGNED_TO} = ?)",
            arrayOf(id, AppDatabase.STATUS_PENDING, assignedTo),
        ) == 1
    }

    fun resolve(id: String, userId: String, isAdmin: Boolean): Boolean {
        val values = ContentValues().apply { put(AppDatabase.COL_STATUS, AppDatabase.STATUS_RESOLVED) }
        return database.writableDatabase.update(
            AppDatabase.TABLE_INCIDENTS,
            values,
            "${AppDatabase.COL_ID} = ? AND ${AppDatabase.COL_STATUS} = ? AND " +
                "(${AppDatabase.COL_ASSIGNED_TO} = ? OR ? = '1')",
            arrayOf(id, AppDatabase.STATUS_ACCEPTED, userId, if (isAdmin) "1" else "0"),
        ) == 1
    }

    fun updateStatus(id: String, status: String) {
        val values = ContentValues().apply { put(AppDatabase.COL_STATUS, status) }
        database.writableDatabase.update(
            AppDatabase.TABLE_INCIDENTS,
            values,
            "${AppDatabase.COL_ID} = ?",
            arrayOf(id),
        )
    }

    private fun readAll(cursor: android.database.Cursor): List<IncidentRow> {
        val rows = mutableListOf<IncidentRow>()
        while (cursor.moveToNext()) {
            rows += readRow(cursor)
        }
        return rows
    }

    /** Читает строку под текущей позицией курсора (без сдвига). */
    private fun readRow(cursor: android.database.Cursor): IncidentRow =
        IncidentRow(
            id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_ID)),
            cellId = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_CELL_ID)),
            reporterId = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_REPORTER_ID)),
            description = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_DESCRIPTION)),
            mediaUrl = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_MEDIA_URL)),
            aiAnalysis = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_AI_ANALYSIS)),
            status = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_STATUS)),
            assignedTo = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_ASSIGNED_TO)),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(AppDatabase.COL_CREATED_AT)),
            type = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_INCIDENT_TYPE)),
            latitude = cursor.getColumnIndex(AppDatabase.COL_LATITUDE).let { if (it >= 0 && !cursor.isNull(it)) cursor.getDouble(it) else null },
            longitude = cursor.getColumnIndex(AppDatabase.COL_LONGITUDE).let { if (it >= 0 && !cursor.isNull(it)) cursor.getDouble(it) else null },
        )
}
