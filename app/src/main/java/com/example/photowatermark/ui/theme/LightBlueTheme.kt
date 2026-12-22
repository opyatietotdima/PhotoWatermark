package com.example.photowatermark.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightBlueColorScheme = lightColorScheme(
    primary = Color(0xFF00A8E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0288D1),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF29B6F6),
    onSecondary = Color.White,
    background = Color(0xFFF8FDFF),
    onBackground = Color(0xFF191C1E),
    surface = Color.White,
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFE0F7FA),
    onSurfaceVariant = Color(0xFF004D40)
)

@Composable
fun LightBluePhotoWatermarkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightBlueColorScheme,
        typography = Typography,
        content = content
    )
}
