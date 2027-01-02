package com.marufallammahim.thoughtsdrafts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette
import kotlin.math.sin

@Composable
fun PaperZineHeader(modifier: Modifier = Modifier) {
    val colors = LocalThoughtsDraftsColors.current
    val sheet = if (colors.isAmoled) PaperPalette.ZineAmoledSurface else PaperPalette.ZineIvory
    val ink = if (colors.isAmoled) PaperPalette.ZineCream else PaperPalette.ZineInk
    val stamp = if (colors.isAmoled) Color(0xFF22231E) else Color(0xFFFFFDF6)
    val stampInk = if (colors.isAmoled) PaperPalette.ZineCream else PaperPalette.ZineInk

    Box(modifier.fillMaxWidth().height(60.dp)) {
        Box(
            Modifier.fillMaxSize()
                .offset(x = (-1.5).dp, y = 2.dp)
                .rotate(-0.8f)
                .background(PaperPalette.ZineCoral, RoundedCornerShape(3.dp))
        )
        Box(
            Modifier.fillMaxSize()
                .paperCutoutShadow()
                .drawWithCache {
                    val step = 9.dp.toPx()
                    val depth = 1.9.dp.toPx()
                    val path = Path().apply {
                        moveTo(0f, depth)
                        var x = 0f
                        var index = 0
                        while (x < size.width) {
                            x = (x + step).coerceAtMost(size.width)
                            val jitter = sin(index * 12.9898f) * .35f + sin(index * 4.1414f) * .22f
                            lineTo(x, depth + jitter * depth)
                            index++
                        }
                        lineTo(size.width, size.height - depth)
                        x = size.width
                        index = 0
                        while (x > 0f) {
                            x = (x - step).coerceAtLeast(0f)
                            val jitter = sin(index * 7.233f) * .35f + sin(index * 2.417f) * .22f
                            lineTo(x, size.height - depth + jitter * depth)
                            index++
                        }
                        close()
                    }
                    onDrawBehind {
                        drawPath(path, sheet)
                        drawPath(path, if (colors.isAmoled) PaperPalette.ZineCoral.copy(alpha = .45f) else PaperPalette.ZineInk.copy(alpha = .10f), style = Stroke(1.dp.toPx()))
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(38.dp).rotate(-1.2f)
                        .background(stamp, RoundedCornerShape(3.dp))
                        .border(1.dp, stampInk.copy(alpha = .18f), RoundedCornerShape(3.dp))
                        .semantics { contentDescription = "ThoughtsDrafts brand mark" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(22.dp)) {
                        val nib = Path().apply {
                            moveTo(size.width * .34f, size.height * .12f)
                            quadraticTo(size.width * .50f, size.height * .04f, size.width * .66f, size.height * .12f)
                            lineTo(size.width * .58f, size.height * .61f)
                            lineTo(size.width * .50f, size.height * .84f)
                            lineTo(size.width * .42f, size.height * .61f)
                            close()
                        }
                        drawPath(nib, stampInk)
                        drawLine(
                            stamp,
                            androidx.compose.ui.geometry.Offset(size.width * .50f, size.height * .20f),
                            androidx.compose.ui.geometry.Offset(size.width * .50f, size.height * .72f),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawCircle(stamp, size.width * .035f, androidx.compose.ui.geometry.Offset(size.width * .50f, size.height * .70f))
                        val spark = Path().apply {
                            moveTo(size.width * .83f, size.height * .03f)
                            lineTo(size.width * .88f, size.height * .18f)
                            lineTo(size.width * .98f, size.height * .23f)
                            lineTo(size.width * .88f, size.height * .28f)
                            lineTo(size.width * .83f, size.height * .43f)
                            lineTo(size.width * .78f, size.height * .28f)
                            lineTo(size.width * .68f, size.height * .23f)
                            lineTo(size.width * .78f, size.height * .18f)
                            close()
                        }
                        drawPath(spark, stampInk)
                    }
                    Canvas(Modifier.matchParentSize().padding(3.dp)) {
                        val dash = floatArrayOf(2.dp.toPx(), 2.dp.toPx())
                        drawRoundRect(
                            color = stampInk.copy(alpha = .18f),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                            style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(dash))
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "ThoughtsDrafts",
                        color = ink,
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        "Pocket Paper",
                        color = ink.copy(alpha = .68f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        letterSpacing = .4.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
        Canvas(
            Modifier.align(Alignment.TopEnd).offset(x = (-5).dp, y = (-3).dp)
                .size(36.dp, 12.dp).rotate(26f)
        ) {
            val tape = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width - 3.dp.toPx(), 0f)
                lineTo(size.width, 2.dp.toPx())
                lineTo(size.width - 2.dp.toPx(), 4.dp.toPx())
                lineTo(size.width, 6.dp.toPx())
                lineTo(size.width - 3.dp.toPx(), 8.dp.toPx())
                lineTo(size.width - 1.dp.toPx(), size.height)
                lineTo(0f, size.height)
                lineTo(2.dp.toPx(), size.height - 3.dp.toPx())
                lineTo(0f, size.height - 6.dp.toPx())
                close()
            }
            drawPath(tape, PaperPalette.ZineMustard.copy(alpha = .82f))
        }
    }
}
