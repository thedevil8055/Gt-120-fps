package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GhostSensDarkColors = darkColorScheme(
    primary = PhantomCyan,
    onPrimary = ObsidianBg,
    primaryContainer = PhantomCyanContainer,
    onPrimaryContainer = PhantomCyan,
    secondary = TacticalLime,
    onSecondary = ObsidianBg,
    secondaryContainer = TacticalLimeContainer,
    onSecondaryContainer = TacticalLime,
    tertiary = SolarAmber,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = ObsidianElevated,
    outline = OutlineSubtle,
    error = CrimsonRecoil,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonRecoil
)

val GhostSensShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GhostSensTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GhostSensDarkColors,
        typography = GhostSensTypography,
        shapes = GhostSensShapes,
        content = content
    )
}
