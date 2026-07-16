package com.yuanbao.schedule.ui.screen.quadrant

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.domain.model.TodoQuadrant
import com.yuanbao.schedule.ui.component.EmptyState
import com.yuanbao.schedule.ui.component.alternatingTodoColor
import com.yuanbao.schedule.ui.component.todoColor

@Composable
fun QuadrantScreen(
    activeTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit
) {
    if (activeTodos.isEmpty()) {
        EmptyState("四象限是空的", "新建待办后会自动按程度归入这里")
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuadrantCard(TodoQuadrant.URGENT, activeTodos, onEdit, onComplete, Modifier.weight(1f))
            QuadrantCard(TodoQuadrant.IMPORTANT, activeTodos, onEdit, onComplete, Modifier.weight(1f))
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuadrantCard(TodoQuadrant.SLOW, activeTodos, onEdit, onComplete, Modifier.weight(1f))
            QuadrantCard(TodoQuadrant.LIGHT, activeTodos, onEdit, onComplete, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: TodoQuadrant,
    activeTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val todos = activeTodos.filter { it.quadrant == quadrant }
    Card(
        modifier = modifier.fillMaxSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.small
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(todoColor(quadrant, 3))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(quadrant.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            if (todos.isEmpty()) {
                Text(
                    "暂无",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(todos, key = { _, todo -> todo.id }) { index, todo ->
                        QuadrantTodoCard(
                            todo = todo,
                            colorIndex = index,
                            onEdit = { onEdit(todo.id) },
                            onComplete = { onComplete(todo.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuadrantTodoCard(
    todo: TodoEntity,
    colorIndex: Int,
    onEdit: () -> Unit,
    onComplete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .combinedClickable(onClick = onEdit, onLongClick = onComplete),
        colors = CardDefaults.cardColors(containerColor = alternatingTodoColor(todo.quadrant, colorIndex)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = todo.title,
                modifier = Modifier.weight(1f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            if (todo.remindEnabled) {
                Icon(
                    Icons.Outlined.Alarm,
                    contentDescription = "已设置提醒",
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
