package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs

val LocalFontScale = compositionLocalOf { 1.0f }
val LocalHapticsEnabled = compositionLocalOf { true }

private fun appFontScale(value: String): Float = when (value.uppercase()) {
    "SMALL" -> 0.9f
    "LARGE" -> 1.15f
    "XLARGE" -> 1.3f
    else -> 1.0f
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsDraftsTheme(
    theme: PaperTheme = PaperTheme.PAPER,
    fontScale: String = "NORMAL",
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val rawColors = paletteFor(theme)
    val canvas by animateColorAsState(rawColors.canvas, tween(MotionSpecs.ColorMillis), label = "theme-canvas")
    val surface by animateColorAsState(rawColors.surface, tween(MotionSpecs.ColorMillis), label = "theme-surface")
    val ink by animateColorAsState(rawColors.ink, tween(MotionSpecs.ColorMillis), label = "theme-ink")
    val mutedInk by animateColorAsState(rawColors.mutedInk, tween(MotionSpecs.ColorMillis), label = "theme-muted-ink")
    val border by animateColorAsState(rawColors.border, tween(MotionSpecs.ColorMillis), label = "theme-border")
    val mustard by animateColorAsState(rawColors.mustard, tween(MotionSpecs.ColorMillis), label = "theme-mustard")
    val coral by animateColorAsState(rawColors.coral, tween(MotionSpecs.ColorMillis), label = "theme-coral")
    val teal by animateColorAsState(rawColors.teal, tween(MotionSpecs.ColorMillis), label = "theme-teal")
    val colors = rawColors.copy(
        canvas = canvas, surface = surface, ink = ink, mutedInk = mutedInk,
        border = border, mustard = mustard, coral = coral, teal = teal
    )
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
        LocalRippleConfiguration provides null,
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
