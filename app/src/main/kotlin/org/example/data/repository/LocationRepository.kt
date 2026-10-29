package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.LocationDao
import org.example.domain.model.Location

interface LocationRepository {
    suspend fun listLocations(): Result<List<Location>>
    suspend fun findById(id: String): Result<Location?>
}

class LocalLocationRepository(
    private val locationDao: LocationDao,
) : LocationRepository {

    override suspend fun listLocations(): Result<List<Location>> =
        withContext(Dispatchers.IO) {
            resultOf { locationDao.listAll().map { it.toDomain() } }
        }

    override suspend fun findById(id: String): Result<Location?> =
        withContext(Dispatchers.IO) {
            resultOf { locationDao.findById(id)?.toDomain() }
        }
}
