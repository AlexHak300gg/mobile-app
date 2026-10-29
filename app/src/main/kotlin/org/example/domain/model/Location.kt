package org.example.domain.model

data class Location(
    val id: String,
    val name: String,
    val type: LocationType,
    val parentId: String?,
)

enum class LocationType(val value: String, val label: String) {
    POULTRY_HOUSE("poultry_house", "Птичник"),
    SHOP("shop", "Цех"),
    SECTION("section", "Участок");

    companion object {
        fun from(value: String): LocationType =
            entries.firstOrNull { it.value == value } ?: SECTION
    }
}
