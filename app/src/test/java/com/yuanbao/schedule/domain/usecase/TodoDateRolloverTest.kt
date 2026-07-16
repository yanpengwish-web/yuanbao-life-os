package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.testTodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TodoDateRolloverTest {
    private val today = LocalDate.of(2026, 7, 9)
    private val now = LocalDateTime.of(2026, 7, 9, 8, 0)

    @Test
    fun yesterdaySingleDayTodoBecomesToday() {
        val todo = testTodo(startDate = today.minusDays(1), endDate = today.minusDays(1))
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(today, rolled.startDate)
        assertEquals(today, rolled.endDate)
    }

    @Test
    fun threeDaysAgoSingleDayTodoBecomesToday() {
        val todo = testTodo(startDate = today.minusDays(3), endDate = today.minusDays(3))
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(today, rolled.startDate)
        assertEquals(today, rolled.endDate)
        assertEquals("测试待办!", rolled.title)
        assertEquals(3, rolled.rolloverDays)
    }

    @Test
    fun everySecondRolloverDayAddsOneAsciiMark() {
        val source = testTodo(startDate = today.minusDays(1), endDate = today.minusDays(1))
        val first = TodoDateRollover.roll(source, today, now)
        val secondDay = today.plusDays(1)
        val second = TodoDateRollover.roll(first, secondDay, now.plusDays(1))

        assertEquals("测试待办", first.title)
        assertEquals(1, first.rolloverDays)
        assertEquals("测试待办!", second.title)
        assertEquals(2, second.rolloverDays)
    }

    @Test
    fun overdueMultiDayTodoOnlyExtendsEndDate() {
        val start = today.minusDays(5)
        val todo = testTodo(startDate = start, endDate = today.minusDays(1))
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(start, rolled.startDate)
        assertEquals(today, rolled.endDate)
    }

    @Test
    fun completedTodoDoesNotRoll() {
        val todo = testTodo(
            startDate = today.minusDays(1),
            endDate = today.minusDays(1),
            isCompleted = true,
            completedAt = now.minusHours(1)
        )
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(todo, rolled)
    }

    @Test
    fun stillValidTodoDoesNotRoll() {
        val todo = testTodo(startDate = today.minusDays(1), endDate = today)
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(todo, rolled)
    }

    @Test
    fun expiredReminderMovesWithRollover() {
        val todo = testTodo(
            startDate = today.minusDays(1),
            endDate = today.minusDays(1),
            remindEnabled = true,
            remindAt = LocalDateTime.of(2026, 7, 8, 14, 30)
        )
        val rolled = TodoDateRollover.roll(todo, today, now)
        assertEquals(LocalDateTime.of(2026, 7, 9, 14, 30), rolled.remindAt)
        assertFalse(rolled.isCompleted)
    }
}
