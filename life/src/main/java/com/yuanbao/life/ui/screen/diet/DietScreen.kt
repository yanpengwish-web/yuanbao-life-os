package com.yuanbao.life.ui.screen.diet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard
import com.yuanbao.life.ui.component.categoryHeaderColor

@Composable
fun DietScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val dietRecords = records
        .filter { it.category == LifeCategory.DIET }
        .sortedByDescending { it.occurredAt }
    if (dietRecords.isEmpty()) {
        EmptyState("还没有狗粮记录", "记下狗粮名称、分量和备注，找到最适合元宝的口粮")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = categoryHeaderColor(LifeCategory.DIET)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("狗粮记录", fontWeight = FontWeight.SemiBold)
                    Text(
                        "已记录 " + dietRecords.size + " 次",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(dietRecords, key = { it.id }) { record ->
            LifeRecordCard(record, onEdit = { onEdit(record.id) }, onDelete = { onDelete(record.id) })
        }
    }
}
