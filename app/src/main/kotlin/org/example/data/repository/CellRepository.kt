package org.example.data.repository

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import org.example.core.resultOf
import org.example.data.SupabaseClientProvider
import org.example.data.remote.dto.CellDto
import org.example.domain.model.Cell

/** Справочник ячеек (таблица cells). */
interface CellRepository {
    suspend fun listCells(): Result<List<Cell>>
}

class SupabaseCellRepository : CellRepository {

    private val client get() = SupabaseClientProvider.client

    override suspend fun listCells(): Result<List<Cell>> = resultOf {
        client.postgrest[TABLE_CELLS]
            .select { order(COL_NUMBER, Order.ASCENDING) }
            .decodeList<CellDto>()
            .map { it.toDomain() }
    }

    private companion object {
        const val TABLE_CELLS = "cells"
        const val COL_NUMBER = "number"
    }
}
