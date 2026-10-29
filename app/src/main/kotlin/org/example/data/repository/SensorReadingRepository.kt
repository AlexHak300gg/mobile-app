package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.SensorReadingDao
import org.example.data.local.SensorReadingRow
import org.example.domain.model.SensorReading

interface SensorReadingRepository {
    suspend fun listBySensor(sensorId: String, limit: Int = 100): Result<List<SensorReading>>
    suspend fun listByCell(cellId: String, limit: Int = 200): Result<List<SensorReading>>
    suspend fun latestBySensor(sensorId: String): Result<SensorReading?>
    suspend fun insert(sensorId: String, value: Double): Result<Unit>
}

class LocalSensorReadingRepository(
    private val sensorReadingDao: SensorReadingDao,
) : SensorReadingRepository {

    override suspend fun listBySensor(sensorId: String, limit: Int): Result<List<SensorReading>> =
        withContext(Dispatchers.IO) {
            resultOf { sensorReadingDao.listBySensor(sensorId, limit).map { it.toDomain() } }
        }

    override suspend fun listByCell(cellId: String, limit: Int): Result<List<SensorReading>> =
        withContext(Dispatchers.IO) {
            resultOf { sensorReadingDao.listByCell(cellId, limit).map { it.toDomain() } }
        }

    override suspend fun latestBySensor(sensorId: String): Result<SensorReading?> =
        withContext(Dispatchers.IO) {
            resultOf { sensorReadingDao.latestBySensor(sensorId)?.toDomain() }
        }

    override suspend fun insert(sensorId: String, value: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf { sensorReadingDao.insert(sensorId, value) }
        }
}
