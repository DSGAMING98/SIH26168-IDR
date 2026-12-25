package org.sih26168.idrlogger.map

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

data class DaylightLighting(
    val azimuthDeg: Double,
    val elevationDeg: Double,
    val mapLibrePolarDeg: Float,
    val intensity: Float,
    val lightColor: String,
    val buildingColor: String,
    val atmosphereColor: Int,
    val atmosphereAlpha: Int,
    val periodLabel: String,
)

/** Deterministic NOAA-style solar preview. It changes presentation only, never navigation state. */
object DaylightCycle {
    fun lighting(
        latitudeDeg: Double,
        longitudeDeg: Double,
        dayOfYear: Int,
        minuteOfDay: Int,
        utcOffsetMinutes: Int,
    ): DaylightLighting {
        val minute = minuteOfDay.coerceIn(0, 1439)
        val day = dayOfYear.coerceIn(1, 366)
        val gamma = 2.0 * PI / 365.0 * (day - 1 + (minute / 60.0 - 12.0) / 24.0)
        val equationOfTime = 229.18 * (0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
            0.014615 * cos(2.0 * gamma) - 0.040849 * sin(2.0 * gamma))
        val declination = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) + 0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) + 0.00148 * sin(3.0 * gamma)
        val trueSolarMinutes = (minute + equationOfTime + 4.0 * longitudeDeg - utcOffsetMinutes)
            .mod(1440.0)
        val hourAngle = Math.toRadians(trueSolarMinutes / 4.0 - 180.0)
        val latitude = Math.toRadians(latitudeDeg.coerceIn(-89.9, 89.9))
        val cosZenith = (sin(latitude) * sin(declination) +
            cos(latitude) * cos(declination) * cos(hourAngle)).coerceIn(-1.0, 1.0)
        val elevation = 90.0 - Math.toDegrees(acos(cosZenith))
        val azimuth = (Math.toDegrees(asin(
            (-sin(hourAngle) * cos(declination) / sin(acos(cosZenith)).coerceAtLeast(1e-6))
                .coerceIn(-1.0, 1.0),
        )) + if (trueSolarMinutes > 720.0) 180.0 else 0.0).mod(360.0)
        return palette(azimuth, elevation)
    }

    private fun palette(azimuth: Double, elevation: Double): DaylightLighting = when {
        elevation < -6.0 -> DaylightLighting(azimuth, elevation, 100f, 0.18f, "#88A3C7", "#8190A5", 0xFF071426.toInt(), 116, "NIGHT")
        elevation < 2.0 -> DaylightLighting(azimuth, elevation, 88f, 0.42f, "#FFB36B", "#C8A48B", 0xFF40203C.toInt(), 58, "DAWN / DUSK")
        elevation < 15.0 -> DaylightLighting(azimuth, elevation, (90.0 - elevation).toFloat(), 0.68f, "#FFD19A", "#D7B89B", 0xFFFFB066.toInt(), 26, "GOLDEN HOUR")
        else -> DaylightLighting(azimuth, elevation, (90.0 - elevation).coerceIn(18.0, 74.0).toFloat(), 0.86f, "#FFF4D6", "#CAD4DC", 0xFFFFF2D2.toInt(), 8, "DAYLIGHT")
    }
}
