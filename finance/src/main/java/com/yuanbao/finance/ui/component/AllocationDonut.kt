package com.yuanbao.finance.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yuanbao.finance.ui.model.AllocationColorToken
import com.yuanbao.finance.ui.model.AllocationSliceUiModel

@Composable
fun AllocationDonut(
    slices: List<AllocationSliceUiModel>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val accessibilityText = slices.joinToString(separator = "，") { "${it.label}${it.percentText}" }
    Box(
        modifier = modifier
            .size(180.dp)
            .semantics {
                contentDescription = if (slices.isEmpty()) "暂无仓位分布" else "仓位分布：$accessibilityText"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 22.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val arcTopLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            val total = slices.sumOf { it.percent.toDouble().coerceAtLeast(0.0) }.toFloat()
            if (total > 0f) {
                var startAngle = -90f
                slices.forEach { slice ->
                    val sweep = 360f * slice.percent.coerceAtLeast(0f) / total
                    if (sweep > 0f) {
                        drawArc(
                            color = allocationColor(slice.colorToken),
                            startAngle = startAngle + 1.2f,
                            sweepAngle = (sweep - 2.4f).coerceAtLeast(0.8f),
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

fun allocationColor(token: AllocationColorToken): Color = when (token) {
    AllocationColorToken.GREEN -> Color(0xFF4F846F)
    AllocationColorToken.GOLD -> Color(0xFFC09643)
    AllocationColorToken.BLUE -> Color(0xFF688BA6)
    AllocationColorToken.CORAL -> Color(0xFFC97A6D)
    AllocationColorToken.PURPLE -> Color(0xFF817CA8)
    AllocationColorToken.SAGE -> Color(0xFF8A9C79)
    AllocationColorToken.GRAY -> Color(0xFF92958F)
}
