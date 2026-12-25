package org.sih26168.idrlogger.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
}
