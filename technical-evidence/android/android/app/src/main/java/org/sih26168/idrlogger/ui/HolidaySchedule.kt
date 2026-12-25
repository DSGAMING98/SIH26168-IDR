package org.sih26168.idrlogger.ui

import java.util.Calendar

/** All dates are evaluated in the device's current local time zone. */
internal object HolidaySchedule {
    fun isChristmas(now: Calendar): Boolean =
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) == 25

    fun isCountdownWeek(now: Calendar): Boolean =
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) >= 25

    fun nextNewYear(now: Calendar): Calendar = (now.clone() as Calendar).apply {
        clear()
        set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1)
    }
}
