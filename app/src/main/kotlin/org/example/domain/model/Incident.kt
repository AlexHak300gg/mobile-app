package org.example.domain.model

/** Инцидент (таблица incidents). */
data class Incident(
    val id: String,
    val cellId: String,
    val reporterId: String,
    val description: String,
    val mediaUrl: String?,
    val aiAnalysis: String?,
    val status: IncidentStatus,
    val assignedTo: String?,
    val createdAt: String?,
    val type: IncidentType = IncidentType.OTHER,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/** Статусы инцидента из схемы БД. */
enum class IncidentStatus(val value: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    RESOLVED("resolved"),
    UNKNOWN("unknown");

    companion object {
        fun from(value: String): IncidentStatus =
            entries.firstOrNull { it.value == value } ?: UNKNOWN
    }
}
