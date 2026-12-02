package com.example.jobstarter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Couleurs = lightColorScheme(
    primary = Color(0xFF1565C0),
    secondary = Color(0xFF426482),
    secondaryContainer = Color(0xFFE6F0FF),
    onSecondaryContainer = Color(0xFF123A65),
    primaryContainer = Color(0xFFE6F0FF),
    onPrimaryContainer = Color(0xFF123A65),
    background = Color(0xFFF6F8FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEDF2F8),
    onBackground = Color(0xFF16283C),
    onSurface = Color(0xFF16283C)
)

@Composable
fun JobStarterTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Couleurs, typography = Typography, content = content)
}
