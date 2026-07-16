package com.yuanbao.schedule.domain.usecase

import java.time.LocalDate

data class TodoDateSelectionState(
    val start: LocalDate,
    val end: LocalDate,
    val clickCount: Int
)

object TodoDateSelection {
    fun select(
        current: TodoDateSelectionState,
        clicked: LocalDate,
        singleDayOnly: Boolean
    ): TodoDateSelectionState {
        if (singleDayOnly || current.clickCount == 0 || current.clickCount >= 2) {
            return TodoDateSelectionState(clicked, clicked, 1)
        }
        return if (clicked.isBefore(current.start)) {
            TodoDateSelectionState(clicked, current.start, 2)
        } else {
            TodoDateSelectionState(current.start, clicked, 2)
        }
    }
}
