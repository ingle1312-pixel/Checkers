package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CrownDarkColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = AntiqueGoldDark,
    primaryContainer = AntiqueGoldContainer,
    onPrimaryContainer = AntiqueGoldBright,
    secondary = LacquerCrimson,
    onSecondary = WarmIvory,
    secondaryContainer = LacquerCrimsonDeep,
    onSecondaryContainer = WarmIvory,
    tertiary = HintEmerald,
    onTertiary = EspressoBg,
    background = EspressoBg,
    onBackground = WarmIvory,
    surface = EspressoSurface,
    onSurface = WarmIvory,
    surfaceVariant = EspressoSurfaceContainer,
    onSurfaceVariant = WarmIvoryMuted,
    surfaceContainerLowest = EspressoBg,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceContainer,
    surfaceContainerHigh = EspressoSurfaceHigh,
    surfaceContainerHighest = EspressoOutline,
    outline = EspressoOutline,
    outlineVariant = EspressoSurfaceHigh,
    error = ErrorCoral,
    onError = EspressoBg
)

private val CrownShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CrownCheckersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrownDarkColorScheme,
        typography = CrownTypography,
        shapes = CrownShapes,
        content = content
    )
}
