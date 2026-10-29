package org.example.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.example.domain.model.Cell
import org.example.domain.model.Incident
import org.example.domain.model.IncidentStatus
import org.example.domain.model.IncidentType

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val role: String = "inspector",
)

@Serializable
data class CellDto(
    val id: String,
    @SerialName("factory_id") val factoryId: String,
    val number: Int,
    val status: String,
) {
    fun toDomain(): Cell = Cell(
        id = id,
        factoryId = factoryId,
        number = number,
        status = status,
    )
}

@Serializable
data class IncidentDto(
    val id: String,
    @SerialName("cell_id") val cellId: String,
    @SerialName("reporter_id") val reporterId: String,
    val description: String,
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("ai_analysis_json") val aiAnalysis: JsonElement? = null,
    val status: String,
    @SerialName("assigned_to") val assignedTo: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("incident_type") val type: String = "other",
    val latitude: Double? = null,
    val longitude: Double? = null,
) {
    fun toDomain(): Incident = Incident(
        id = id,
        cellId = cellId,
        reporterId = reporterId,
        description = description,
        mediaUrl = mediaUrl,
        aiAnalysis = aiAnalysis?.toString(),
        status = IncidentStatus.from(status),
        assignedTo = assignedTo,
        createdAt = createdAt,
        type = IncidentType.from(type),
        latitude = latitude,
        longitude = longitude,
    )
}

@Serializable
data class IncidentInsert(
    @SerialName("cell_id") val cellId: String,
    val description: String,
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("incident_type") val type: String = "other",
    val latitude: Double? = null,
    val longitude: Double? = null,
)
