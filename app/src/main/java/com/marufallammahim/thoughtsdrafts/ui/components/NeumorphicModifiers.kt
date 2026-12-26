package com.marufallammahim.thoughtsdrafts.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroked
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette

@Composable
fun Modifier.softExtruded(
    enabled: Boolean = true,
    cornerRadius: Dp = 8.dp
): Modifier {
    val colors = LocalThoughtsDraftsColors.current
    if (!enabled) return this
    return drawBehind {
        val radius = CornerRadius(cornerRadius.toPx())
        if (colors.isAmoled) {
            drawRoundRect(
                color = colors.border,
                cornerRadius = radius,
                style = Stroke(width = 1.dp.toPx())
            )
        } else {
            val offset = 2.dp.toPx()
            val rectSize = Size(size.width, size.height)
            drawRoundRect(
                color = colors.shadowDark.copy(alpha = 0.12f),
                topLeft = Offset(offset * 1.5f, offset * 1.5f),
                size = rectSize,
                cornerRadius = radius
            )
            drawRoundRect(
                color = colors.shadowDark.copy(alpha = 0.10f),
                topLeft = Offset(offset, offset),
                size = rectSize,
                cornerRadius = radius
            )
            drawRoundRect(
                color = colors.shadowLight.copy(alpha = 0.55f),
                topLeft = Offset(-offset, -offset),
                size = rectSize,
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun Modifier.softRecessed(
    enabled: Boolean = true,
    cornerRadius: Dp = 10.dp
): Modifier {
    val colors = LocalThoughtsDraftsColors.current
    if (!enabled) return this
    return drawBehind {
        val radius = CornerRadius(cornerRadius.toPx())
        if (colors.isAmoled) {
            drawRoundRect(
                color = colors.border,
                cornerRadius = radius,
                style = Stroke(width = 1.dp.toPx())
            )
        } else {
            val inset = 1.dp.toPx()
            drawRoundRect(
                color = colors.shadowDark.copy(alpha = 0.22f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = radius
            )
            drawRoundRect(
                color = colors.shadowLight.copy(alpha = 0.48f),
                topLeft = Offset(-inset, -inset),
                size = Size(size.width, size.height),
                cornerRadius = radius
            )
        }
    }
}

fun Modifier.tornPaperHeader(
    paper: Color = Color(0xFFFFFEF8),
    ink: Color = PaperPalette.Ink
): Modifier = drawWithCache {
    val headerPath = Path().apply {
        moveTo(0f, size.height * 0.08f)
        lineTo(size.width * 0.12f, 0f)
        lineTo(size.width * 0.29f, size.height * 0.035f)
        lineTo(size.width * 0.48f, 0f)
        lineTo(size.width * 0.68f, size.height * 0.045f)
        lineTo(size.width * 0.87f, 0f)
        lineTo(size.width, size.height * 0.08f)
        lineTo(size.width * 0.985f, size.height * 0.88f)
        lineTo(size.width * 0.78f, size.height)
        lineTo(size.width * 0.56f, size.height * 0.96f)
        lineTo(size.width * 0.34f, size.height)
        lineTo(size.width * 0.13f, size.height * 0.95f)
        lineTo(size.width * 0.02f, size.height)
        close()
    }
    onDrawBehind {
        drawPath(headerPath, paper)
        drawPath(
            headerPath,
            color = ink.copy(alpha = 0.08f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

fun Modifier.maskingTape(
    color: Color = PaperPalette.Tape,
    angleDegrees: Float = -7f,
    widthFraction: Float = 0.25f
): Modifier = drawWithCache {
    val tapeWidth = size.width * widthFraction.coerceIn(0.08f, 0.8f)
    val tapeHeight = 13.dp.toPx()
    onDrawBehind {
        rotate(angleDegrees, pivot = Offset(size.width / 2f, tapeHeight / 2f)) {
            drawRect(
                color = color,
                topLeft = Offset((size.width - tapeWidth) / 2f, 0f),
                size = Size(tapeWidth, tapeHeight)
            )
        }
    }
}

fun Modifier.dotGridBackground(
    color: Color = PaperPalette.MutedInk.copy(alpha = 0.22f),
    spacing: Dp = 9.dp,
    radius: Dp = 0.65.dp
): Modifier = drawWithCache {
    val step = spacing.toPx().coerceAtLeast(2.dp.toPx())
    val dotRadius = radius.toPx()
    onDrawBehind {
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color, dotRadius, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

fun Modifier.halftoneOverlay(
    color: Color = PaperPalette.Ink.copy(alpha = 0.035f),
    spacing: Dp = 5.dp,
    radius: Dp = 0.55.dp
): Modifier = drawWithCache {
    val step = spacing.toPx().coerceAtLeast(2.dp.toPx())
    val dotRadius = radius.toPx()
    onDrawWithContent {
        drawContent()
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color, dotRadius, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}
