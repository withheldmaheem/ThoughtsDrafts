package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Compact type scale tuned for the supplied paper-card references.
 * A bundled handwritten font can replace BrandFont without changing call sites.
 */
object ThoughtsDraftsType {
    val BrandFont: FontFamily = FontFamily.Cursive
    val BodyFont: FontFamily = FontFamily.SansSerif
    val CodeFont: FontFamily = FontFamily.Monospace

    val Brand = TextStyle(
        fontFamily = BrandFont,
        fontSize = 29.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold
    )
    val ScreenTitle = TextStyle(
        fontFamily = BodyFont,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold
    )
    val CardTitle = TextStyle(
        fontFamily = BodyFont,
        fontSize = 15.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    )
    val Body = TextStyle(
        fontFamily = BodyFont,
        fontSize = 13.sp,
        lineHeight = 17.sp
    )
    val Caption = TextStyle(
        fontFamily = BodyFont,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
    val Chip = TextStyle(
        fontFamily = BodyFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
    val Code = TextStyle(
        fontFamily = CodeFont,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
}

val ThoughtsDraftsTypography = Typography(
    headlineLarge = ThoughtsDraftsType.Brand,
    headlineSmall = ThoughtsDraftsType.ScreenTitle,
    titleMedium = ThoughtsDraftsType.CardTitle,
    bodyMedium = ThoughtsDraftsType.Body,
    bodySmall = ThoughtsDraftsType.Caption,
    labelMedium = ThoughtsDraftsType.Chip
)
