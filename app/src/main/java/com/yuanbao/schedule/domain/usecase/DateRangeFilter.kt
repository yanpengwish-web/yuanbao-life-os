package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoRepeatType
import java.time.LocalDate

object DateRangeFilter {
    fun isVisibleOn(todo: TodoEntity, date: LocalDate): Boolean {
        if (todo.isCompleted || date.isBefore(todo.startDate)) return false
        return if (todo.repeatType == TodoRepeatType.OFF) {
            !date.isAfter(todo.endDate)
        } else {
            TodoRecurrence.occursOn(todo, date)
        }
    }
}
