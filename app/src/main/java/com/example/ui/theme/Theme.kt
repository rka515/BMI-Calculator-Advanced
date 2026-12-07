package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VitalyLightColorScheme = lightColorScheme(
    primary = RibbonElectricViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = InkPrimary,
    secondary = RibbonCobalt,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE5FF),
    onSecondaryContainer = InkPrimary,
    tertiary = RibbonMagentaPink,
    onTertiary = Color.White,
    background = LavenderCanvasTop,
    onBackground = InkPrimary,
    surface = Color(0xFFF3F0FF),
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFE5DFFF),
    onSurfaceVariant = InkSecondary,
    outline = Color(0xFF9C99C7),
    outlineVariant = Color(0x66FFFFFF),
    error = BmiObesityColor,
    onError = Color.White
)

val VitalyShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun VitalyTheme(
    content: @Composable () -> Unit
) {
    // Strictly light lavender-glass aesthetic per design requirements (never dark mode)
    MaterialTheme(
        colorScheme = VitalyLightColorScheme,
        typography = VitalyTypography,
        shapes = VitalyShapes,
        content = content
    )
}
