package org.example.domain.model

enum class IncidentType(val value: String, val label: String) {
    FOREIGN_OBJECT("foreign_object", "Посторонний предмет"),
    CHICKEN_BEHAVIOR("chicken_behavior", "Ненормальное поведение цыплят"),
    DRINKER_ISSUE("drinker_issue", "Проблема с поилкой"),
    LIGHTING("lighting", "Нарушение освещения"),
    ROOM_DAMAGE("room_damage", "Повреждение помещения"),
    EQUIPMENT_FAILURE("equipment_failure", "Отказ оборудования"),
    OTHER("other", "Другое");

    companion object {
        fun from(value: String): IncidentType =
            entries.firstOrNull { it.value == value } ?: OTHER
    }
}
