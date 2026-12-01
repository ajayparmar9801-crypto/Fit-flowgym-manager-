package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = InkDark,
    primaryContainer = ObsidianCardElevated,
    onPrimaryContainer = VoltLime,
    secondary = ElectricCyan,
    onSecondary = InkDark,
    secondaryContainer = ObsidianCard,
    onSecondaryContainer = ElectricCyan,
    tertiary = PerformanceTeal,
    onTertiary = InkDark,
    tertiaryContainer = ObsidianCardElevated,
    onTertiaryContainer = PerformanceTeal,
    background = ObsidianBg,
    onBackground = InkWhite,
    surface = ObsidianSurface,
    onSurface = InkWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianOutline,
    error = CoralAlert,
    onError = InkWhite
)

private val DaylightLightColorScheme = lightColorScheme(
    primary = DeepAthleticGreen,
    onPrimary = DaylightSurface,
    primaryContainer = DaylightCard,
    onPrimaryContainer = DeepAthleticGreen,
    secondary = CobaltAccent,
    onSecondary = DaylightSurface,
    secondaryContainer = DaylightCard,
    onSecondaryContainer = CobaltAccent,
    tertiary = AmberPulse,
    onTertiary = DaylightInk,
    background = DaylightBg,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightCard,
    onSurfaceVariant = DaylightMuted,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightBg,
    surfaceContainer = DaylightCard,
    surfaceContainerHigh = DaylightCard,
    outline = DaylightOutline,
    error = CoralAlert,
    onError = DaylightSurface
)

val IronPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IronPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ObsidianDarkColorScheme else DaylightLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = IronPulseShapes,
        content = content
    )
}
