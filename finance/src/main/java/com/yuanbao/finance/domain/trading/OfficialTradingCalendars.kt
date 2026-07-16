package com.yuanbao.finance.domain.trading

import java.time.LocalDate

/** Exchange-announced A-share closures bundled for the current release year. */
object OfficialTradingCalendars {
    fun chinaA(): ChinaTradingCalendar = ChinaTradingCalendar(
        marketClosures = buildSet {
            addRange("2026-01-01", "2026-01-03")
            addRange("2026-02-15", "2026-02-23")
            addRange("2026-04-04", "2026-04-06")
            addRange("2026-05-01", "2026-05-05")
            addRange("2026-06-19", "2026-06-21")
            addRange("2026-09-25", "2026-09-27")
            addRange("2026-10-01", "2026-10-07")
        }
    )

    private fun MutableSet<LocalDate>.addRange(first: String, last: String) {
        var date = LocalDate.parse(first)
        val end = LocalDate.parse(last)
        while (!date.isAfter(end)) {
            add(date)
            date = date.plusDays(1)
        }
    }

    const val CHINA_A_SOURCE =
        "https://www.sse.com.cn/disclosure/announcement/general/c/c_20251222_10802507.shtml"
}
