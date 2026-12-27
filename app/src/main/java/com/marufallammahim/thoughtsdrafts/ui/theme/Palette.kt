package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Shared design tokens sampled approximately from the five supplied mockups.
 * These are the single source of truth for Light, Paper and AMOLED surfaces.
 */
object PaperPalette {
    val Canvas = Color(0xFFE2E1DC)
    val LightCanvas = Color(0xFFF4F3EE)
    val Surface = Color(0xFFF8F3E4)
    val RaisedSurface = Color(0xFFEEEDE7)
    val WarmIvory = Color(0xFFF8F1DE)
    val Mustard = Color(0xFFEBCB78)
    val Coral = Color(0xFFE9917E)
    val Teal = Color(0xFF80AEB0)
    val Vault = Color(0xFF292A29)
    val Ink = Color(0xFF252522)
    val MutedInk = Color(0xFF62625D)
    val Tape = Color(0x66E9DFC4)
    val LightShadow = Color(0xFFFFFFFF)
    val DarkShadow = Color(0xFFBDBCB6)
    val CodeSurface = Color(0xFFD8D8D2)
    val Border = Color(0xFFD0CEC5)
    val Amoled = Color(0xFF000000)
    val AmoledSurface = Color(0xFF101010)
    val AmoledPaper = Color(0xFF181818)
    val AmoledBorder = Color(0xFF414141)
    val AmoledInk = Color(0xFFF4F2EA)
    val AmoledMutedInk = Color(0xFFB7B7B0)
}

data class ThoughtsDraftsColors(
    val canvas: Color,
    val surface: Color,
    val paper: Color,
    val mustard: Color,
    val coral: Color,
    val teal: Color,
    val vault: Color,
    val ink: Color,
    val mutedInk: Color,
    val border: Color,
    val shadowLight: Color,
    val shadowDark: Color,
    val isAmoled: Boolean
)

enum class PaperTheme { LIGHT, PAPER, AMOLED }

fun paletteFor(theme: PaperTheme): ThoughtsDraftsColors = when (theme) {
    PaperTheme.LIGHT -> ThoughtsDraftsColors(
        canvas = PaperPalette.LightCanvas,
        surface = Color(0xFFFFFFFF),
        paper = PaperPalette.WarmIvory,
        mustard = PaperPalette.Mustard,
        coral = PaperPalette.Coral,
        teal = PaperPalette.Teal,
        vault = PaperPalette.Vault,
        ink = PaperPalette.Ink,
        mutedInk = PaperPalette.MutedInk,
        border = PaperPalette.Border,
        shadowLight = Color.Transparent,
        shadowDark = Color.Transparent,
        isAmoled = false
    )
    PaperTheme.PAPER -> ThoughtsDraftsColors(
        canvas = PaperPalette.Canvas,
        surface = PaperPalette.RaisedSurface,
        paper = PaperPalette.WarmIvory,
        mustard = PaperPalette.Mustard,
        coral = PaperPalette.Coral,
        teal = PaperPalette.Teal,
        vault = PaperPalette.Vault,
        ink = PaperPalette.Ink,
        mutedInk = PaperPalette.MutedInk,
        border = PaperPalette.Border,
        shadowLight = PaperPalette.LightShadow,
        shadowDark = PaperPalette.DarkShadow,
        isAmoled = false
    )
    PaperTheme.AMOLED -> ThoughtsDraftsColors(
        canvas = PaperPalette.Amoled,
        surface = PaperPalette.AmoledSurface,
        paper = PaperPalette.AmoledPaper,
        mustard = Color(0xFFD8B85F),
        coral = Color(0xFFDB806E),
        teal = Color(0xFF62999B),
        vault = Color(0xFF202020),
        ink = PaperPalette.AmoledInk,
        mutedInk = PaperPalette.AmoledMutedInk,
        border = PaperPalette.AmoledBorder,
        shadowLight = Color.Transparent,
        shadowDark = Color.Transparent,
        isAmoled = true
    )
}

val LocalThoughtsDraftsColors = compositionLocalOf { paletteFor(PaperTheme.PAPER) }
