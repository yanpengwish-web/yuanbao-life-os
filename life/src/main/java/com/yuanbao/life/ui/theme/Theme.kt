package com.yuanbao.life.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LifeScheme = lightColorScheme(
    primary = Color(0xFF4D7C6F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEFE8),
    secondary = Color(0xFF877058),
    secondaryContainer = Color(0xFFF5E7D7),
    tertiary = Color(0xFF6D709C),
    background = Color(0xFFFAFBF8),
    surface = Color(0xFFFAFBF8),
    surfaceVariant = Color(0xFFEAEFEB),
    error = Color(0xFFB45B5B)
)

@Composable
fun YuanbaoLifeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LifeScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
