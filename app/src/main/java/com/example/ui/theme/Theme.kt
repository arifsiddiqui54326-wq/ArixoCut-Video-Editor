package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArixoDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = Color(0xFFB8F5FF),
    secondary = NeonMagenta,
    onSecondary = Color.White,
    secondaryContainer = NeonMagentaContainer,
    onSecondaryContainer = Color(0xFFFFC1D8),
    tertiary = NeonViolet,
    onTertiary = Color.White,
    tertiaryContainer = NeonVioletContainer,
    onTertiaryContainer = Color(0xFFDCD0FF),
    background = ObsidianVoid,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = Color(0xFF2E2E36),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = StudioError,
    onError = Color.White
)

private val ArixoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArixocutTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ArixoDarkColorScheme,
        typography = ArixoTypography,
        shapes = ArixoShapes,
        content = content
    )
}
