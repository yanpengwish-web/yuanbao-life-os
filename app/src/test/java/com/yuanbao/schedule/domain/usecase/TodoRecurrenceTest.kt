package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.testTodo
import com.yuanbao.schedule.domain.model.TodoRepeatType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodoRecurrenceTest {
    @Test
    fun dailyTodoAppearsAfterItsStartDate() {
        val todo = testTodo(
            startDate = LocalDate.of(2026, 7, 1),
            endDate = LocalDate.of(2026, 7, 1)
        ).copy(repeatType = TodoRepeatType.DAILY)

        assertTrue(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 7, 10)))
    }

    @Test
    fun weeklyTodoUsesSelectedWeekdays() {
        val todo = testTodo(
            startDate = LocalDate.of(2026, 7, 1),
            endDate = LocalDate.of(2026, 7, 1)
        ).copy(
            repeatType = TodoRepeatType.WEEKLY,
            repeatDays = "1,3,5"
        )

        assertTrue(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 7, 6)))
        assertFalse(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 7, 7)))
    }

    @Test
    fun chinaWorkdayIncludesMakeupDaysAndExcludesHolidays() {
        val todo = testTodo(
            startDate = LocalDate.of(2026, 2, 1),
            endDate = LocalDate.of(2026, 2, 1)
        ).copy(repeatType = TodoRepeatType.WORKDAYS_CHINA)

        assertTrue(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 2, 14)))
        assertFalse(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 2, 16)))
        assertFalse(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 2, 8)))
    }

    @Test
    fun yearlyTodoAllowsLeapDayInLeapYears() {
        val todo = testTodo(
            startDate = LocalDate.of(2024, 2, 29),
            endDate = LocalDate.of(2024, 2, 29)
        ).copy(
            repeatType = TodoRepeatType.YEARLY,
            repeatMonth = 2,
            repeatMonthDay = 29
        )

        assertTrue(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2028, 2, 29)))
        assertFalse(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2027, 2, 28)))
    }
}
