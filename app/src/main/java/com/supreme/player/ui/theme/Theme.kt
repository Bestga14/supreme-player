package com.supreme.player.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val SupremeShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(6.dp),
    medium = CutCornerShape(8.dp),
    large = CutCornerShape(12.dp),
    extraLarge = CutCornerShape(16.dp)
)

private val SamuraiDarkColorScheme = darkColorScheme(
    primary = CyberYellow,
    onPrimary = CyberOnAccent,
    primaryContainer = CyberYellowMuted,
    onPrimaryContainer = CyberYellow,
    secondary = SamuraiRed,
    onSecondary = CyberTextPrimary,
    secondaryContainer = SamuraiRedMuted,
    onSecondaryContainer = SamuraiRed,
    tertiary = NeonCyan,
    onTertiary = CyberOnAccent,
    tertiaryContainer = NeonCyanMuted,
    onTertiaryContainer = NeonCyan,
    background = CyberBackground,
    onBackground = CyberTextPrimary,
    surface = CyberSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = CyberTextSecondary,
    surfaceContainerLowest = CyberBackground,
    surfaceContainerLow = CyberSurface,
    surfaceContainer = CyberSurface,
    surfaceContainerHigh = CyberSurfaceElevated,
    surfaceContainerHighest = CyberSurfacePressed,
    outline = CyberBorder,
    outlineVariant = CyberDivider,
    error = SamuraiRed,
    onError = CyberTextPrimary
)

val LocalSupremeTechnicalText = staticCompositionLocalOf { SupremeTechnicalTextStyles() }

object SupremeTheme {
    val technical: SupremeTechnicalTextStyles
        @Composable
        @ReadOnlyComposable
        get() = LocalSupremeTechnicalText.current
}

@Composable
fun SupremePlayerTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalSupremeTechnicalText provides SupremeTechnicalTextStyles()
    ) {
        MaterialTheme(
            colorScheme = SamuraiDarkColorScheme,
            typography = SupremeTypography,
            shapes = SupremeShapes,
            content = content
        )
    }
}
