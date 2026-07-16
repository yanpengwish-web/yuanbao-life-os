package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoRepeatType
import java.time.LocalDate
import java.time.LocalDateTime

object TodoRecurrence {
    fun occursOn(todo: TodoEntity, date: LocalDate): Boolean {
        if (date.isBefore(todo.startDate)) return false
        return when (todo.repeatType) {
            TodoRepeatType.OFF -> !date.isAfter(todo.endDate)
            TodoRepeatType.DAILY -> true
            TodoRepeatType.WORKDAYS_CHINA -> ChinaWorkdayCalendar.isWorkday(date)
            TodoRepeatType.WEEKLY -> date.dayOfWeek.value in todo.repeatWeekdaySet()
            TodoRepeatType.MONTHLY -> date.dayOfMonth == (todo.repeatDayOfMonth ?: todo.startDate.dayOfMonth)
            TodoRepeatType.YEARLY -> {
                date.monthValue == (todo.repeatMonth ?: todo.startDate.monthValue) &&
                    date.dayOfMonth == (todo.repeatMonthDay ?: todo.startDate.dayOfMonth)
            }
        }
    }

    fun nextOccurrenceAfter(todo: TodoEntity, date: LocalDate): LocalDate? {
        if (todo.repeatType == TodoRepeatType.OFF) return null
        var candidate = date.plusDays(1)
        repeat(366 * 10) {
            if (occursOn(todo, candidate)) return candidate
            candidate = candidate.plusDays(1)
        }
        return null
    }

    fun nextReminderAt(todo: TodoEntity, now: LocalDateTime): LocalDateTime? {
        val configured = todo.remindAt ?: return null
        if (!todo.remindEnabled || todo.isCompleted) return null
        if (todo.repeatType == TodoRepeatType.OFF) return configured.takeIf { it.isAfter(now) }

        var date = maxOf(todo.startDate, now.toLocalDate())
        if (date == now.toLocalDate() && !configured.toLocalTime().atDate(date).isAfter(now)) {
            date = date.plusDays(1)
        }
        repeat(366 * 10) {
            if (occursOn(todo, date)) return configured.toLocalTime().atDate(date)
            date = date.plusDays(1)
        }
        return null
    }
}

fun TodoEntity.repeatWeekdaySet(): Set<Int> {
    return repeatDays.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
}

fun Set<Int>.asRepeatDays(): String = sorted().joinToString(",")
