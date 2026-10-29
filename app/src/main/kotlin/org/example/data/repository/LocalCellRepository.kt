package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.CellDao
import org.example.domain.model.Cell

/** Справочник ячеек из локальной БД. */
class LocalCellRepository(private val cellDao: CellDao) : CellRepository {

    override suspend fun listCells(): Result<List<Cell>> = withContext(Dispatchers.IO) {
        resultOf { cellDao.listAll().map { it.toDomain() } }
    }
}