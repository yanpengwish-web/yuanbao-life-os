package com.yuanbao.finance.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val FinanceGreen = Color(0xFF416F60)
val FinanceGreenContainer = Color(0xFFDCEFE7)
val FinanceGold = Color(0xFF9B742E)
val FinanceGoldContainer = Color(0xFFF5E7C8)
val FinanceWarmWhite = Color(0xFFFBFAF6)
val FinanceSurface = Color(0xFFFFFEFA)
val FinanceSurfaceVariant = Color(0xFFF0EEE7)
val FinancePositive = Color(0xFFB24D45)
val FinanceNegative = Color(0xFF39785C)
val FinanceMuted = Color(0xFF6D746F)

val ValuationLow = Color(0xFF5B9277)
val ValuationFair = Color(0xFFD2A64B)
val ValuationHigh = Color(0xFFC86E62)

private val FinanceLightScheme = lightColorScheme(
    primary = FinanceGreen,
    onPrimary = Color.White,
    primaryContainer = FinanceGreenContainer,
    onPrimaryContainer = Color(0xFF173D32),
    secondary = FinanceGold,
    onSecondary = Color.White,
    secondaryContainer = FinanceGoldContainer,
    onSecondaryContainer = Color(0xFF44300A),
    tertiary = Color(0xFF6B719A),
    tertiaryContainer = Color(0xFFE6E6F7),
    background = FinanceWarmWhite,
    onBackground = Color(0xFF202320),
    surface = FinanceSurface,
    onSurface = Color(0xFF202320),
    surfaceVariant = FinanceSurfaceVariant,
    onSurfaceVariant = Color(0xFF5F625E),
    outline = Color(0xFF7B7D77),
    outlineVariant = Color(0xFFD6D3CB),
    error = Color(0xFFB65353),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD8),
    onErrorContainer = Color(0xFF410006)
)

@Composable
fun YuanbaoFinanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FinanceLightScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
