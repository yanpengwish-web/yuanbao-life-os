package com.yuanbao.schedule

import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import java.time.LocalDate
import java.time.LocalDateTime

fun testTodo(
    id: Long = 1,
    title: String = "测试待办",
    startDate: LocalDate = LocalDate.of(2026, 7, 9),
    endDate: LocalDate = startDate,
    remindEnabled: Boolean = false,
    remindAt: LocalDateTime? = null,
    isCompleted: Boolean = false,
    completedAt: LocalDateTime? = null
): TodoEntity {
    val now = LocalDateTime.of(2026, 7, 9, 8, 0)
    return TodoEntity(
        id = id,
        title = title,
        description = "备注",
        quadrant = TodoQuadrant.IMPORTANT,
        startDate = startDate,
        endDate = endDate,
        remindEnabled = remindEnabled,
        remindAt = remindAt,
        isCompleted = isCompleted,
        completedAt = completedAt,
        createdAt = now,
        updatedAt = now,
        colorIndex = 2
    )
}
