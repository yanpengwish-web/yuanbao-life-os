package com.yuanbao.life.ui.screen.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.HealthAction
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard
import com.yuanbao.life.ui.component.categoryHeaderColor
import com.yuanbao.life.util.date.lifeDateText

@Composable
fun HealthScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val healthRecords = records
        .filter { it.category == LifeCategory.HEALTH }
        .sortedByDescending { it.occurredAt }
    if (healthRecords.isEmpty()) {
        EmptyState("健康本还没开始", "记录内驱、外驱、疫苗和刷牙，让每次照护都有迹可循")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { HealthSummary(healthRecords) }
        items(healthRecords, key = { it.id }) { record ->
            LifeRecordCard(
                record = record,
                onEdit = { onEdit(record.id) },
                onDelete = { onDelete(record.id) }
            )
        }
    }
}

@Composable
private fun HealthSummary(records: List<LifeRecordEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("最近照护", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        HealthAction.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { action ->
                    val latest = records.firstOrNull { it.healthAction == action }
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp),
                        colors = CardDefaults.cardColors(containerColor = categoryHeaderColor(LifeCategory.HEALTH)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                action.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                latest?.occurredAt?.lifeDateText() ?: "尚未记录",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
