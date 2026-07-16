package com.yuanbao.life.ui.screen.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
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
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard

@Composable
fun BatchScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Collection<Long>) -> Unit
) {
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var deleteConfirmationOpen by remember { mutableStateOf(false) }
    val recordIds = records.mapTo(mutableSetOf()) { it.id }
    val visibleSelection = selected.intersect(recordIds)

    LaunchedEffect(recordIds) {
        selected = selected.intersect(recordIds)
    }

    if (records.isEmpty()) {
        EmptyState("没有可批量管理的记录", "新增体重、健康、狗粮、足迹或事件记录后会出现在这里")
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    selected = if (visibleSelection.size == records.size) emptySet() else recordIds
                }
            ) {
                Icon(Icons.Outlined.SelectAll, contentDescription = "全选")
            }
            Text(
                text = "已选 " + visibleSelection.size + " 条",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )
            IconButton(
                enabled = visibleSelection.isNotEmpty(),
                onClick = { deleteConfirmationOpen = true }
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = "批量删除")
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(records, key = { it.id }) { record ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = record.id in visibleSelection,
                        onCheckedChange = { checked ->
                            selected = if (checked) visibleSelection + record.id else visibleSelection - record.id
                        }
                    )
                    LifeRecordCard(
                        record = record,
                        modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                        onEdit = { onEdit(record.id) },
                        onDelete = { onDelete(listOf(record.id)) }
                    )
                }
            }
        }
    }

    if (deleteConfirmationOpen) {
        AlertDialog(
            onDismissRequest = { deleteConfirmationOpen = false },
            title = { Text("删除所选记录？") },
            text = { Text("删除后无法恢复。") },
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
