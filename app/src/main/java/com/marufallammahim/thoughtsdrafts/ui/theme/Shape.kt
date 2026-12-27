package com.marufallammahim.thoughtsdrafts.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object ThoughtsDraftsShapes {
    val Card = RoundedCornerShape(4.dp)
    val Panel = RoundedCornerShape(3.dp)
    val Control = RoundedCornerShape(18.dp)
    val Search = RoundedCornerShape(12.dp)
    val Header = RoundedCornerShape(2.dp)
    val Vault = RoundedCornerShape(3.dp)
}

val ThoughtsDraftsMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(18.dp)
)
