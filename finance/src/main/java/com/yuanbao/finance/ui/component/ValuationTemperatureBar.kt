package com.yuanbao.finance.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuanbao.finance.ui.model.ValuationLevel
import com.yuanbao.finance.ui.theme.ValuationFair
import com.yuanbao.finance.ui.theme.ValuationHigh
import com.yuanbao.finance.ui.theme.ValuationLow

@Composable
fun ValuationTemperatureBar(
    positionPercent: Int,
    level: ValuationLevel,
    modifier: Modifier = Modifier
) {
    val normalized = positionPercent.coerceIn(0, 100)
    val markerColor = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier.semantics {
            contentDescription = "估值温度，区间位置 $normalized%，${level.label}"
        },
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val barHeight = 10.dp.toPx()
            val barTop = (size.height - barHeight) / 2f
            val radius = barHeight / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        ValuationLow,
                        Color(0xFF9CBF76),
                        ValuationFair,
                        Color(0xFFD99062),
                        ValuationHigh
                    )
                ),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
            )
            val markerX = size.width * normalized / 100f
            drawLine(
                color = markerColor,
                start = Offset(markerX, barTop - 3.dp.toPx()),
                end = Offset(markerX, barTop + barHeight + 3.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = Offset(markerX, size.height / 2f)
            )
            drawCircle(
                color = markerColor,
                radius = 4.dp.toPx(),
                center = Offset(markerX, size.height / 2f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("低估", color = ValuationLow, fontSize = 11.sp)
            Text(
                text = "$normalized% · ${level.label}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text("高估", color = ValuationHigh, fontSize = 11.sp)
        }
    }
}
