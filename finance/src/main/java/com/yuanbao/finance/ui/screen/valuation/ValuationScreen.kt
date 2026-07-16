package com.yuanbao.finance.ui.screen.valuation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuanbao.finance.ui.component.FinanceEmptyState
import com.yuanbao.finance.ui.component.ValuationTemperatureBar
import com.yuanbao.finance.ui.model.IndexValuationUiModel
import com.yuanbao.finance.ui.model.ValuationFilterUiModel
import com.yuanbao.finance.ui.model.ValuationOverviewUiModel
import com.yuanbao.finance.ui.theme.FinanceNegative
import com.yuanbao.finance.ui.theme.FinancePositive

@Composable
fun ValuationScreen(
    overview: ValuationOverviewUiModel?,
    filters: List<ValuationFilterUiModel>,
    selectedFilterId: String,
    indices: List<IndexValuationUiModel>,
    isRefreshing: Boolean,
    errorMessage: String?,
    onFilterSelected: (String) -> Unit,
    onRefresh: () -> Unit,
    onIndexClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isRefreshing) {
            item(key = "loading") {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "正在更新指数估值" }
                )
            }
        }
        overview?.let { model ->
            item(key = "overview") {
                OverviewCard(model = model, onRefresh = onRefresh)
            }
        }
        if (filters.isNotEmpty()) {
            item(key = "filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(filters, key = { it.id }) { filter ->
                        FilterChip(
                            selected = selectedFilterId == filter.id,
                            onClick = { onFilterSelected(filter.id) },
                            label = {
                                Text(
                                    if (filter.count == null) filter.label
                                    else "${filter.label} ${filter.count}"
                                )
                            }
                        )
                    }
                }
            }
        }
        if (!errorMessage.isNullOrBlank()) {
            item(key = "error") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        TextButton(onClick = onRefresh) { Text("重试") }
                    }
                }
            }
        }
        if (indices.isEmpty() && !isRefreshing) {
            item(key = "empty") {
                FinanceEmptyState(
                    title = "暂无估值数据",
                    body = "可稍后刷新，当前估值温度将在交易数据更新后显示。",
                    primaryActionLabel = "重新获取",
                    onPrimaryAction = onRefresh
                )
            }
        } else {
            items(indices, key = { it.id }) { index ->
                IndexValuationCard(index = index, onClick = { onIndexClick(index.id) })
            }
        }
        item(key = "disclaimer") {
            Text(
                text = "估值温度由当前 PE/PB 映射至已说明的校准区间，不等同历史百分位，也不是买卖信号。",
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OverviewCard(
    model: ValuationOverviewUiModel,
    onRefresh: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "今日估值温度",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${model.marketStatusText} · ${model.updatedAtText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f)
                    )
                }
                TextButton(onClick = onRefresh) { Text("更新") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverviewMetric("低估", model.lowCount, Modifier.weight(1f))
                OverviewMetric("适中", model.fairCount, Modifier.weight(1f))
                OverviewMetric("偏高", model.highCount, Modifier.weight(1f))
            }
            Text(
                text = model.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f)
            )
        }
    }
}

@Composable
private fun OverviewMetric(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), MaterialTheme.shapes.small)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun IndexValuationCard(index: IndexValuationUiModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${index.name}，估值温度区间位置 ${index.positionPercent.coerceIn(0, 100)}%，${index.level.label}"
            }
            .clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = index.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${index.code} · ${index.marketLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = index.dailyChangeText,
                    color = if (index.isDailyChangePositive) FinancePositive else FinanceNegative,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            ValuationTemperatureBar(positionPercent = index.positionPercent, level = index.level)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PE ${index.peText}", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(16.dp))
                Text("PB ${index.pbText}", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                Text(
                    text = index.updatedAtText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (index.explanation.isNotBlank()) {
                Text(
                    text = index.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
