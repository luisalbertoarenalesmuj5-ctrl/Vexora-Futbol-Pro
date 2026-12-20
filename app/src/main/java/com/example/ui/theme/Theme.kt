package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixSurface = androidx.compose.ui.graphics.Color(0xFF212E27)
private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF1A261F)

private val VexoraColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = ObsidianBlack,
    primaryContainer = NeonGreenSoft,
    onPrimaryContainer = NeonGreen,
    secondary = BroadcastWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = PitchSurfaceHigh,
    onSecondaryContainer = BroadcastWhite,
    tertiary = LiveRed,
    onTertiary = BroadcastWhite,
    tertiaryContainer = LiveRedSoft,
    onTertiaryContainer = LiveRed,
    background = ObsidianBlack,
    onBackground = BroadcastWhite,
    surface = CarbonSurface,
    onSurface = BroadcastWhite,
    surfaceVariant = PitchSurfaceElevated,
    onSurfaceVariant = SlateWhite,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = PitchSurfaceElevated,
    surfaceContainerHigh = PitchSurfaceHigh,
    surfaceContainerHighest = ColorMixSurface,
    outline = PitchBorder,
    outlineVariant = ColorOutlineSubtle,
    error = LiveRed,
    onError = BroadcastWhite,
)

val VexoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VexoraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VexoraColorScheme,
        typography = VexoraTypography,
        shapes = VexoraShapes,
        content = content,
    )
}
