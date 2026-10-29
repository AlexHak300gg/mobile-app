package org.example.domain.model

data class Sensor(
    val id: String,
    val cellId: String,
    val type: SensorType,
    val status: SensorStatus,
    val config: Map<String, String> = emptyMap(),
)

enum class SensorType(val value: String, val label: String, val unit: String) {
    TEMPERATURE("temperature", "Температура", "°C"),
    HUMIDITY("humidity", "Влажность", "%"),
    AMMONIA("ammonia", "Аммиак", "ppm"),
    CO2("co2", "CO₂", "ppm"),
    LIGHT("light", "Освещение", "лк"),
    WEIGHT("weight", "Вес", "кг");

    companion object {
        fun from(value: String): SensorType =
            entries.firstOrNull { it.value == value } ?: TEMPERATURE
    }
}

enum class SensorStatus(val value: String, val label: String) {
    ONLINE("online", "Онлайн"),
    OFFLINE("offline", "Офлайн"),
    ERROR("error", "Ошибка");

    companion object {
        fun from(value: String): SensorStatus =
            entries.firstOrNull { it.value == value } ?: OFFLINE
    }
}
