package com.yuanbao.schedule.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Offline mainland-China workday exceptions. 2026 dates follow the State Council schedule;
 * years without an announced table fall back to the normal Monday-to-Friday pattern.
 */
object ChinaWorkdayCalendar {
    private val holidays2026 = dates(
        "2026-01-01", "2026-01-02", "2026-01-03",
        "2026-02-15", "2026-02-16", "2026-02-17", "2026-02-18", "2026-02-19",
        "2026-02-20", "2026-02-21", "2026-02-22", "2026-02-23",
        "2026-04-04", "2026-04-05", "2026-04-06",
        "2026-05-01", "2026-05-02", "2026-05-03", "2026-05-04", "2026-05-05",
        "2026-06-19", "2026-06-20", "2026-06-21",
        "2026-09-25", "2026-09-26", "2026-09-27",
        "2026-10-01", "2026-10-02", "2026-10-03", "2026-10-04", "2026-10-05",
        "2026-10-06", "2026-10-07"
    )

    private val makeupWorkdays2026 = dates(
        "2026-01-04",
        "2026-02-14", "2026-02-28",
        "2026-05-09",
        "2026-09-20", "2026-10-10"
    )

    fun isWorkday(date: LocalDate): Boolean {
        if (date in makeupWorkdays2026) return true
        if (date in holidays2026) return false
        return date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
    }

    private fun dates(vararg values: String): Set<LocalDate> = values.map(LocalDate::parse).toSet()
}
