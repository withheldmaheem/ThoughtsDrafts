package com.marufallammahim.thoughtsdrafts.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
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
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalHapticsEnabled

/** Motion timings shared by navigation, cards, editor and transient feedback. */
object MotionSpecs {
    const val PressMillis = 110
    const val ChipMillis = 150
    const val SearchMillis = 120
    const val WaveformMillis = 90
    const val PageMillis = 170
    const val PageOffsetDivisor = 24
    const val EditorModeMillis = 180
    const val FabExpandMillis = 180
    const val CheckboxMillis = 180
    const val ColorMillis = 220
    const val PaperBgMillis = 250
    const val MenuMillis = 150
    const val StaggerStepMillis = 35L
    const val ShakeMillis = 140
    const val ChecklistDelayMillis = 200L
    const val CounterMillis = 180
    const val PinStampMillis = 200
    const val VaultRevealMillis = 220
    const val SecurityHideMillis = 0
    const val UndoSnackbarMillis = 5_000L
    const val PressScale = 0.97f
    const val SelectedScale = 1.03f
    const val NavigationScale = 1.06f

    val TactileSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val SlideSpring = spring<Dp>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
}

@Composable
fun Modifier.paperPress(
    hapticsEnabled: Boolean? = null,
    onPressState: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) MotionSpecs.PressScale else 1f,
        animationSpec = if (pressed) tween(MotionSpecs.PressMillis) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "paper-press"
    )
    val haptics = LocalHapticFeedback.current
    val effectiveHaptics = hapticsEnabled ?: LocalHapticsEnabled.current
    LaunchedEffect(pressed, effectiveHaptics) {
        onPressState?.invoke(pressed)
        if (pressed && effectiveHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    return graphicsLayer { scaleX = scale; scaleY = scale }.clickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick
    )
}

@Composable
fun Modifier.calmSelectionPop(selected: Boolean): Modifier {
    val scale by animateFloatAsState(
        if (selected) MotionSpecs.SelectedScale else 1f,
        animationSpec = tween(MotionSpecs.ChipMillis),
        label = "chip-pop"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun Modifier.navSelectionScale(selected: Boolean): Modifier {
    val scale by animateFloatAsState(
        if (selected) MotionSpecs.NavigationScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav-selection-scale"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}


/** A shared, preference-aware text-handle haptic tick for deliberate micro-interactions. */
@Composable
fun rememberHapticTick(): () -> Unit {
    val enabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    return remember(enabled, haptics) {
        {
            if (enabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

/** A short, bounded shake cue. Trigger zero is intentionally inert. */
@Composable
fun Modifier.subtleShake(trigger: Int): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger != 0) {
            offset.snapTo(0f)
            val segment = (MotionSpecs.ShakeMillis / 5).coerceAtLeast(1)
            offset.animateTo(-8f, tween(segment))
            offset.animateTo(8f, tween(segment))
            offset.animateTo(-5f, tween(segment))
            offset.animateTo(5f, tween(segment))
            offset.animateTo(0f, tween(segment))
        }
    }
    return graphicsLayer { translationX = offset.value }
}
