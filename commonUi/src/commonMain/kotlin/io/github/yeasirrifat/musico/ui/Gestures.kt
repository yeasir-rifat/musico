package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * YouTube's double-tap seek: double-tap the left or right half of the video to jump 10 s back or forward;
 * while the pulse is showing, every further single tap keeps seeking, and the count ("20 sec", "30 sec")
 * grows. [SeekPulseOverlay] draws the feedback.
 */
@Stable
internal class SeekPulse(
    private val scope: CoroutineScope,
    private val onTick: () -> Unit,
    private val onSeek: (forward: Boolean) -> Unit,
) {
    var forward by mutableStateOf(true)
        private set
    var taps by mutableIntStateOf(0)
        private set
    val alpha = Animatable(0f)
    val bump = Animatable(1f)
    private var hide: Job? = null

    val active: Boolean get() = taps > 0

    fun fire(toForward: Boolean) {
        taps = if (active && forward == toForward) taps + 1 else 1
        forward = toForward
        onTick()
        onSeek(toForward)
        hide?.cancel()
        hide = scope.launch {
            launch {
                bump.snapTo(0.85f)
                bump.animateTo(1f, MusicoMotion.PressSpring)
            }
            alpha.snapTo(1f)
            delay(650)
            alpha.animateTo(0f, MusicoMotion.exit(MusicoMotion.Standard))
            taps = 0
        }
    }
}

@Composable
internal fun rememberSeekPulse(onSeek: (forward: Boolean) -> Unit): SeekPulse {
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onSeek)
    val haptics = rememberMusicoHaptics()
    return remember(scope, haptics) { SeekPulse(scope, haptics::tick) { latest(it) } }
}

/** Single tap runs [onTap] (or keeps seeking while a pulse shows); a double tap seeks by the half that was hit. */
internal fun Modifier.doubleTapSeek(pulse: SeekPulse, onTap: () -> Unit): Modifier = pointerInput(pulse) {
    detectTapGestures(
        onTap = { at -> if (pulse.active) pulse.fire(at.x > size.width / 2f) else onTap() },
        onDoubleTap = { at -> pulse.fire(at.x > size.width / 2f) },
    )
}

/** The pulse itself: a tinted half-disc on the tapped side with an arrow and "N sec". */
@Composable
internal fun BoxScope.SeekPulseOverlay(pulse: SeekPulse, stepSeconds: Int = 10) {
    val a = pulse.alpha.value
    if (a <= 0f || !pulse.active) return
    val forward = pulse.forward
    Box(
        Modifier
            .align(if (forward) Alignment.CenterEnd else Alignment.CenterStart)
            .fillMaxWidth(0.4f)
            .fillMaxHeight()
            .graphicsLayer { alpha = a }
            .background(
                Color.White.copy(alpha = 0.14f),
                if (forward) RoundedCornerShape(topStartPercent = 100, bottomStartPercent = 100)
                else RoundedCornerShape(topEndPercent = 100, bottomEndPercent = 100),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.graphicsLayer {
                scaleX = pulse.bump.value
                scaleY = pulse.bump.value
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                if (forward) Icons.Default.FastForward else Icons.Default.FastRewind,
                null,
                Modifier.size(32.dp),
                tint = Color.White,
            )
            Text(
                "${pulse.taps * stepSeconds} sec",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
            )
        }
    }
}

/**
 * Swipe up on the mini player to open the full player: the mirror of swiping the full player down.
 * It only watches (never consumes), so taps, the sideways skip and the downward dismiss all keep
 * working; it fires once per gesture when the finger has travelled [thresholdDp] mostly upward.
 */
@Composable
internal fun Modifier.swipeUpToExpand(
    onExpand: () -> Unit,
    enabled: Boolean = true,
    thresholdDp: Int = 36,
): Modifier {
    if (!enabled) return this
    val expand by rememberUpdatedState(onExpand)
    val haptics = rememberMusicoHaptics()
    return pointerInput(Unit) {
        val threshold = thresholdDp.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var dx = 0f
            var dy = 0f
            var fired = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val delta = change.positionChange()
                dx += delta.x
                dy += delta.y
                if (!fired && dy < -threshold && abs(dy) > abs(dx) * 1.5f) {
                    fired = true
                    haptics.tick()
                    expand()
                }
            }
        }
    }
}

/**
 * The player sheet being pulled up from the mini player. [fraction] is how far it has risen
 * (0 = docked, 1 = fully open), [dragging] is true while the finger is down, and [verdict] is the
 * release: true opens the sheet, false drops it back. The full player reads all three.
 */
