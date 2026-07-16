package com.yuanbao.schedule.calendar

import java.time.LocalDateTime
import java.time.LocalDate
import java.time.LocalTime

enum class CalendarEventKind(val label: String) {
    SCHEDULE("日程"),
    BIRTHDAY("生日"),
    ANNIVERSARY("纪念日"),
    COUNTDOWN("倒数日")
}

data class CalendarEvent(
    val id: Long,
    val title: String,
    val begin: LocalDateTime,
    val end: LocalDateTime,
    val description: String? = null,
    val calendarName: String? = null,
    val allDay: Boolean = false,
    val kind: CalendarEventKind = CalendarEventKind.SCHEDULE
) {
    fun occursOn(date: LocalDate): Boolean {
        val finalDate = if (end.isAfter(begin) && end.toLocalTime() == LocalTime.MIDNIGHT) {
            end.minusNanos(1).toLocalDate()
        } else {
            end.toLocalDate()
        }
        return !date.isBefore(begin.toLocalDate()) && !date.isAfter(finalDate)
    }
}

fun CalendarEvent.todoDisplayTitle(): String {
    val normalized = title.replace('・', '·').trim()
    var subject = normalized.substringAfter('·', normalized).trim(' ', '·', '：', ':', '-', '—')
    if (kind == CalendarEventKind.SCHEDULE) {
        return subject.removePrefix(CalendarEventKind.SCHEDULE.label)
            .trim(' ', '·', '：', ':', '-', '—')
            .ifBlank { title }
    }

    val removable = when (kind) {
        CalendarEventKind.BIRTHDAY -> listOf("的农历生日", "农历生日", "的生日", "生日")
        CalendarEventKind.ANNIVERSARY -> listOf("的纪念日", "纪念日", "纪念")
        CalendarEventKind.COUNTDOWN -> listOf("的倒数日", "倒数日", "倒计时")
        CalendarEventKind.SCHEDULE -> emptyList()
    }
    removable.forEach { suffix -> subject = subject.replace(suffix, "") }
    subject = subject.removePrefix(kind.label).trim(' ', '·', '：', ':', '-', '—', '的')
    val prefix = subject.take(2)
    return if (prefix.isBlank()) kind.label else prefix + kind.label
}
