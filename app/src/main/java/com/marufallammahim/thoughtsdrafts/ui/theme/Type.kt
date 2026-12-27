package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ThoughtsDraftsType {
    // Drop patrick_hand.ttf into res/font and replace this one hook with FontFamily(Font(R.font.patrick_hand)).
    val BrandFont: FontFamily = FontFamily.SansSerif
    val BodyFont: FontFamily = FontFamily.SansSerif
    val CodeFont: FontFamily = FontFamily.Monospace
    val Brand = TextStyle(fontFamily = BrandFont, fontSize = 36.sp, lineHeight = 40.sp,
        fontWeight = FontWeight.Medium, letterSpacing = (-0.5).sp)
    val ScreenTitle = TextStyle(fontFamily = BodyFont, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
    val CardTitle = TextStyle(fontFamily = BodyFont, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
    val Body = TextStyle(fontFamily = BodyFont, fontSize = 12.5.sp, lineHeight = 16.sp)
    val Caption = TextStyle(fontFamily = BodyFont, fontSize = 11.sp, lineHeight = 14.sp)
    val Chip = TextStyle(fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val Code = TextStyle(fontFamily = CodeFont, fontSize = 12.5.sp, lineHeight = 18.sp)
}
val ThoughtsDraftsTypography = Typography(
    headlineLarge = ThoughtsDraftsType.Brand, headlineSmall = ThoughtsDraftsType.ScreenTitle,
    titleMedium = ThoughtsDraftsType.CardTitle, bodyMedium = ThoughtsDraftsType.Body,
    bodySmall = ThoughtsDraftsType.Caption, labelMedium = ThoughtsDraftsType.Chip
)
