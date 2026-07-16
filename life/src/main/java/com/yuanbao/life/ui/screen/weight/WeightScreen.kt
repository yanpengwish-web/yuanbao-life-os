package com.yuanbao.life.ui.screen.weight

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanbao.life.data.entity.LifeRecordEntity
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.component.EmptyState
import com.yuanbao.life.ui.component.LifeRecordCard
import com.yuanbao.life.ui.component.categoryHeaderColor
import com.yuanbao.life.ui.component.formatNumber
import com.yuanbao.life.util.date.lifeDateText

@Composable
fun WeightScreen(
    records: List<LifeRecordEntity>,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val weights = records
        .filter { it.category == LifeCategory.WEIGHT && it.numericValue != null }
        .sortedByDescending { it.occurredAt }
    if (weights.isEmpty()) {
        EmptyState("还没有体重记录", "点右下角加号，记下元宝今天的体重")
        return
    }
    val latest = weights.first()
    val previous = weights.drop(1).firstOrNull()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = categoryHeaderColor(LifeCategory.WEIGHT)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("最近体重", style = MaterialTheme.typography.labelLarge)
                    Text(
                        formatNumber(latest.numericValue ?: 0.0) + " kg",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    previous?.numericValue?.let { old ->
                        val diff = (latest.numericValue ?: old) - old
                        val direction = if (diff >= 0) "+" else ""
                        Text(
                            "较上次 " + direction + formatNumber(diff) + " kg · " + latest.occurredAt.lifeDateText(),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    WeightTrend(weights.reversed().takeLast(7))
                }
            }
        }
        items(weights, key = { it.id }) { record ->
            LifeRecordCard(
                record = record,
                onEdit = { onEdit(record.id) },
                onDelete = { onDelete(record.id) }
            )
        }
    }
}

@Composable
private fun WeightTrend(records: List<LifeRecordEntity>) {
    val values = records.mapNotNull { it.numericValue }
    if (values.size < 2) return
    val min = values.minOrNull() ?: return
    val max = values.maxOrNull() ?: return
    val range = (max - min).takeIf { it > 0.0 } ?: 1.0
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp)
            .padding(top = 10.dp)
    ) {
        val left = 10.dp.toPx()
        val right = size.width - 10.dp.toPx()
        val top = 10.dp.toPx()
        val bottom = size.height - 10.dp.toPx()
        val step = (right - left) / (values.size - 1)
        val points = values.mapIndexed { index, value ->
            androidx.compose.ui.geometry.Offset(
                x = left + index * step,
                y = bottom - (((value - min) / range).toFloat() * (bottom - top))
            )
        }
        points.zipWithNext().forEach { (first, second) ->
            drawLine(
                color = Color(0xFF4D7C6F),
                start = first,
                end = second,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        points.forEach {
            drawCircle(Color(0xFFFAFBF8), radius = 5.dp.toPx(), center = it)
            drawCircle(Color(0xFF4D7C6F), radius = 3.dp.toPx(), center = it)
        }
    }
}
