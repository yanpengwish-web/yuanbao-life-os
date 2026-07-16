package com.yuanbao.life.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.util.date.lifeDateTimeText

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LifeRecordCard(
    record: LifeRecordEntity,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onEdit, onLongClick = { menuOpen = true }),
        colors = CardDefaults.cardColors(containerColor = categoryColor(record.category)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.small
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row {
                Text(
                    text = record.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = recordBadge(record),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            record.details?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = recordSecondaryText(record),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("修改") },
                onClick = {
                    menuOpen = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("删除") },
                onClick = {
                    menuOpen = false
                    onDelete()
                }
            )
        }
    }
}

fun recordBadge(record: LifeRecordEntity): String {
    return when (record.category) {
        LifeCategory.WEIGHT -> record.numericValue?.let { formatNumber(it) + (record.numericUnit ?: "kg") }.orEmpty()
        LifeCategory.HEALTH -> record.healthAction?.label.orEmpty()
        LifeCategory.DIET -> record.numericValue?.let { formatNumber(it) + (record.numericUnit ?: "g") } ?: "狗粮"
        LifeCategory.FOOTPRINT -> "足迹"
        LifeCategory.EVENT -> "事件"
    }
}

fun recordSecondaryText(record: LifeRecordEntity): String {
    val prefix = when (record.category) {
        LifeCategory.DIET -> null
        LifeCategory.FOOTPRINT -> record.place
        else -> null
    }
    return listOfNotNull(prefix?.takeIf { it.isNotBlank() }, record.occurredAt.lifeDateTimeText()).joinToString(" · ")
}

fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
}
