package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

val LocalFontScale = compositionLocalOf { 1.0f }
val LocalHapticsEnabled = compositionLocalOf { true }

private fun appFontScale(value: String): Float = when (value.uppercase()) {
    "SMALL" -> 0.9f
    "LARGE" -> 1.15f
    "XLARGE" -> 1.3f
    else -> 1.0f
}

@Composable
fun ThoughtsDraftsTheme(
    theme: PaperTheme = PaperTheme.PAPER,
    fontScale: String = "NORMAL",
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = paletteFor(theme)
    val accentInk = if (colors.isAmoled) PaperPalette.AmoledInk else PaperPalette.Ink
    val scheme = if (colors.isAmoled) {
        darkColorScheme(
            primary = colors.coral,
            onPrimary = accentInk,
            secondary = colors.teal,
            onSecondary = accentInk,
            tertiary = colors.mustard,
            onTertiary = accentInk,
            background = colors.canvas,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            outline = colors.border
        )
    } else {
        lightColorScheme(
            primary = colors.coral,
            onPrimary = accentInk,
            secondary = colors.teal,
            onSecondary = accentInk,
            tertiary = colors.mustard,
            onTertiary = accentInk,
            background = colors.canvas,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            outline = colors.border
        )
    }
    val currentDensity = LocalDensity.current
    val scale = appFontScale(fontScale)
    CompositionLocalProvider(
        LocalThoughtsDraftsColors provides colors,
        LocalFontScale provides scale,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalDensity provides Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * scale
        )
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ThoughtsDraftsTypography,
            shapes = ThoughtsDraftsMaterialShapes,
            content = content
        )
    }
}
