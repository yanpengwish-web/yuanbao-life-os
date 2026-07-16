package com.yuanbao.schedule.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4D7C6F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFE8),
    secondary = Color(0xFF7E6A50),
    secondaryContainer = Color(0xFFF4E7D3),
    tertiary = Color(0xFF6C6F9B),
    background = Color(0xFFFAFBF8),
    surface = Color(0xFFFAFBF8),
    surfaceVariant = Color(0xFFEAEFEB),
    error = Color(0xFFB45B5B)
)

@Composable
fun YuanbaoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
