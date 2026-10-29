package org.example.data.local

import org.example.domain.model.Location
import org.example.domain.model.LocationType

data class LocationRow(
    val id: String,
    val name: String,
    val type: String,
    val parentId: String?,
) {
    fun toDomain(): Location = Location(
        id = id,
        name = name,
        type = LocationType.from(type),
        parentId = parentId,
    )
}

class LocationDao(private val database: AppDatabase) {

    fun listAll(): List<LocationRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_LOCATIONS,
                null,
                null,
                null,
                null,
                null,
                "${AppDatabase.COL_LOC_NAME} ASC",
            )
            .use { cursor -> readAll(cursor) }

    fun findById(id: String): LocationRow? =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_LOCATIONS,
                null,
                "${AppDatabase.COL_LOC_ID} = ?",
                arrayOf(id),
                null,
                null,
                null,
            )
            .use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                readAll(cursor).firstOrNull()
            }

    private fun readAll(cursor: android.database.Cursor): List<LocationRow> {
        val rows = mutableListOf<LocationRow>()
        while (cursor.moveToNext()) {
            val parentIndex = cursor.getColumnIndex(AppDatabase.COL_LOC_PARENT_ID)
            rows += LocationRow(
                id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_LOC_ID)),
                name = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_LOC_NAME)),
                type = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_LOC_TYPE)),
                parentId = if (parentIndex >= 0 && !cursor.isNull(parentIndex)) {
                    cursor.getString(parentIndex)
                } else {
                    null
                },
            )
        }
        return rows
    }
}
