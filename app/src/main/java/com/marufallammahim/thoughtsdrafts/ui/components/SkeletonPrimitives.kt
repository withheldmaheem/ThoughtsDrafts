package com.marufallammahim.thoughtsdrafts.ui.components

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    color: Color? = null,
    cornerRadius: Dp = 6.dp,
    animate: Boolean = true
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f
        }.getOrDefault(false)
    }
    val base = color ?: LocalThoughtsDraftsColors.current.border.copy(alpha = .38f)
    val shape = RoundedCornerShape(cornerRadius)
    if (animate && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "skeleton-pulse")
        val alpha by transition.animateFloat(
            initialValue = .42f,
            targetValue = .82f,
            animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
            label = "skeleton-alpha"
        )
        Spacer(modifier.graphicsLayer { this.alpha = alpha }.clip(shape).background(base))
    } else {
        Spacer(modifier.clip(shape).background(base))
    }
}

@Composable
fun SkeletonRows(
    count: Int = 4,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val colors = LocalThoughtsDraftsColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count.coerceIn(1, 8)) { index ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBlock(Modifier.width(42.dp).height(42.dp), color = colors.border.copy(alpha = .42f), animate = animate)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(if (index % 2 == 0) .72f else .58f).height(13.dp), animate = animate)
                    SkeletonBlock(Modifier.fillMaxWidth(.94f).height(10.dp), color = colors.border.copy(alpha = .28f), animate = animate)
                }
            }
        }
    }
}
