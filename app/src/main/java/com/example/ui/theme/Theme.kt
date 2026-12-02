package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NiloyDarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = ObsidianBlack,
    primaryContainer = NeonGreenContainer,
    onPrimaryContainer = NeonGreen,
    secondary = NeonBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = NeonBlueContainer,
    onSecondaryContainer = NeonBlue,
    tertiary = NeonAmber,
    onTertiary = ObsidianBlack,
    tertiaryContainer = NeonAmberContainer,
    onTertiaryContainer = NeonAmber,
    error = NeonCrimson,
    onError = TextPrimary,
    errorContainer = NeonCrimsonContainer,
    onErrorContainer = NeonCrimson,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    outline = ObsidianBorder,
    outlineVariant = TextMuted
)

private val NiloyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NiloyAviatorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NiloyDarkColorScheme,
        typography = NiloyTypography,
        shapes = NiloyShapes,
        content = content
    )
}
