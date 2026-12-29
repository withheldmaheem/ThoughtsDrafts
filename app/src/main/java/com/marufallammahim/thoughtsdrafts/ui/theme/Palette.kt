package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/** Single source of truth for the Paper Cutout Zine palette. */
object PaperPalette {
    val Canvas = Color(0xFFE2E1DC)
    val LightCanvas = Color(0xFFF4F3EE)
    val Surface = Color(0xFFFAF9F5)
    val RaisedSurface = Color(0xFFEEEDE7)
    val WarmIvory = Color(0xFFF8F1DE)
    val Mustard = Color(0xFFEBCB78)
    val MustardPill = Color(0xFFDEC06B)
    val Coral = Color(0xFFE9917E)
    val CoralPill = Color(0xFFF3B3A5)
    val Teal = Color(0xFF80AEB0)
    val TealPill = Color(0xFF9FC4C6)
    val OliveMustard = Color(0xFFC8B565)
    val Vault = Color(0xFF292A29)
    val Ink = Color(0xFF252522)
    val MutedInk = Color(0xFF62625D)
    val Tape = Color(0x9EE9DFC4)
    val LightShadow = Color(0xFFFFFFFF)
    val DarkShadow = Color(0xFFBDBCB6)
    val CodeSurface = Color(0xFFE6E5E0)
    val CodeBorder = Color(0xFFCECCC4)
    val Border = Color(0xFFD0CEC5)
    val Amoled = Color(0xFF000000)
    val AmoledSurface = Color(0xFF141414)
    val AmoledPaper = Color(0xFF181818)
    val AmoledBorder = Color(0xFF414141)
    val AmoledInk = Color(0xFFF4F2EA)
    val AmoledMutedInk = Color(0xFFB7B7B0)
    val ZineIvory = Color(0xFFFAF4E1)
    val ZineInk = Color(0xFF1F1F1C)
    val ZineCoral = Color(0xFFE08E79)
    val ZineMustard = Color(0xFFE6C665)
    val ZineAmoledSurface = Color(0xFF151614)
    val ZineCream = Color(0xFFF4F2EA)
}
data class ThoughtsDraftsColors(
    val canvas: Color, val surface: Color, val paper: Color,
    val mustard: Color, val coral: Color, val teal: Color, val vault: Color,
    val ink: Color, val mutedInk: Color, val border: Color,
    val shadowLight: Color, val shadowDark: Color, val isAmoled: Boolean
)
enum class PaperTheme { LIGHT, PAPER, AMOLED }
fun paletteFor(theme: PaperTheme): ThoughtsDraftsColors = when (theme) {
    PaperTheme.LIGHT -> ThoughtsDraftsColors(PaperPalette.LightCanvas, Color.White, PaperPalette.WarmIvory,
        PaperPalette.Mustard, PaperPalette.Coral, PaperPalette.Teal, PaperPalette.Vault, PaperPalette.Ink,
        PaperPalette.MutedInk, PaperPalette.Border, Color.White, Color(0xFFE5E3DC), false)
    PaperTheme.PAPER -> ThoughtsDraftsColors(PaperPalette.Canvas, PaperPalette.RaisedSurface, PaperPalette.WarmIvory,
        PaperPalette.Mustard, PaperPalette.Coral, PaperPalette.Teal, PaperPalette.Vault, PaperPalette.Ink,
        PaperPalette.MutedInk, PaperPalette.Border, Color(0xFFFFFFFF), Color(0xFFBDBCB6), false)
    PaperTheme.AMOLED -> ThoughtsDraftsColors(PaperPalette.Amoled, PaperPalette.AmoledSurface, PaperPalette.AmoledPaper,
        Color(0xFFD8B85F), Color(0xFFDB806E), Color(0xFF62999B), Color(0xFF202020), PaperPalette.AmoledInk,
        PaperPalette.AmoledMutedInk, PaperPalette.AmoledBorder, Color.Transparent, Color.Transparent, true)
}
val LocalThoughtsDraftsColors = compositionLocalOf { paletteFor(PaperTheme.PAPER) }
