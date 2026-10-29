package org.example.domain.model

data class SensorReading(
    val id: String,
    val sensorId: String,
    val value: Double,
    val timestamp: Long,
)
