package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val PixelDarkColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = ObsidianForest,
    primaryContainer = SurfaceSlate,
    onPrimaryContainer = TextPrimary,
    secondary = AmberCopper,
    onSecondary = ObsidianForest,
    tertiary = CyanEnergy,
    onTertiary = ObsidianForest,
    background = ObsidianForest,
    onBackground = TextPrimary,
    surface = SurfaceSlate,
    onSurface = TextPrimary,
    surfaceVariant = CardSlate,
    onSurfaceVariant = TextSecondary,
    error = HealthCrimson,
    onError = TextPrimary,
    outline = BorderCopper,
)

val LocalGameHapticsEnabled = staticCompositionLocalOf { true }

@Composable
fun PixelGameTheme(
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalGameHapticsEnabled provides hapticsEnabled,
    ) {
        MaterialTheme(
            colorScheme = PixelDarkColorScheme,
            typography = Typography,
            content = content,
        )
    }
}
