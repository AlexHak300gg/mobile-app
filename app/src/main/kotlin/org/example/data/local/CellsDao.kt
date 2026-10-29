package org.example.data.local

import org.example.domain.model.Cell

/** Внутренняя строка таблицы cells. */
data class CellRow(
    val id: String,
    val factoryId: String,
    val number: Int,
    val status: String,
) {
    fun toDomain(): Cell = Cell(id = id, factoryId = factoryId, number = number, status = status)
}

/** Справочник ячеек в локальной БД. */
class CellDao(private val database: AppDatabase) {

    /** Все ячейки, отсортированные по номеру. */
    fun listAll(): List<CellRow> =
        database.readableDatabase
            .query(
                AppDatabase.TABLE_CELLS,
                null,
                null,
                null,
                null,
                null,
                "${AppDatabase.COL_NUMBER} ASC",
            )
            .use { cursor -> readAll(cursor) }

    private fun readAll(cursor: android.database.Cursor): List<CellRow> {
        val rows = mutableListOf<CellRow>()
        while (cursor.moveToNext()) {
            rows += CellRow(
                id = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_ID)),
                factoryId = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_FACTORY_ID)),
                number = cursor.getInt(cursor.getColumnIndexOrThrow(AppDatabase.COL_NUMBER)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(AppDatabase.COL_STATUS)),
            )
        }
        return rows
    }
}