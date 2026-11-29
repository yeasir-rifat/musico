package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Smooth micro-interactions shared across the app: a soft spring press-down on anything tappable,
 * a pop when a toggle turns on, and a quick crossfade for glyph swaps (play ⇄ pause).
 */

/** Scales the element down while [source] is pressed and springs it back on release. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by source.collectIsPressedAsState()
    // Reduced motion keeps the ripple and drops the shrink.
    val scale by animateFloatAsState(
        if (pressed && !MusicoMotion.reduced) pressedScale else 1f,
        MusicoMotion.PressSpring,
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** [clickable] with the same ripple, plus the [pressScale] spring. */
@Composable
fun Modifier.bounceClickable(
    enabled: Boolean = true,
    role: Role? = null,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressScale(source, pressedScale)
        .clickable(interactionSource = source, indication = LocalIndication.current, enabled = enabled, role = role, onClick = onClick)
}

/** [toggleable] with the same ripple, plus the [pressScale] spring. */
@Composable
fun Modifier.bounceToggleable(
    value: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    pressedScale: Float = 0.9f,
    onValueChange: (Boolean) -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressScale(source, pressedScale)
        .toggleable(value = value, interactionSource = source, indication = LocalIndication.current, enabled = enabled, role = role, onValueChange = onValueChange)
}

/** A little overshoot pop each time [on] flips to true (not on first composition). */
@Composable
fun Modifier.popOnChecked(on: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(on) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (on && !MusicoMotion.reduced) {
            scale.snapTo(0.7f)
            scale.animateTo(1f, MusicoMotion.PopSpring)
        } else {
            // A pop cut short by an untoggle must not leave the glyph shrunken.
            scale.snapTo(1f)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Crossfades between two states of a glyph (e.g. play ⇄ pause) instead of cutting. */
@Composable
fun <T> GlyphSwap(state: T, content: @Composable (T) -> Unit) {
    Crossfade(targetState = state, animationSpec = MusicoMotion.move(MusicoMotion.Quick), label = "glyphSwap") { content(it) }
}

/**
 * A light haptic tick for a state the user just flipped (a like, shuffle, repeat). Returns the function to call
 * from the change handler, so it fires for a tap and never for a state that changed on its own. The OS decides
 * whether it is felt: with the system's touch feedback off, nothing happens.
 */
@Composable
fun rememberToggleTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return remember(haptics) { { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
}

/**
 * The one place that decides what Musico feels like under the finger. Gestures and controls ask for a
 * [tick] and never pick a haptic type themselves, so the whole app can be re-tuned here. The OS decides
 * whether it is felt: with the system's touch feedback off, nothing happens.
 */
@Stable
class MusicoHaptics internal constructor(private val feedback: HapticFeedback) {
    /** A light tick: a threshold crossed, a scrub grabbed, a button that changed what is playing. */
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

@Composable
fun rememberMusicoHaptics(): MusicoHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { MusicoHaptics(feedback) }
}

/**
 * A skip or seek button's reply to a tap: a [tick] and a short shove [direction] (-1 = left, 1 = right)
 * that springs back, so the glyph visibly "goes" where it points. Apply [nudge] to the button, call [fire]
 * from its click. Reduced motion keeps the tick and drops the shove.
 */
@Stable
class Nudge internal constructor(
    private val scope: CoroutineScope,
    private val haptics: MusicoHaptics,
    private val direction: Float,
    private val distancePx: Float,
) {
    internal val x = Animatable(0f)

    fun fire() {
        haptics.tick()
        if (MusicoMotion.reduced) return
        scope.launch {
            x.animateTo(direction * distancePx, MusicoMotion.exit(MusicoMotion.Instant))
            x.animateTo(0f, MusicoMotion.PressSpring)
        }
    }
}

@Composable
fun rememberNudge(direction: Float, distance: Dp = 5.dp): Nudge {
    val scope = rememberCoroutineScope()
    val haptics = rememberMusicoHaptics()
    val distancePx = with(LocalDensity.current) { distance.toPx() }
    return remember(scope, haptics, direction, distancePx) { Nudge(scope, haptics, direction, distancePx) }
}

/** Moves the element by the [Nudge]'s current shove. Read at draw time, so it never recomposes. */
fun Modifier.nudge(nudge: Nudge): Modifier = graphicsLayer { translationX = nudge.x.value }
