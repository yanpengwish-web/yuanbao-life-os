package com.yuanbao.finance.domain.trading

import java.time.DayOfWeek
import java.time.LocalDate

fun interface TradingDayCalendar {
    fun isTradingDay(date: LocalDate): Boolean
}

/**
 * China A-share exchanges do not follow government weekend make-up workdays.
 * Official exchange closure dates should be supplied by the data layer and versioned yearly.
 */
class ChinaTradingCalendar(
    marketClosures: Set<LocalDate>,
    exceptionalOpenDays: Set<LocalDate> = emptySet()
) : TradingDayCalendar {
    private val closures = marketClosures.toSet()
    private val openDays = exceptionalOpenDays.toSet()

    init {
        require(closures.intersect(openDays).isEmpty()) {
            "A date cannot be both closed and explicitly open"
        }
    }

    override fun isTradingDay(date: LocalDate): Boolean {
        if (date in openDays) return true
        if (date in closures) return false
        return date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
    }

    fun nextTradingDay(after: LocalDate): LocalDate {
        var candidate = after.plusDays(1)
        while (!isTradingDay(candidate)) candidate = candidate.plusDays(1)
        return candidate
    }

    fun previousTradingDay(before: LocalDate): LocalDate {
        var candidate = before.minusDays(1)
        while (!isTradingDay(candidate)) candidate = candidate.minusDays(1)
        return candidate
    }

    fun tradingDaysBetween(startInclusive: LocalDate, endInclusive: LocalDate): List<LocalDate> {
        if (endInclusive.isBefore(startInclusive)) return emptyList()
        return buildList {
            var date = startInclusive
            while (!date.isAfter(endInclusive)) {
                if (isTradingDay(date)) add(date)
                date = date.plusDays(1)
            }
        }
    }

    companion object {
        /** Explicitly named fallback for previews/tests; production should supply official closures. */
        fun weekdaysOnly(): ChinaTradingCalendar = ChinaTradingCalendar(emptySet())
    }
}

