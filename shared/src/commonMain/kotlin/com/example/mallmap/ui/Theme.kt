package com.example.mallmap.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Palet bernuansa aplikasi peta (biru jalan, hijau taman, kuning, merah penanda). */
object MapsColors {
    val Blue = Color(0xFF1A73E8)
    val BlueDark = Color(0xFF1558B0)
    val BlueLight = Color(0xFFE8F0FE)
    val Green = Color(0xFF188038)
    val GreenLight = Color(0xFFE6F4EA)
    val Yellow = Color(0xFFF9AB00)
    val YellowLight = Color(0xFFFEF7E0)
    val Red = Color(0xFFD93025)
    val RedLight = Color(0xFFFCE8E6)
    val Ink = Color(0xFF202124)
    val Muted = Color(0xFF5F6368)
    val Line = Color(0xFFDADCE0)
    val Canvas = Color(0xFFF8F9FA)
}

private val MapsScheme = lightColorScheme(
    primary = MapsColors.Blue,
    onPrimary = Color.White,
    primaryContainer = MapsColors.BlueLight,
    onPrimaryContainer = Color(0xFF0B3D91),
    secondary = MapsColors.Muted,
    secondaryContainer = Color(0xFFE8EAED),
    onSecondaryContainer = MapsColors.Ink,
    tertiary = MapsColors.Green,
    tertiaryContainer = MapsColors.GreenLight,
    onTertiaryContainer = Color(0xFF0D652D),
    error = MapsColors.Red,
    errorContainer = MapsColors.RedLight,
    background = MapsColors.Canvas,
    onBackground = MapsColors.Ink,
    surface = Color.White,
    onSurface = MapsColors.Ink,
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = MapsColors.Muted,
    outline = Color(0xFF9AA0A6),
    outlineVariant = MapsColors.Line,
)

@Composable
fun MapsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MapsScheme,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        ),
        content = content,
    )
}
