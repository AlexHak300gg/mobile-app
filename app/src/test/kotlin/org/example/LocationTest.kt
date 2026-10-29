package org.example.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocationTest {

    @Test
    fun `LocationType from returns correct type`() {
        assertEquals(LocationType.POULTRY_HOUSE, LocationType.from("poultry_house"))
        assertEquals(LocationType.SHOP, LocationType.from("shop"))
        assertEquals(LocationType.SECTION, LocationType.from("section"))
    }

    @Test
    fun `LocationType from returns SECTION for unknown`() {
        assertEquals(LocationType.SECTION, LocationType.from("unknown"))
        assertEquals(LocationType.SECTION, LocationType.from(""))
    }

    @Test
    fun `Location stores all fields`() {
        val location = Location(
            id = "loc-1",
            name = "Птичник №1",
            type = LocationType.POULTRY_HOUSE,
            parentId = null,
        )
        assertEquals("loc-1", location.id)
        assertEquals("Птичник №1", location.name)
        assertEquals(LocationType.POULTRY_HOUSE, location.type)
        assertNull(location.parentId)
    }

    @Test
    fun `Location with parent stores parentId`() {
        val parent = Location("parent-1", "Цех забоя", LocationType.SHOP, null)
        val child = Location("child-1", "Участок 1", LocationType.SECTION, parent.id)
        assertEquals("parent-1", child.parentId)
    }
}
