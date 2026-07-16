package com.yuanbao.finance.ui.screen.settings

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanbao.finance.ui.model.DisclosureStatus
import com.yuanbao.finance.ui.model.DisclosureUiModel
import com.yuanbao.finance.ui.model.FinanceSettingsUiModel

@Composable
fun SettingsScreen(
    settings: FinanceSettingsUiModel,
    isBackupBusy: Boolean,
    backupMessage: String?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDisclosureClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "backup_title") { SectionTitle("本地备份") }
        item(key = "backup") {
            BackupCard(
                lastBackupText = settings.lastBackupText,
                itemCountText = settings.backupItemCountText,
                isBusy = isBackupBusy,
                message = backupMessage,
                onExport = onExportBackup,
                onImport = onImportBackup
            )
        }
        item(key = "privacy") {
            NoticeCard(title = "隐私提示", body = settings.privacyNote)
        }
        item(key = "model_divider") { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
        item(key = "model_title") { SectionTitle("计算模型说明") }
        item(key = "valuation_method_notice") {
            NoticeCard(
                title = "估值口径",
                body = "当前估值温度使用行情源提供的 PE/PB，并映射至公开说明的校准区间；它不等同长期历史百分位，也不是买卖信号。"
            )
        }
        item(key = settings.valuationModel.id) {
            DisclosureCard(settings.valuationModel) { onDisclosureClick(settings.valuationModel.id) }
        }
        item(key = settings.portfolioModel.id) {
            DisclosureCard(settings.portfolioModel) { onDisclosureClick(settings.portfolioModel.id) }
        }
        item(key = "source_divider") { HorizontalDivider(Modifier.padding(vertical = 6.dp)) }
        item(key = "source_title") { SectionTitle("数据来源") }
        items(settings.dataSources, key = { it.id }) { source ->
            DisclosureCard(source) { onDisclosureClick(source.id) }
        }
        item(key = "risk_notice") {
            NoticeCard(
                title = "重要声明",
                body = "指数估值、仓位评分和资讯摘要均为辅助信息，不构成投资建议或收益承诺。市场有风险，决策需结合自身情况。"
            )
        }
        item(key = "version") {
            Text(
                text = settings.versionText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BackupCard(
    lastBackupText: String,
    itemCountText: String,
    isBusy: Boolean,
    message: String?,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    Card(
        modifier = Modifier.padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("仓位与设置备份", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "$itemCountText · $lastBackupText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onExport, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                    Text(if (isBusy) "处理中" else "导出备份")
                }
                OutlinedButton(onClick = onImport, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                    Text("导入备份")
                }
            }
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun DisclosureCard(model: DisclosureUiModel, onClick: () -> Unit) {
    val statusLabel = when (model.status) {
        DisclosureStatus.AVAILABLE -> "可用"
        DisclosureStatus.DELAYED -> "可能延迟"
        DisclosureStatus.MANUAL -> "本地维护"
    }
    val statusColor = when (model.status) {
        DisclosureStatus.AVAILABLE -> Color(0xFF4F7B69)
        DisclosureStatus.DELAYED -> Color(0xFF9A742F)
        DisclosureStatus.MANUAL -> Color(0xFF74788D)
    }
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .semantics { contentDescription = "${model.title}，$statusLabel。${model.description}" }
            .clickable(role = Role.Button, onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = model.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = statusLabel,
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.14f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    color = statusColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = model.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (model.detailText.isNotBlank()) {
                Text(
                    text = model.detailText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun NoticeCard(title: String, body: String) {
    Card(
        modifier = Modifier.padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}
