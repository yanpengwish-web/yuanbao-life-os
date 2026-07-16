package com.yuanbao.schedule.ui.screen.day

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.usecase.DateRangeFilter
import com.yuanbao.schedule.ui.component.EmptyState
import com.yuanbao.schedule.ui.component.TodoItemCard
import java.time.LocalDate

@Composable
fun DayScreen(
    activeTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    val today = remember { LocalDate.now() }
    val todos = activeTodos.filter { DateRangeFilter.isVisibleOn(it, today) }
    if (todos.isEmpty()) {
        EmptyState("今天很清爽", "没有需要今天处理的待办")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        items(todos, key = { it.id }) { todo ->
            TodoItemCard(
                todo = todo,
                onEdit = { onEdit(todo.id) },
                onDelete = { onComplete(todo.id) }
            )
        }
    }
}
