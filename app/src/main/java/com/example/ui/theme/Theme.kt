package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CockpitDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = CockpitMist,
    secondary = SignalTeal,
    onSecondary = CockpitObsidian,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = CockpitMist,
    tertiary = ParkedAmber,
    onTertiary = CockpitObsidian,
    tertiaryContainer = ParkedAmberContainer,
    onTertiaryContainer = CockpitMist,
    background = CockpitObsidian,
    onBackground = CockpitMist,
    surface = CockpitCarbon,
    onSurface = CockpitMist,
    surfaceVariant = CockpitElevated,
    onSurfaceVariant = CockpitMuted,
    surfaceContainerLowest = CockpitObsidian,
    surfaceContainerLow = CockpitCarbon,
    surfaceContainer = CockpitElevated,
    surfaceContainerHigh = CockpitPanelHigh,
    surfaceContainerHighest = CockpitBorder,
    outline = CockpitBorder,
    outlineVariant = CockpitPanelHigh,
    error = AlertCoral,
    onError = CockpitObsidian,
    errorContainer = AlertCoralContainer,
    onErrorContainer = CockpitMist
)

private val CockpitLightColorScheme = lightColorScheme(
    primary = DaylightCyan,
    onPrimary = DaylightSurface,
    primaryContainer = DaylightCyanContainer,
    onPrimaryContainer = DaylightInk,
    secondary = DaylightTeal,
    onSecondary = DaylightSurface,
    secondaryContainer = DaylightTealContainer,
    onSecondaryContainer = DaylightInk,
    tertiary = DaylightAmber,
    onTertiary = DaylightSurface,
    tertiaryContainer = DaylightAmberContainer,
    onTertiaryContainer = DaylightInk,
    background = DaylightCanvas,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = DaylightMuted,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightCanvas,
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightElevated,
    surfaceContainerHighest = DaylightBorder,
    outline = DaylightBorder,
    outlineVariant = DaylightElevated,
    error = DaylightError,
    onError = DaylightSurface,
    errorContainer = DaylightErrorContainer,
    onErrorContainer = DaylightInk
)

val DashWebShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DashWebTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CockpitDarkColorScheme else CockpitLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DashWebTypography,
        shapes = DashWebShapes,
        content = content
    )
}
