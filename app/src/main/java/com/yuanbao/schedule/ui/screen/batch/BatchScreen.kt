package com.yuanbao.schedule.ui.screen.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yuanbao.schedule.data.entity.TodoEntity
import com.yuanbao.schedule.ui.component.EmptyState
import com.yuanbao.schedule.ui.component.TodoItemCard

@Composable
fun BatchScreen(
    activeTodos: List<TodoEntity>,
    onEdit: (Long) -> Unit,
    onComplete: (Collection<Long>) -> Unit,
    onDelete: (Collection<Long>) -> Unit
) {
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var deleteConfirmationOpen by remember { mutableStateOf(false) }
    val activeIds = activeTodos.mapTo(mutableSetOf()) { it.id }
    val visibleSelection = selected.intersect(activeIds)

    LaunchedEffect(activeIds) {
        selected = selected.intersect(activeIds)
    }

    if (activeTodos.isEmpty()) {
        EmptyState("没有可批量处理的待办", "日视图、周视图和月视图中的待办会出现在这里")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    selected = if (visibleSelection.size == activeTodos.size) emptySet() else activeIds
                }
            ) {
                Icon(Icons.Outlined.SelectAll, contentDescription = "全选")
            }
            Text(
                text = "已选 " + visibleSelection.size + " 项",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )
            IconButton(
                enabled = visibleSelection.isNotEmpty(),
                onClick = {
                    onComplete(visibleSelection)
                    selected = emptySet()
                }
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = "批量完成")
            }
            IconButton(
                enabled = visibleSelection.isNotEmpty(),
                onClick = { deleteConfirmationOpen = true }
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = "批量删除")
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(activeTodos, key = { it.id }) { todo ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = todo.id in visibleSelection,
                        onCheckedChange = { checked ->
                            selected = if (checked) visibleSelection + todo.id else visibleSelection - todo.id
                        }
                    )
                    TodoItemCard(
                        todo = todo,
                        modifier = Modifier.weight(1f),
                        onEdit = { onEdit(todo.id) },
                        onDelete = { onComplete(listOf(todo.id)) }
                    )
                }
            }
        }
    }

    if (deleteConfirmationOpen) {
        AlertDialog(
            onDismissRequest = { deleteConfirmationOpen = false },
            title = { Text("删除所选待办？") },
            text = { Text("删除后无法从已完成列表恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(visibleSelection)
                    selected = emptySet()
                    deleteConfirmationOpen = false
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmationOpen = false }) { Text("取消") }
            }
        )
    }
}
