package com.yuanbao.finance.ui.screen.portfolio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.yuanbao.finance.ui.component.AllocationDonut
import com.yuanbao.finance.ui.component.FinanceEmptyState
import com.yuanbao.finance.ui.component.RiskScoreCard
import com.yuanbao.finance.ui.component.allocationColor
import com.yuanbao.finance.ui.model.AllocationSliceUiModel
import com.yuanbao.finance.ui.model.HoldingUiModel
import com.yuanbao.finance.ui.model.PortfolioSummaryUiModel
import com.yuanbao.finance.ui.model.RiskScoreUiModel
import com.yuanbao.finance.ui.theme.FinanceNegative
import com.yuanbao.finance.ui.theme.FinancePositive

@Composable
fun PortfolioScreen(
    summary: PortfolioSummaryUiModel?,
    holdings: List<HoldingUiModel>,
    allocation: List<AllocationSliceUiModel>,
    riskScore: RiskScoreUiModel?,
    isImporting: Boolean,
    importMessage: String?,
    onScreenshotImport: () -> Unit,
    onManualAdd: () -> Unit,
    onLoadDemo: () -> Unit,
    onHoldingClick: (String) -> Unit,
    onDcaEdit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isImporting) {
            item(key = "importing") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "正在识别持仓截图" }
                    )
                    Text(
                        text = importMessage ?: "正在识别截图中的股票、基金与金额…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (!importMessage.isNullOrBlank()) {
            item(key = "import_message") {
                Text(
                    text = importMessage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
                        .padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        if (holdings.isEmpty()) {
            item(key = "empty") {
                FinanceEmptyState(
                    title = "先添加你的第一笔持仓",
                    body = "支持支付宝、同花顺等持仓截图。识别完成后请核对名称和金额，再保存到本机。",
                    primaryActionLabel = "导入持仓截图",
                    onPrimaryAction = onScreenshotImport,
                    secondaryActionLabel = "手动添加",
                    onSecondaryAction = onManualAdd
                )
            }
            item(key = "demo") {
                TextButton(
                    onClick = onLoadDemo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("暂不添加，查看示例仓位")
                }
            }
        } else {
            summary?.let { model ->
                item(key = "summary") { PortfolioSummaryCard(model) }
            }
            item(key = "actions") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    item {
                        Button(onClick = onScreenshotImport, enabled = !isImporting) {
                            Text("截图导入")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onManualAdd) { Text("手动添加") }
                    }
                    item {
                        OutlinedButton(onClick = onLoadDemo) { Text("载入示例") }
                    }
                }
            }
            if (allocation.isNotEmpty()) {
                item(key = "allocation") { AllocationCard(allocation, summary?.totalAssetsText.orEmpty()) }
            }
            riskScore?.let { risk ->
                item(key = "risk") { RiskScoreCard(risk = risk) }
            }
            item(key = "holding_title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "我的持仓",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${holdings.size} 项",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(holdings, key = { it.id }) { holding ->
                HoldingCard(
                    holding = holding,
                    onClick = { onHoldingClick(holding.id) },
                    onDcaEdit = { onDcaEdit(holding.id) }
                )
            }
        }
        item(key = "disclaimer") {
            Text(
                text = "仓位评分为风险提示，不考虑个人收入、负债与应急资金。计划投入仅模拟记账，不会发起真实成交或扣款。",
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PortfolioSummaryCard(model: PortfolioSummaryUiModel) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("总资产", style = MaterialTheme.typography.labelLarge)
            Text(
                text = model.totalAssetsText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryMetric("已投入", model.investedAssetsText, Modifier.weight(1f))
                SummaryMetric("现金", model.cashText, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "累计收益 ${model.totalProfitText}  ${model.totalProfitRateText}",
                    modifier = Modifier.weight(1f),
                    color = if (model.isProfitPositive) FinancePositive else FinanceNegative,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = model.updatedAtText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), MaterialTheme.shapes.small)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AllocationCard(slices: List<AllocationSliceUiModel>, totalText: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "仓位分布",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            AllocationDonut(
                slices = slices,
                centerLabel = "总资产",
                centerValue = totalText.ifBlank { "—" }
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slices.forEach { slice ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .background(allocationColor(slice.colorToken), CircleShape)
                                .padding(5.dp)
                        )
                        Text(
                            text = slice.label,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${slice.percentText} · ${slice.amountText}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldingCard(
    holding: HoldingUiModel,
    onClick: () -> Unit,
    onDcaEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "${holding.name}，市值 ${holding.marketValueText}，仓位 ${holding.weightText}"
            }
            .clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = holding.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${holding.code} · ${holding.typeLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(holding.marketValueText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${holding.profitText}  ${holding.profitRateText}",
                        color = if (holding.isProfitPositive) FinancePositive else FinanceNegative,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            LinearProgressIndicator(
                progress = { holding.weightPercent.coerceIn(0f, 100f) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "仓位占比 ${holding.weightText}" },
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "仓位 ${holding.weightText}",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val dca = holding.dcaPlan
                TextButton(onClick = onDcaEdit) {
                    Text(
                        if (dca == null || !dca.enabled) "设置计划投入"
                        else "${dca.scheduleText} · 模拟 ${dca.amountText}"
                    )
                }
            }
            holding.dcaPlan?.takeIf { it.enabled }?.let { dca ->
                Text(
                    text = "下次模拟记账：${dca.nextRunText} · 非真实成交",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
