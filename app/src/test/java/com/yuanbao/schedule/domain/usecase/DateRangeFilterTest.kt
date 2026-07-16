package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.testTodo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateRangeFilterTest {
    @Test
    fun dateInsideRangeIsVisible() {
        val todo = testTodo(
            startDate = LocalDate.of(2026, 7, 7),
            endDate = LocalDate.of(2026, 7, 9)
        )
        assertTrue(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 7, 8)))
    }

    @Test
    fun dateOutsideRangeIsHidden() {
        val todo = testTodo(
            startDate = LocalDate.of(2026, 7, 7),
            endDate = LocalDate.of(2026, 7, 9)
        )
        assertFalse(DateRangeFilter.isVisibleOn(todo, LocalDate.of(2026, 7, 10)))
    }

    @Test
    fun completedTodoIsHiddenFromActiveFilters() {
        val todo = testTodo(isCompleted = true)
        assertFalse(DateRangeFilter.isVisibleOn(todo, todo.startDate))
    }
}
