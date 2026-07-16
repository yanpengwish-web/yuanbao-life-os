package com.yuanbao.life.ui.screen.footprint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard

@Composable
fun FootprintScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val footprintRecords = records
        .filter { it.category == LifeCategory.FOOTPRINT }
        .sortedByDescending { it.occurredAt }
    if (footprintRecords.isEmpty()) {
        EmptyState("还没有新的足迹", "把散步、旅行和喜欢的地方留在这里")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(footprintRecords, key = { it.id }) { record ->
            LifeRecordCard(record, onEdit = { onEdit(record.id) }, onDelete = { onDelete(record.id) })
        }
    }
}
