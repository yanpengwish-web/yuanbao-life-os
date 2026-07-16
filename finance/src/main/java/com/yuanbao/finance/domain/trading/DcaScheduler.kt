package com.yuanbao.finance.domain.trading

import com.yuanbao.finance.domain.model.DcaFrequency
import com.yuanbao.finance.domain.model.DcaPlan
import java.time.LocalDate

data class DueTradingDates(
    val dates: List<LocalDate>,
    /** True when another call is needed to continue a long catch-up window. */
    val hasMore: Boolean
)

object DcaScheduler {
    /**
     * Returns dates after [DcaPlan.lastAppliedDate], never duplicates a previously applied day,
     * and bounds each database transaction with [limit].
     */
    fun dueDates(
        plan: DcaPlan,
        throughDate: LocalDate,
        calendar: TradingDayCalendar,
        limit: Int = 366
    ): DueTradingDates {
        require(limit > 0) { "Limit must be positive" }
        if (!plan.enabled || throughDate.isBefore(plan.startDate)) {
            return DueTradingDates(emptyList(), hasMore = false)
        }

        val firstCandidate = maxOf(
            plan.startDate,
            plan.lastAppliedDate?.plusDays(1) ?: plan.startDate
        )
        val due = ArrayList<LocalDate>(minOf(limit, 32))
        var date = firstCandidate
        while (!date.isAfter(throughDate) && due.size < limit) {
            when (plan.frequency) {
                DcaFrequency.EVERY_TRADING_DAY -> if (calendar.isTradingDay(date)) due += date
            }
            date = date.plusDays(1)
        }

        var hasMore = false
        while (!date.isAfter(throughDate)) {
            if (calendar.isTradingDay(date)) {
                hasMore = true
                break
            }
            date = date.plusDays(1)
        }
        return DueTradingDates(due, hasMore)
    }
}

