package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

@Composable
fun ThoughtsDraftsTheme(
    theme: PaperTheme = PaperTheme.PAPER,
    content: @Composable () -> Unit
) {
    val colors = paletteFor(theme)
    val scheme = if (colors.isAmoled) {
        darkColorScheme(
            primary = colors.coral,
            onPrimary = colors.ink,
            secondary = colors.teal,
            onSecondary = colors.ink,
            tertiary = colors.mustard,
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
            onPrimary = colors.ink,
            secondary = colors.teal,
            onSecondary = colors.ink,
            tertiary = colors.mustard,
            background = colors.canvas,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.paper,
            onSurfaceVariant = colors.ink,
            outline = colors.border
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = ThoughtsDraftsTypography,
        shapes = ThoughtsDraftsMaterialShapes,
        content = content
    )
}
