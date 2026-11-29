package com.example.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TerminalVisualConfig(
    val textBrightness: Float = 1.0f,
    val gradientTheme: Boolean = false,
    val zeroMotion: Boolean = false,
    val fontScale: Float = 1.0f,
    val expandedSpacing: Boolean = false
) {
    fun modulateText(base: Color): Color = base.copy(alpha = (base.alpha * textBrightness).coerceIn(0.4f, 1.0f))
}

val LocalTerminalVisualConfig = staticCompositionLocalOf { TerminalVisualConfig() }

private val TerminalDarkColorScheme = darkColorScheme(
    primary = TerminalColors.SkyNeon,
    onPrimary = TerminalColors.ObsidianVoid,
    primaryContainer = TerminalColors.SkyDeep,
    onPrimaryContainer = TerminalColors.TextPrimary,
    secondary = TerminalColors.RoseNeon,
    onSecondary = TerminalColors.WhitePure,
    secondaryContainer = TerminalColors.RoseDeep,
    onSecondaryContainer = TerminalColors.TextPrimary,
    tertiary = TerminalColors.EmeraldNeon,
    onTertiary = TerminalColors.ObsidianVoid,
    tertiaryContainer = TerminalColors.EmeraldDeep,
    onTertiaryContainer = TerminalColors.TextPrimary,
    background = TerminalColors.ObsidianVoid,
    onBackground = TerminalColors.TextPrimary,
    surface = TerminalColors.ObsidianDeep,
    onSurface = TerminalColors.TextPrimary,
    surfaceVariant = TerminalColors.SlatePanel,
    onSurfaceVariant = TerminalColors.TextSecondary,
    outline = TerminalColors.SlateBorder,
    error = TerminalColors.RoseNeon,
    onError = TerminalColors.WhitePure
)

@Composable
fun TerminalMeshTheme(
    visualConfig: TerminalVisualConfig = TerminalVisualConfig(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTerminalVisualConfig provides visualConfig) {
        MaterialTheme(
            colorScheme = TerminalDarkColorScheme,
            typography = buildTerminalTypography(
                scale = visualConfig.fontScale,
                expandedSpacing = visualConfig.expandedSpacing
            ),
            content = content
        )
    }
}
