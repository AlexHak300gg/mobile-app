package org.example.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class SensorTest {

    @Test
    fun `SensorType from returns correct type`() {
        assertEquals(SensorType.TEMPERATURE, SensorType.from("temperature"))
        assertEquals(SensorType.HUMIDITY, SensorType.from("humidity"))
        assertEquals(SensorType.AMMONIA, SensorType.from("ammonia"))
        assertEquals(SensorType.CO2, SensorType.from("co2"))
        assertEquals(SensorType.LIGHT, SensorType.from("light"))
        assertEquals(SensorType.WEIGHT, SensorType.from("weight"))
    }

    @Test
    fun `SensorType from returns TEMPERATURE for unknown`() {
        assertEquals(SensorType.TEMPERATURE, SensorType.from("unknown"))
        assertEquals(SensorType.TEMPERATURE, SensorType.from(""))
    }

    @Test
    fun `SensorStatus from returns correct status`() {
        assertEquals(SensorStatus.ONLINE, SensorStatus.from("online"))
        assertEquals(SensorStatus.OFFLINE, SensorStatus.from("offline"))
        assertEquals(SensorStatus.ERROR, SensorStatus.from("error"))
    }

    @Test
    fun `Sensor stores all fields`() {
        val sensor = Sensor(
            id = "sensor-1",
            cellId = "cell-1",
            type = SensorType.TEMPERATURE,
            status = SensorStatus.ONLINE,
            config = mapOf("min" to "10", "max" to "30"),
        )
        assertEquals("sensor-1", sensor.id)
        assertEquals("cell-1", sensor.cellId)
        assertEquals(SensorType.TEMPERATURE, sensor.type)
        assertEquals(SensorStatus.ONLINE, sensor.status)
        assertEquals("10", sensor.config["min"])
        assertEquals("30", sensor.config["max"])
    }

    @Test
    fun `SensorReading stores all fields`() {
        val reading = SensorReading(
            id = "reading-1",
            sensorId = "sensor-1",
            value = 25.5,
            timestamp = 1700000000000L,
        )
        assertEquals("reading-1", reading.id)
        assertEquals("sensor-1", reading.sensorId)
        assertEquals(25.5, reading.value)
        assertEquals(1700000000000L, reading.timestamp)
    }
}
