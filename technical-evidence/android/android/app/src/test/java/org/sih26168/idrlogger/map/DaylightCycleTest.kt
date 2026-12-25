package org.sih26168.idrlogger.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaylightCycleTest {
    private val bengaluruLat = 12.9716
    private val bengaluruLon = 77.5946

    @Test fun bengaluruNoonIsDaylightAndBrighterThanMidnight() {
        val noon = DaylightCycle.lighting(bengaluruLat, bengaluruLon, 80, 12 * 60, 330)
        val midnight = DaylightCycle.lighting(bengaluruLat, bengaluruLon, 80, 0, 330)
        assertEquals("DAYLIGHT", noon.periodLabel)
        assertEquals("NIGHT", midnight.periodLabel)
        assertTrue(noon.elevationDeg > midnight.elevationDeg)
        assertTrue(noon.intensity > midnight.intensity)
        assertTrue(noon.atmosphereAlpha < midnight.atmosphereAlpha)
    }

    @Test fun solarPreviewAlwaysProducesMapLibreSafeValues() {
        (0 until 1440 step 15).forEach { minute ->
            val value = DaylightCycle.lighting(bengaluruLat, bengaluruLon, 328, minute, 330)
            assertTrue(value.azimuthDeg in 0.0..360.0)
            assertTrue(value.mapLibrePolarDeg in 0f..180f)
            assertTrue(value.intensity in 0f..1f)
            assertTrue(value.atmosphereAlpha in 0..255)
        }
    }
}
