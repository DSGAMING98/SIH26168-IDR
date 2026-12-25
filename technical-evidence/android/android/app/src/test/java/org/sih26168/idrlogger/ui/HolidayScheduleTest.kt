package org.sih26168.idrlogger.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.util.Calendar
import java.util.TimeZone

class HolidayScheduleTest {
    private fun local(timeZone: String, instant: String): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone(timeZone)).apply {
            timeInMillis = Instant.parse(instant).toEpochMilli()
        }

    @Test fun christmasStartsAtEachRegionsOwnMidnight() {
        val instant = "2026-12-24T12:30:00Z"
        assertTrue(HolidaySchedule.isChristmas(local("Pacific/Auckland", instant)))
        assertFalse(HolidaySchedule.isChristmas(local("Asia/Kolkata", instant)))
        assertFalse(HolidaySchedule.isChristmas(local("America/New_York", instant)))
    }

    @Test fun countdownEndsAtEachRegionsOwnNewYear() {
        val instant = "2026-12-31T12:00:00Z"
        assertFalse(HolidaySchedule.isCountdownWeek(local("Pacific/Auckland", instant)))
        assertTrue(HolidaySchedule.isCountdownWeek(local("Asia/Kolkata", instant)))
        assertTrue(HolidaySchedule.isCountdownWeek(local("America/New_York", instant)))
        val india = local("Asia/Kolkata", instant)
        assertTrue(HolidaySchedule.nextNewYear(india).timeInMillis > india.timeInMillis)
    }

    @Test fun launchSceneChangesAtLocalMidnight() {
        val instant = "2026-12-31T12:00:00Z"
        assertEquals(HolidaySchedule.Scene.NEW_YEAR, HolidaySchedule.scene(local("Pacific/Auckland", instant)))
        assertEquals(HolidaySchedule.Scene.NEW_YEAR_EVE, HolidaySchedule.scene(local("Asia/Kolkata", instant)))
        assertEquals(HolidaySchedule.Scene.NEW_YEAR_EVE, HolidaySchedule.scene(local("America/New_York", instant)))
        assertEquals(null, HolidaySchedule.scene(local("Asia/Kolkata", "2027-01-02T00:00:00Z")))
    }
}
