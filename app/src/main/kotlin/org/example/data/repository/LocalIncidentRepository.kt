package org.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.example.core.resultOf
import org.example.data.local.AppDatabase
import org.example.data.local.IncidentDao
import org.example.data.local.IncidentRow
import org.example.data.local.SessionStore
import org.example.data.local.UserDao
import org.example.domain.auth.UuidGenerator
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType

class LocalIncidentRepository(
    private val incidentDao: IncidentDao,
    private val sessionStore: SessionStore,
    private val userDao: UserDao,
) : IncidentRepository {

    override suspend fun listActive(): Result<List<Incident>> = withContext(Dispatchers.IO) {
        resultOf { incidentDao.listActive().map { it.toDomain() } }
    }

    override suspend fun listAll(): Result<List<Incident>> = withContext(Dispatchers.IO) {
        resultOf { incidentDao.listAll().map { it.toDomain() } }
    }

    override suspend fun listByStatus(status: IncidentStatus): Result<List<Incident>> =
        withContext(Dispatchers.IO) {
            resultOf { incidentDao.listByStatus(status.value).map { it.toDomain() } }
        }

    override suspend fun listByType(type: IncidentType): Result<List<Incident>> =
        withContext(Dispatchers.IO) {
            resultOf { incidentDao.listByType(type.value).map { it.toDomain() } }
        }

    override suspend fun listByCell(cellId: String): Result<List<Incident>> =
        withContext(Dispatchers.IO) {
            resultOf { incidentDao.listByCell(cellId).map { it.toDomain() } }
        }

    override suspend fun findById(id: String): Result<Incident?> = withContext(Dispatchers.IO) {
        resultOf { incidentDao.findById(id)?.toDomain() }
    }

    override suspend fun create(
        cellId: String,
        description: String,
        mediaUrl: String?,
        type: IncidentType,
        latitude: Double?,
        longitude: Double?,
    ): Result<Incident> = withContext(Dispatchers.IO) {
        resultOf {
            val reporterId = sessionStore.currentUserId()
                ?: error("Требуется авторизация")
            val row = IncidentRow(
                id = UuidGenerator.v4(),
                cellId = cellId,
                reporterId = reporterId,
                description = description.trim(),
                mediaUrl = mediaUrl,
                aiAnalysis = null,
                status = AppDatabase.STATUS_PENDING,
                assignedTo = null,
                createdAt = System.currentTimeMillis(),
                type = type.value,
                latitude = latitude,
                longitude = longitude,
            )
            incidentDao.insert(row)
            row.toDomain()
        }
    }

    override suspend fun accept(incidentId: String, userId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf {
                check(incidentDao.accept(incidentId, userId)) { "Инцидент уже принят или недоступен" }
            }
        }

    override suspend fun resolve(incidentId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf {
                val userId = sessionStore.currentUserId() ?: error("Требуется авторизация")
                check(incidentDao.resolve(incidentId, userId, userDao.findById(userId)?.role == "admin")) {
                    "Не удалось завершить: статус или исполнитель изменился"
                }
            }
        }

    override suspend fun updateStatus(incidentId: String, status: IncidentStatus): Result<Unit> =
        withContext(Dispatchers.IO) {
            resultOf { incidentDao.updateStatus(incidentId, status.value) }
        }

    override fun observeChanges(): Flow<Unit> = flow {
        while (currentCoroutineContext().isActive) {
            emit(Unit)
            delay(POLL_INTERVAL_MS)
        }
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1_500L
    }
}
