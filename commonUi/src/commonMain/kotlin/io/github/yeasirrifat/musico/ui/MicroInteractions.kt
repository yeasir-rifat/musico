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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

/**
 * Smooth micro-interactions shared across the app: a soft spring press-down on anything tappable,
 * a pop when a toggle turns on, and a quick crossfade for glyph swaps (play ⇄ pause).
 */

private val PressSpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)

/** Scales the element down while [source] is pressed and springs it back on release. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.94f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, PressSpring, label = "pressScale")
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
        if (on) {
            scale.snapTo(0.7f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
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
    Crossfade(targetState = state, animationSpec = tween(160), label = "glyphSwap") { content(it) }
}
