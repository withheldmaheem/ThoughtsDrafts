package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val PaperScheme = lightColorScheme(
    primary = PaperPalette.Coral,
    onPrimary = PaperPalette.Ink,
    secondary = PaperPalette.Teal,
    onSecondary = PaperPalette.Ink,
    tertiary = PaperPalette.Mustard,
    background = PaperPalette.Canvas,
    onBackground = PaperPalette.Ink,
    surface = PaperPalette.Surface,
    onSurface = PaperPalette.Ink
)

@Composable
fun ThoughtsDraftsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PaperScheme, content = content)
}
