package com.yuanbao.schedule.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TodoDateSelectionTest {
    private val today = LocalDate.of(2026, 7, 12)

    @Test
    fun firstClickAlwaysReplacesDefaultWithSingleDay() {
        val clicked = today.plusDays(5)
        val result = TodoDateSelection.select(
            TodoDateSelectionState(today, today, 0),
            clicked,
            singleDayOnly = false
        )

        assertEquals(clicked, result.start)
        assertEquals(clicked, result.end)
        assertEquals(1, result.clickCount)
    }

    @Test
    fun secondClickCreatesOrderedRange() {
        val first = today.plusDays(5)
        val second = today.plusDays(2)
        val result = TodoDateSelection.select(
            TodoDateSelectionState(first, first, 1),
            second,
            singleDayOnly = false
        )

        assertEquals(second, result.start)
        assertEquals(first, result.end)
        assertEquals(2, result.clickCount)
    }

    @Test
    fun thirdClickStartsNewSingleDaySelection() {
        val clicked = today.plusDays(9)
        val result = TodoDateSelection.select(
            TodoDateSelectionState(today, today.plusDays(4), 2),
            clicked,
            singleDayOnly = false
        )

        assertEquals(clicked, result.start)
        assertEquals(clicked, result.end)
        assertEquals(1, result.clickCount)
    }
}
