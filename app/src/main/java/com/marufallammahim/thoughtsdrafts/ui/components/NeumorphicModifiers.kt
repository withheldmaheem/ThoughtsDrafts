package com.marufallammahim.thoughtsdrafts.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette

/** Manila folder silhouette with a raised tab and subtly layered flap. */
object FolderTabShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val tab = with(density) { 8.dp.toPx() }
        val radius = with(density) { 16.dp.toPx() }
        val path = Path().apply {
            moveTo(0f, tab + radius)
            quadraticTo(0f, tab, radius, tab)
            lineTo(size.width * .38f, tab)
            quadraticTo(size.width * .42f, tab, size.width * .45f, tab * .45f)
            quadraticTo(size.width * .48f, 0f, size.width * .53f, 0f)
            lineTo(size.width * .78f, 0f)
            quadraticTo(size.width * .82f, 0f, size.width * .82f, tab)
            lineTo(size.width - radius, tab)
            quadraticTo(size.width, tab, size.width, tab + radius)
            lineTo(size.width, size.height - radius)
            quadraticTo(size.width, size.height, size.width - radius, size.height)
            lineTo(radius, size.height)
            quadraticTo(0f, size.height, 0f, size.height - radius)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Apply before background(...): drawBehind must remain behind the surface fill. */
@Composable
fun Modifier.softExtruded(enabled: Boolean = true, cornerRadius: Dp = 3.dp): Modifier {
    val colors = LocalThoughtsDraftsColors.current
    if (!enabled) return this
    return drawWithCache {
        val radius = CornerRadius(cornerRadius.toPx())
        val dx = 2.dp.toPx()
        val dy = 3.dp.toPx()
        onDrawBehind {
            if (colors.isAmoled) {
                drawRoundRect(colors.border, cornerRadius = radius, style = Stroke(1.dp.toPx()))
            } else {
                drawRoundRect(colors.shadowDark.copy(alpha = if (colors.canvas == PaperPalette.LightCanvas) .22f else .38f),
                    topLeft = Offset(dx, dy), size = Size(size.width, size.height), cornerRadius = radius)
                drawRoundRect(colors.shadowLight.copy(alpha = if (colors.canvas == PaperPalette.LightCanvas) .38f else .65f),
                    topLeft = Offset(-1.5.dp.toPx(), -1.5.dp.toPx()),
                    size = Size(size.width, size.height), cornerRadius = radius)
            }
        }
    }
}

@Composable
fun Modifier.softRecessed(enabled: Boolean = true, cornerRadius: Dp = 12.dp): Modifier {
    val colors = LocalThoughtsDraftsColors.current
    if (!enabled) return this
    return drawWithCache {
        val radius = CornerRadius(cornerRadius.toPx())
        val inset = 1.dp.toPx()
        onDrawWithContent {
            drawContent()
            if (!colors.isAmoled) {
                drawRoundRect(colors.shadowDark.copy(alpha = .24f), topLeft = Offset(inset, inset),
                    size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((radius.x - inset).coerceAtLeast(0f)), style = Stroke(1.dp.toPx()))
                drawRoundRect(Color.White.copy(alpha = .62f), cornerRadius = radius, style = Stroke(1.dp.toPx()))
            }
        }
    }
}

@Composable
fun Modifier.tornPaperHeader(paper: Color = Color(0xFFFAF9F5), ink: Color = PaperPalette.Ink): Modifier {
    val colors = LocalThoughtsDraftsColors.current
    return drawWithCache {
        val path = Path().apply {
            moveTo(0f, size.height * .08f)
            var x = 0f
            while (x < size.width) {
                x += size.width / 24f
                lineTo(x, (if ((x / (size.width / 24f)).toInt() % 2 == 0) .02f else .065f) * size.height)
            }
            lineTo(size.width, size.height * .12f)
            var y = size.height * .12f
            while (y < size.height) {
                y += size.height / 18f
                lineTo(size.width - (if ((y / (size.height / 18f)).toInt() % 2 == 0) 0f else size.width * .018f), y)
            }
            var bx = size.width
            while (bx > 0f) {
                bx -= size.width / 24f
                lineTo(bx, size.height * (if ((bx / (size.width / 24f)).toInt() % 2 == 0) .94f else .985f))
            }
            lineTo(0f, size.height * .9f)
            close()
        }
        onDrawBehind {
            if (!colors.isAmoled) translate(top = 3.dp.toPx()) { drawPath(path, Color.Black.copy(alpha = .12f)) }
            drawPath(path, paper)
            drawPath(path, ink.copy(alpha = .08f), style = Stroke(1.dp.toPx()))
        }
    }
}

enum class TapeAnchor { TopStart, TopCenter, TopEnd, BottomEnd }

fun Modifier.maskingTape(
    color: Color = PaperPalette.Tape,
    angleDegrees: Float = -7f,
    widthFraction: Float = .25f,
    anchor: TapeAnchor = TapeAnchor.TopCenter
): Modifier = drawWithCache {
    val tapeWidth = size.width * widthFraction.coerceIn(.08f, .8f)
    val tapeHeight = 13.dp.toPx()
    val tape = Path().apply {
        moveTo(0f, tapeHeight * .08f)
        var x = 0f
        while (x < tapeWidth) {
            x += 3.dp.toPx()
            lineTo(x, if ((x / (3.dp.toPx())).toInt() % 2 == 0) 0f else tapeHeight * .08f)
        }
        lineTo(tapeWidth, tapeHeight * .92f)
        var bx = tapeWidth
        while (bx > 0f) {
            bx -= 3.dp.toPx()
            lineTo(bx, if ((bx / (3.dp.toPx())).toInt() % 2 == 0) tapeHeight else tapeHeight * .92f)
        }
        close()
    }
    val left = when (anchor) {
        TapeAnchor.TopStart -> -tapeWidth * .18f
        TapeAnchor.TopCenter -> (size.width - tapeWidth) / 2f
        TapeAnchor.TopEnd, TapeAnchor.BottomEnd -> size.width - tapeWidth * .82f
    }
    val top = when (anchor) {
        TapeAnchor.TopStart, TapeAnchor.TopEnd -> -tapeHeight * .25f
        TapeAnchor.TopCenter -> -tapeHeight * .35f
        TapeAnchor.BottomEnd -> size.height - tapeHeight * .75f
    }
    val pivot = Offset(left + tapeWidth / 2f, top + tapeHeight / 2f)
    onDrawBehind {
        rotate(angleDegrees, pivot = pivot) {
            translate(left = left, top = top) {
                drawPath(tape, color)
                drawPath(tape, Color.White.copy(alpha = .35f), style = Stroke(.5.dp.toPx()))
            }
        }
    }
}

fun Modifier.dotGridBackground(color: Color = Color(0x2462625D), spacing: Dp = 14.dp, radius: Dp = .85.dp): Modifier = drawWithCache {
    val step = spacing.toPx().coerceAtLeast(2.dp.toPx())
    val dot = radius.toPx()
    onDrawBehind {
        var y = step / 2f
        while (y < size.height) { var x = step / 2f; while (x < size.width) { drawCircle(color, dot, Offset(x, y)); x += step }; y += step }
    }
}

fun Modifier.halftoneOverlay(color: Color = PaperPalette.Ink.copy(alpha = .06f), spacing: Dp = 5.dp, radius: Dp = .55.dp): Modifier = drawWithCache {
    val step = spacing.toPx()
    val dot = radius.toPx()
    val corner = Path().apply { moveTo(size.width * .58f, size.height); lineTo(size.width, size.height); lineTo(size.width, size.height * .55f); close() }
    onDrawWithContent {
        drawContent()
        clipPath(corner) {
            var y = size.height * .58f
            while (y < size.height) { var x = size.width * .58f; while (x < size.width) { drawCircle(color, dot, Offset(x, y)); x += step }; y += step }
        }
    }
}



@Composable
fun PaperPillToggle(checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val offset by animateDpAsState(if (checked) 22.dp else 3.dp, animationSpec = spring(), label = "paper-pill-toggle")
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).paperPress(onClick = { onChecked(!checked) }),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Box(
            Modifier.size(42.dp, 22.dp)
                .background(if (checked) colors.teal else if (colors.isAmoled) colors.surface else Color(0xFFB9B29E), RoundedCornerShape(50))
                .then(if (colors.isAmoled && !checked) Modifier.border(1.dp, colors.border, RoundedCornerShape(50)) else Modifier),
            contentAlignment = androidx.compose.ui.Alignment.CenterStart
        ) {
            Box(Modifier.padding(start = offset).size(16.dp).background(if (colors.isAmoled) PaperPalette.AmoledInk else Color(0xFFFAF9F5), CircleShape))
        }
    }
}


/** Low, warm paper shadow for the compact zine masthead. */
fun Modifier.paperCutoutShadow(): Modifier = graphicsLayer {
    shadowElevation = 4.dp.toPx()
    shape = RoundedCornerShape(3.dp)
    clip = false
    ambientShadowColor = Color(0x1F1F1C)
    spotShadowColor = Color(0x1F1F1C)
}
