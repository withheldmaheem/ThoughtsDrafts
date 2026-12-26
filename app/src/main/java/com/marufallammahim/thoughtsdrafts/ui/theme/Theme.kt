package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun ThoughtsDraftsTheme(
    theme: PaperTheme = PaperTheme.PAPER,
    content: @Composable () -> Unit
) {
    val colors = paletteFor(theme)
    val accentInk = PaperPalette.Ink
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
            surfaceVariant = colors.paper,
            onSurfaceVariant = colors.ink,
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
            surfaceVariant = colors.paper,
            onSurfaceVariant = colors.ink,
            outline = colors.border
        )
    }

    CompositionLocalProvider(LocalThoughtsDraftsColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ThoughtsDraftsTypography,
            shapes = ThoughtsDraftsMaterialShapes,
            content = content
        )
    }
}
