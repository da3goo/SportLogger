package com.sporttracker.app.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SportTrackerDarkColorScheme = darkColorScheme(
    primary = AthleticGreen,
    onPrimary = OnAthleticGreen,
    primaryContainer = AthleticGreenContainer,
    onPrimaryContainer = OnAthleticGreenContainer,
    secondary = TimerCyan,
    onSecondary = OnTimerCyan,
    secondaryContainer = TimerCyanContainer,
    onSecondaryContainer = OnTimerCyanContainer,
    tertiary = EnergyAmber,
    onTertiary = OnEnergyAmber,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private val SportTrackerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SportTrackerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SportTrackerDarkColorScheme,
        typography = SportTrackerTypography,
        shapes = SportTrackerShapes,
        content = content,
    )
}