@Stable
class SheetRise {
    var heightPx by mutableFloatStateOf(0f)
    var fraction by mutableFloatStateOf(0f)
    var dragging by mutableStateOf(false)
    var verdict by mutableStateOf<Boolean?>(null)

    fun reset() {
        fraction = 0f
        dragging = false
        verdict = null
    }
}

/**
 * Drag the mini player up and the full player follows the finger one to one; let go past a quarter
 * of the screen (or with a flick) and it opens, otherwise it drops back. Like [swipeUpToExpand] it
 * starts only on a mostly vertical upward drag, so taps and the sideways skip are untouched.
 */
@Composable
internal fun Modifier.dragUpToExpand(rise: SheetRise, onStart: () -> Unit, enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val start by rememberUpdatedState(onStart)
    val haptics = rememberMusicoHaptics()
    return pointerInput(rise) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val tracker = VelocityTracker()
            // True while the sheet is past the point where letting go opens it: a tick each way, like a detent.
            var armed = false
            tracker.addPosition(down.uptimeMillis, down.position)
            var dx = 0f
            var dy = 0f
            var driving = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                tracker.addPosition(change.uptimeMillis, change.position)
                if (!change.pressed) break
                val delta = change.positionChange()
                dx += delta.x
                dy += delta.y
                if (!driving && rise.verdict == null && dy < -viewConfiguration.touchSlop && abs(dy) > abs(dx) * 1.5f) {
                    driving = true
                    rise.fraction = 0f
                    rise.dragging = true
                    start()
                }
                if (driving) {
                    change.consume()
                    rise.fraction = (-dy / rise.heightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val past = rise.fraction > RiseOpenFraction
                    if (past != armed) {
                        armed = past
                        haptics.tick()
                    }
                }
            }
            if (driving) {
                val flick = tracker.calculateVelocity().y < -900f
                rise.dragging = false
                rise.verdict = rise.fraction > RiseOpenFraction || flick
            }
        }
    }
}

/**
 * Swipe a row sideways to skip, with the row following the finger: a flick left goes to the next item and a
 * flick right to the previous one (YouTube Music's mini-player). The row slides off, the new item slides in
 * from the other side. A vertical drag is left to the parent's gestures.
 */
@Composable
internal fun Modifier.swipeToSkip(
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val commit = with(density) { 72.dp.toPx() }
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val haptics = rememberMusicoHaptics()
    return this
        .graphicsLayer {
            translationX = offset.value
            alpha = 1f - (abs(offset.value) / (size.width.coerceAtLeast(1f) * 1.2f)).coerceIn(0f, 0.6f)
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var dx = 0f
                var dy = 0f
                var dragging = false
                // True while the row is past the point where letting go skips: a tick each way, like a detent.
                var armed = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val delta = change.positionChange()
                    dx += delta.x
                    dy += delta.y
                    if (!dragging && abs(dx) > viewConfiguration.touchSlop && abs(dx) > abs(dy) * 1.5f) dragging = true
                    if (dragging) {
                        change.consume()
                        scope.launch { offset.snapTo(rubber(dx, commit)) }
                        val past = abs(dx) >= commit
                        if (past != armed) {
                            armed = past
                            haptics.tick()
                        }
                    } else if (abs(dy) > viewConfiguration.touchSlop && abs(dy) > abs(dx)) {
                        break
                    }
                }
                scope.launch {
                    val width = size.width.toFloat()
                    when {
                        dragging && dx <= -commit -> { slideOut(offset, -width); next(); slideIn(offset, width) }
                        dragging && dx >= commit -> { slideOut(offset, width); previous(); slideIn(offset, -width) }
                        else -> offset.animateTo(0f, MusicoMotion.SettleSpring)
                    }
                }
            }
        }
}

/** How far (as a fraction of the screen) the player sheet must be pulled up for a release to open it. */
private const val RiseOpenFraction = 0.22f

private fun rubber(dx: Float, commit: Float): Float = dx * (1f - 0.35f * (abs(dx) / (abs(dx) + commit * 3f)))

private suspend fun slideOut(offset: Animatable<Float, *>, to: Float) = offset.animateTo(to, MusicoMotion.exit(MusicoMotion.Instant))

private suspend fun slideIn(offset: Animatable<Float, *>, from: Float) {
    offset.snapTo(from * 0.35f)
    offset.animateTo(0f, MusicoMotion.LandSpring)
}
