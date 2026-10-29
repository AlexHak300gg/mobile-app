package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.SensorDao
import org.example.data.local.SensorRow
import org.example.domain.model.Sensor

interface SensorRepository {
    suspend fun listByCell(cellId: String): Result<List<Sensor>>
    suspend fun findById(id: String): Result<Sensor?>
}

class LocalSensorRepository(
    private val sensorDao: SensorDao,
) : SensorRepository {

    override suspend fun listByCell(cellId: String): Result<List<Sensor>> =
        withContext(Dispatchers.IO) {
            resultOf { sensorDao.listByCell(cellId).map { it.toDomain() } }
        }

    override suspend fun findById(id: String): Result<Sensor?> =
        withContext(Dispatchers.IO) {
            resultOf { sensorDao.findById(id)?.toDomain() }
        }
}
