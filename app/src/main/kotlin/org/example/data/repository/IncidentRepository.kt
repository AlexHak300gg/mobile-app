package org.example.data.repository

import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.example.core.resultOf
import org.example.data.SupabaseClientProvider
import org.example.data.remote.dto.IncidentDto
import org.example.data.remote.dto.IncidentInsert
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType

interface IncidentRepository {

    suspend fun listActive(): Result<List<Incident>>

    suspend fun listAll(): Result<List<Incident>>

    suspend fun listByStatus(status: IncidentStatus): Result<List<Incident>>

    suspend fun listByType(type: IncidentType): Result<List<Incident>>

    suspend fun listByCell(cellId: String): Result<List<Incident>>

    suspend fun findById(id: String): Result<Incident?>

    suspend fun create(
        cellId: String,
        description: String,
        mediaUrl: String?,
        type: IncidentType = IncidentType.OTHER,
        latitude: Double? = null,
        longitude: Double? = null,
    ): Result<Incident>

    suspend fun accept(incidentId: String, userId: String): Result<Unit>

    suspend fun resolve(incidentId: String): Result<Unit>

    suspend fun updateStatus(incidentId: String, status: IncidentStatus): Result<Unit>

    fun observeChanges(): Flow<Unit>

    suspend fun triggerAnalysis(incidentId: String): Result<Unit>
}

class SupabaseIncidentRepository : IncidentRepository {

    private val client get() = SupabaseClientProvider.client
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun listActive(): Result<List<Incident>> = resultOf {
        client.postgrest[TABLE]
            .select {
                filter { isIn(COL_STATUS, listOf(STATUS_PENDING, STATUS_ACCEPTED)) }
                order(COL_CREATED_AT, Order.DESCENDING)
            }
            .decodeList<IncidentDto>()
            .map { it.toDomain() }
    }

    override suspend fun listAll(): Result<List<Incident>> = resultOf {
        client.postgrest[TABLE]
            .select { order(COL_CREATED_AT, Order.DESCENDING) }
            .decodeList<IncidentDto>()
            .map { it.toDomain() }
    }

    override suspend fun listByStatus(status: IncidentStatus): Result<List<Incident>> = resultOf {
        client.postgrest[TABLE]
            .select {
                filter { eq(COL_STATUS, status.value) }
                order(COL_CREATED_AT, Order.DESCENDING)
            }
            .decodeList<IncidentDto>()
            .map { it.toDomain() }
    }

    override suspend fun listByType(type: IncidentType): Result<List<Incident>> = resultOf {
        client.postgrest[TABLE]
            .select {
                filter { eq(COL_INCIDENT_TYPE, type.value) }
                order(COL_CREATED_AT, Order.DESCENDING)
            }
            .decodeList<IncidentDto>()
            .map { it.toDomain() }
    }

    override suspend fun listByCell(cellId: String): Result<List<Incident>> = resultOf {
        client.postgrest[TABLE]
            .select {
                filter { eq(COL_CELL_ID, cellId) }
                order(COL_CREATED_AT, Order.DESCENDING)
            }
            .decodeList<IncidentDto>()
            .map { it.toDomain() }
    }

    override suspend fun findById(id: String): Result<Incident?> = resultOf {
        client.postgrest[TABLE]
            .select { filter { eq(COL_ID, id) } }
            .decodeSingleOrNull<IncidentDto>()
            ?.toDomain()
    }

    override suspend fun create(
        cellId: String,
        description: String,
        mediaUrl: String?,
        type: IncidentType,
        latitude: Double?,
        longitude: Double?,
    ): Result<Incident> = resultOf {
        client.postgrest[TABLE]
            .insert(
                IncidentInsert(
                    cellId = cellId,
                    description = description.trim(),
                    mediaUrl = mediaUrl,
                    type = type.value,
                    latitude = latitude,
                    longitude = longitude,
                ),
            ) { select() }
            .decodeSingle<IncidentDto>()
            .toDomain()
    }

    override suspend fun accept(incidentId: String, userId: String): Result<Unit> = resultOf {
        client.postgrest[TABLE].update(
            {
                set(COL_STATUS, STATUS_ACCEPTED)
                set(COL_ASSIGNED_TO, userId)
            },
        ) {
            filter { eq(COL_ID, incidentId) }
        }
    }

    override suspend fun resolve(incidentId: String): Result<Unit> = resultOf {
        client.postgrest[TABLE].update(
            { set(COL_STATUS, STATUS_RESOLVED) },
        ) {
            filter { eq(COL_ID, incidentId) }
        }
    }

    override suspend fun updateStatus(incidentId: String, status: IncidentStatus): Result<Unit> =
        resultOf {
            client.postgrest[TABLE].update(
                { set(COL_STATUS, status.value) },
            ) {
                filter { eq(COL_ID, incidentId) }
            }
        }

    override fun observeChanges(): Flow<Unit> = callbackFlow {
        val realtimeChannel = client.channel("incidents-$TABLE")
        val changes = realtimeChannel.postgresChangeFlow<PostgresAction>(schema = SCHEMA) {
            table = TABLE
        }
        val job = launch { changes.collect { trySend(Unit) } }
        realtimeChannel.subscribe()
        awaitClose {
            job.cancel()
            scope.launch { runCatching { realtimeChannel.unsubscribe() } }
        }
    }

    override suspend fun triggerAnalysis(incidentId: String): Result<Unit> = resultOf {
        val response = client.functions.invoke(FUNCTION_ANALYZE) {
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("incident_id", incidentId) }.toString())
        }
        check(response.status.isSuccess()) { "Анализ не выполнен (код ${response.status.value})" }
    }

    private companion object {
        const val TABLE = "incidents"
        const val SCHEMA = "public"
        const val COL_ID = "id"
        const val COL_CELL_ID = "cell_id"
        const val COL_STATUS = "status"
        const val COL_ASSIGNED_TO = "assigned_to"
        const val COL_CREATED_AT = "created_at"
        const val COL_INCIDENT_TYPE = "incident_type"
        const val STATUS_PENDING = "pending"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_RESOLVED = "resolved"
        const val FUNCTION_ANALYZE = "analyze-media"
    }
}
