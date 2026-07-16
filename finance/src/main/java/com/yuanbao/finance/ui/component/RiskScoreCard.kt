package com.yuanbao.finance.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuanbao.finance.ui.model.PortfolioRiskLevel
import com.yuanbao.finance.ui.model.RiskScoreUiModel

@Composable
fun RiskScoreCard(
    risk: RiskScoreUiModel,
    modifier: Modifier = Modifier
) {
    val accent = riskColor(risk.level)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "仓位健康分 ${risk.score} 分，${risk.level.label}。${risk.summary}"
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = risk.score.coerceIn(0, 100) / 100f,
                        modifier = Modifier.size(68.dp),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 7.dp
                    )
                    Text(
                        text = risk.score.coerceIn(0, 100).toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = risk.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = risk.level.label,
                            modifier = Modifier
                                .background(accent.copy(alpha = 0.14f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            color = accent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = risk.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            risk.signals.forEach { signal ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", color = accent, fontWeight = FontWeight.Bold)
                    Text(signal, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                text = risk.methodologyText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun riskColor(level: PortfolioRiskLevel): Color = when (level) {
    PortfolioRiskLevel.CONSERVATIVE -> Color(0xFF5D826F)
    PortfolioRiskLevel.BALANCED -> Color(0xFF4F7B69)
    PortfolioRiskLevel.AGGRESSIVE -> Color(0xFFB18438)
    PortfolioRiskLevel.HIGH_RISK -> Color(0xFFB45F58)
}
