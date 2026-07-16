package com.yuanbao.schedule.ui.screen.completed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.ui.component.EmptyState
import com.yuanbao.schedule.ui.component.TodoItemCard
import com.yuanbao.schedule.util.date.fullText
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun CompletedScreen(
    completedTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    if (completedTodos.isEmpty()) {
        EmptyState("还没有完成项", "在其他页面长按选择完成后，会汇总到这里")
        return
    }
    val grouped = remember(completedTodos) {
        completedTodos.groupBy { it.completedAt?.toLocalDate() ?: LocalDate.MIN }
            .toSortedMap(compareByDescending { it })
            .toList()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val indexByDate = remember(grouped) {
        var index = 0
        grouped.associate { (date, todos) ->
            val start = index
            index += 1 + todos.size
            date to start
        }
    }

    Row(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(16.dp)
        ) {
            grouped.forEach { (date, todos) ->
                item(key = "header_$date") {
                    Text(
                        text = if (date == LocalDate.MIN) "未记录完成时间" else date.fullText(),
                        modifier = Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(todos, key = { it.id }) { todo ->
                    TodoItemCard(
                        todo = todo,
                        completedMode = true,
                        onEdit = { onEdit(todo.id) },
                        onDelete = { onDelete(todo.id) }
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .padding(end = 8.dp, top = 16.dp)
                .fillMaxWidth(0.24f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            grouped.forEach { (date, _) ->
                TextButton(
                    onClick = {
                        scope.launch { listState.animateScrollToItem(indexByDate[date] ?: 0) }
                    }
                ) {
                    Text(if (date == LocalDate.MIN) "未知" else "${date.monthValue}/${date.dayOfMonth}")
                }
            }
        }
    }
}
