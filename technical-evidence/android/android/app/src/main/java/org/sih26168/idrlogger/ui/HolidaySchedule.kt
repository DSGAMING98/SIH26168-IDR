package org.sih26168.idrlogger.ui

import java.util.Calendar

/** All dates are evaluated in the device's current local time zone. */
internal object HolidaySchedule {
    enum class Scene { CHRISTMAS, NEW_YEAR_EVE, NEW_YEAR }

    fun scene(now: Calendar): Scene? = when {
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) in 25..30 -> Scene.CHRISTMAS
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) == 31 -> Scene.NEW_YEAR_EVE
        now.get(Calendar.MONTH) == Calendar.JANUARY && now.get(Calendar.DAY_OF_MONTH) == 1 -> Scene.NEW_YEAR
        else -> null
    }

    fun isChristmas(now: Calendar): Boolean =
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) == 25

    fun isCountdownWeek(now: Calendar): Boolean =
        now.get(Calendar.MONTH) == Calendar.DECEMBER && now.get(Calendar.DAY_OF_MONTH) >= 25

    fun nextNewYear(now: Calendar): Calendar = (now.clone() as Calendar).apply {
        clear()
        set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1)
    }
}
