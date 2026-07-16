package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoRepeatType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object TodoDateRollover {
    fun roll(todo: TodoEntity, today: LocalDate, now: LocalDateTime): TodoEntity {
        if (todo.isCompleted || todo.repeatType != TodoRepeatType.OFF || !today.isAfter(todo.endDate)) return todo

        val singleDay = todo.startDate == todo.endDate
        val newStart = if (singleDay) today else todo.startDate
        val newEnd = today
        val newReminder = nextReminder(todo, newEnd, now)
        val elapsedDays = ChronoUnit.DAYS.between(todo.endDate, today).toInt().coerceAtLeast(1)
        val totalRolloverDays = todo.rolloverDays + elapsedDays
        val addedMarks = totalRolloverDays / 2 - todo.rolloverDays / 2

        return todo.copy(
            title = todo.title + "!".repeat(addedMarks.coerceAtLeast(0)),
            startDate = newStart,
            endDate = newEnd,
            remindAt = newReminder,
            rolloverDays = totalRolloverDays,
            updatedAt = now
        )
    }

    private fun nextReminder(todo: TodoEntity, newEnd: LocalDate, now: LocalDateTime): LocalDateTime? {
        if (!todo.remindEnabled) return todo.remindAt
        val old = todo.remindAt ?: return LocalDateTime.of(newEnd, LocalTime.of(9, 0))
        if (!old.isBefore(now)) return old
        val time = old.toLocalTime().takeUnless { it == LocalTime.MIDNIGHT } ?: LocalTime.of(9, 0)
        return LocalDateTime.of(newEnd, time)
    }
}
