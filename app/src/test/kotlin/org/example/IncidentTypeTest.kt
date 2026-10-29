package org.example.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class IncidentTypeTest {

    @Test
    fun `from returns correct type for known value`() {
        assertEquals(IncidentType.FOREIGN_OBJECT, IncidentType.from("foreign_object"))
        assertEquals(IncidentType.CHICKEN_BEHAVIOR, IncidentType.from("chicken_behavior"))
        assertEquals(IncidentType.DRINKER_ISSUE, IncidentType.from("drinker_issue"))
        assertEquals(IncidentType.LIGHTING, IncidentType.from("lighting"))
        assertEquals(IncidentType.ROOM_DAMAGE, IncidentType.from("room_damage"))
        assertEquals(IncidentType.EQUIPMENT_FAILURE, IncidentType.from("equipment_failure"))
        assertEquals(IncidentType.OTHER, IncidentType.from("other"))
    }

    @Test
    fun `from returns OTHER for unknown value`() {
        assertEquals(IncidentType.OTHER, IncidentType.from("unknown"))
        assertEquals(IncidentType.OTHER, IncidentType.from(""))
    }

    @Test
    fun `all types have non-empty label`() {
        IncidentType.entries.forEach { type ->
            assertTrue(type.label.isNotBlank(), "Label should not be empty for ${type.value}")
        }
    }

    private fun assertTrue(condition: Boolean, message: String? = null) {
        if (!condition) throw AssertionError(message)
    }
}
