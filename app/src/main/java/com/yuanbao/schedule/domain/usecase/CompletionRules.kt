package com.yuanbao.schedule.domain.usecase

import com.yuanbao.schedule.data.entity.TodoEntity
import java.time.LocalDateTime

object CompletionRules {
    fun complete(todo: TodoEntity, completedAt: LocalDateTime): TodoEntity {
        return todo.copy(
            isCompleted = true,
            completedAt = completedAt,
            updatedAt = completedAt
        )
    }
}
