package com.marufallammahim.thoughtsdrafts.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Shared motion timings for the paper-cutout interaction language.
 * Compose animations automatically honor the system animator duration scale.
 */
object MotionSpecs {
    const val PressMillis = 100
    const val ChipMillis = 150
    const val SearchMillis = 120
    const val WaveformMillis = 90
    const val PageMillis = 170
    const val PageOffsetDivisor = 24
    const val VaultRevealMillis = 220
    const val SecurityHideMillis = 0
    const val PressScale = 0.97f
    const val SelectedScale = 1.03f
    const val NavigationScale = 1.08f
}

/** A quiet physical press with a short haptic tick, gated by the persisted preference. */
@Composable
fun Modifier.paperPress(
    hapticsEnabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionSpecs.PressScale else 1f,
        animationSpec = if (pressed) tween(MotionSpecs.PressMillis) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "paper-press-scale"
    )
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pressed, hapticsEnabled) {
        if (pressed && hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/** A restrained 1.03x pop for selected filter/priority chips. */
@Composable
fun Modifier.calmSelectionPop(selected: Boolean): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (selected) MotionSpecs.SelectedScale else 1f,
        animationSpec = tween(MotionSpecs.ChipMillis),
        label = "paper-selection-pop"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}
