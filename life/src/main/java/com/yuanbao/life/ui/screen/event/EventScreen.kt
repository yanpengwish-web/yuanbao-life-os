package com.yuanbao.life.ui.screen.event

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard
import com.yuanbao.life.ui.component.categoryHeaderColor
import com.yuanbao.life.util.date.lifeDateText

@Composable
fun EventScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val events = records
        .filter { it.category == LifeCategory.EVENT }
        .sortedByDescending { it.occurredAt }
    if (events.isEmpty()) {
        EmptyState("故事还没有开场", "生日、第一次、成长瞬间，都可以记在这里")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(events, key = { it.id }) { event ->
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier.padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(10.dp)
                            .background(categoryHeaderColor(LifeCategory.EVENT), MaterialTheme.shapes.extraSmall)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(62.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        event.occurredAt.lifeDateText(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LifeRecordCard(
                        record = event,
                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                        onEdit = { onEdit(event.id) },
                        onDelete = { onDelete(event.id) }
                    )
                }
            }
        }
    }
}
