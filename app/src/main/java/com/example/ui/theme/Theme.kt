package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = PeacockSecondary,
    onSecondary = PeacockOnSecondary,
    secondaryContainer = PeacockContainer,
    onSecondaryContainer = PeacockOnContainer,
    tertiary = MarigoldTertiary,
    onTertiary = MarigoldOnTertiary,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = MarigoldOnContainer,
    background = IvoryBackground,
    onBackground = InkOnSurface,
    surface = IvorySurface,
    onSurface = InkOnSurface,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = ParchmentSurfaceVariant,
    surfaceContainer = ParchmentSurfaceVariant,
    surfaceContainerHigh = ParchmentContainerHigh,
    surfaceContainerHighest = ParchmentContainerHighest,
    outline = OutlineSand,
    outlineVariant = OutlineSandSubtle,
    error = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTerracottaPrimary,
    onPrimary = DarkTerracottaOnPrimary,
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = DarkTerracottaOnContainer,
    secondary = DarkPeacockSecondary,
    onSecondary = DarkPeacockOnSecondary,
    secondaryContainer = DarkPeacockContainer,
    onSecondaryContainer = DarkPeacockOnContainer,
    tertiary = DarkMarigoldTertiary,
    onTertiary = DarkMarigoldOnTertiary,
    tertiaryContainer = DarkMarigoldContainer,
    onTertiaryContainer = DarkMarigoldOnContainer,
    background = NightBackground,
    onBackground = CreamOnSurface,
    surface = NightSurface,
    onSurface = CreamOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceVariant,
    surfaceContainerHigh = NightContainerHigh,
    surfaceContainerHighest = NightContainerHighest,
    outline = NightOutline,
    outlineVariant = NightContainerHigh
)

val YatraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun YatraVaniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = YatraShapes,
        content = content
    )
}
