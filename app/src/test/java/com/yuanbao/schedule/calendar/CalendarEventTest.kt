package com.yuanbao.schedule.calendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class CalendarEventTest {
    @Test
    fun allDayExclusiveMidnightEndDoesNotLeakIntoNextDay() {
        val event = CalendarEvent(
            id = 1,
            title = "生日",
            begin = LocalDateTime.of(2026, 7, 11, 0, 0),
            end = LocalDateTime.of(2026, 7, 12, 0, 0),
            allDay = true,
            kind = CalendarEventKind.BIRTHDAY
        )

        assertTrue(event.occursOn(LocalDate.of(2026, 7, 11)))
        assertFalse(event.occursOn(LocalDate.of(2026, 7, 12)))
    }

    @Test
    fun multiDayCalendarEventAppearsOnEveryCoveredDate() {
        val event = CalendarEvent(
            id = 2,
            title = "旅行",
            begin = LocalDateTime.of(2026, 7, 11, 9, 0),
            end = LocalDateTime.of(2026, 7, 13, 18, 0)
        )

        assertTrue(event.occursOn(LocalDate.of(2026, 7, 11)))
        assertTrue(event.occursOn(LocalDate.of(2026, 7, 12)))
        assertTrue(event.occursOn(LocalDate.of(2026, 7, 13)))
        assertFalse(event.occursOn(LocalDate.of(2026, 7, 14)))
    }

    @Test
    fun birthdayTitleBecomesUrgentTodoStyleName() {
        val event = CalendarEvent(
            id = 3,
            title = "生日·老婆的农历生日",
            begin = LocalDateTime.of(2026, 7, 12, 0, 0),
            end = LocalDateTime.of(2026, 7, 13, 0, 0),
            allDay = true,
            kind = CalendarEventKind.BIRTHDAY
        )

        assertEquals("老婆生日", event.todoDisplayTitle())
    }
}
