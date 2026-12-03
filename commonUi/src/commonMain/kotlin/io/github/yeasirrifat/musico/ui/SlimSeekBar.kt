package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.yeasirrifat.musico.player.SkipSegment
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** How long the bar holds a chosen spot while waiting for playback to reach it, and how close counts as reached. */
private const val GlideHoldMs = 700L
private const val GlideCaughtUp = 0.02f

/** Amber marks on the seek track — contrast against the orange fill, like the legacy skip overlay. */
val DefaultSkipSegmentColor = Color(0xFFFFC107)

fun skipSegmentFractions(segments: List<SkipSegment>, durationMs: Long): List<Pair<Float, Float>> {
    if (durationMs <= 0L || segments.isEmpty()) return emptyList()
    return segments.map { seg ->
        val start = (seg.startMs.toFloat() / durationMs).coerceIn(0f, 1f)
        val endMs = seg.startMs + seg.lengthMs
        val end = if (endMs >= durationMs - 1_000L) {
            1f
        } else {
            (endMs.toFloat() / durationMs).coerceIn(0f, 1f)
        }
        start to end
    }
}

/** What a screen reader says for a [SlimSeekBar]: [label] names it, [value] says in words where it
 *  stands. Focused, the left/right arrow keys move it by [keyStep] of its length. */
class SliderA11y(val label: String?, val value: String, val keyStep: Float)

/**
 * The app's slim seek bar, built from scratch: the M3 `Slider`'s internal layout does not center
 * its thumb/track slots inside a height-constrained row — the thumb clips into a floating dot and
 * the bar sits off the row's centerline. Here the track and thumb are children of ONE CenterStart
 * box, so everything sits on the centerline by construction, at any [barHeight].
 *
 * Tap seeks. A drag scrubs — the shown position holds locally so the live tick doesn't fight the
 * thumb — and [onSeek] fires ONCE on release (a cancelled drag discards), so scrubbing never
 * floods the engine with intermediate seeks.
 */
@Composable
fun SlimSeekBar(
    fraction: Float,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    trackColor: Color,
    modifier: Modifier = Modifier,
    fillColor: Color = DesignColors.Accent,
    bufferedFraction: Float = 0f,
    bufferedColor: Color = fillColor.copy(alpha = 0.35f),
    thumbColor: Color = DesignColors.Accent,
    thumbSize: Dp = 13.dp,
    trackHeight: Dp = 3.dp,
    barHeight: Dp = 20.dp,
    thumbShadow: Dp = 1.dp,
    /** Live fraction while dragging. Null on release or cancel. */
    onScrub: ((Float?) -> Unit)? = null,
    skipFractions: List<Pair<Float, Float>> = emptyList(),
    skipColor: Color = DefaultSkipSegmentColor,
    a11y: SliderA11y? = null,
) {
    var widthPx by remember { mutableStateOf(0) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    // After a tap or a release the bar holds the spot the finger chose until playback has caught up with the
    // seek, so the thumb never hops back to the old position for a moment. A tap also glides there.
    var gliding by remember { mutableStateOf(false) }
    var glideValue by remember { mutableFloatStateOf(0f) }
    val glideJob = remember { arrayOfNulls<Job>(1) }
    val glideScope = rememberCoroutineScope()
    val liveFraction = rememberUpdatedState(fraction)
    val shown = (dragging ?: if (gliding) glideValue else fraction).coerceIn(0f, 1f)
    val buffered = bufferedFraction.coerceIn(0f, 1f)
    // While scrubbing the thumb swells and the track thickens, so the finger never hides what it is moving.
    val scrubbing = dragging != null
    val thumbScale by animateFloatAsState(
        if (scrubbing) 1.5f else 1f,
        MusicoMotion.PressSpring,
        label = "seekThumb",
    )
    val shownTrack by animateDpAsState(if (scrubbing) trackHeight + 2.dp else trackHeight, label = "seekTrack")
    val seek = rememberUpdatedState(onSeek)
    val scrub = rememberUpdatedState(onScrub)
    val haptics = rememberMusicoHaptics()
    // True while a scrub sits at either end of the bar, so reaching it ticks once instead of on every move.
    val atEdge = remember { booleanArrayOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Pointer x is physical; the fill grows from the start edge.
    fun fractionAt(x: Float, width: Int) = ((if (rtl) width - x else x) / width).coerceIn(0f, 1f)
    fun settleAt(target: Float, from: Float, glideIn: Boolean) {
        glideJob[0]?.cancel()
        // Set at once, not in the coroutine, so there is no frame showing the stale position in between.
        glideValue = from
        gliding = true
        glideJob[0] = glideScope.launch {
            if (glideIn) animate(from, target, animationSpec = MusicoMotion.move(MusicoMotion.Quick)) { v, _ -> glideValue = v }
            glideValue = target
            withTimeoutOrNull(GlideHoldMs) { snapshotFlow { liveFraction.value }.first { abs(it - target) < GlideCaughtUp } }
            gliding = false
        }
    }
    val focus = remember { MutableInteractionSource() }
    val focused by focus.collectIsFocusedAsState()
    Box(
        modifier
            .height(barHeight)
            .then(if (enabled) Modifier else Modifier.alpha(DesignAlpha.Disabled))
            .then(
                if (a11y == null) {
                    Modifier
                } else {
                    Modifier.adjustable(a11y.label, a11y.value, shown, a11y.keyStep, enabled, focus, rtl = rtl) { seek.value(it) }
                },
            )
            .onSizeChanged { widthPx = it.width }
            .pointerInput(enabled, rtl) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    haptics.tick()
                    val target = fractionAt(offset.x, size.width)
                    val from = if (gliding) glideValue else liveFraction.value
                    seek.value(target)
                    settleAt(target, from, glideIn = true)
                }
            }
            .pointerInput(enabled, rtl) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = fractionAt(offset.x, size.width)
                        glideJob[0]?.cancel()
                        gliding = false
                        dragging = f
                        haptics.tick()
                        atEdge[0] = f <= 0f || f >= 1f
                        scrub.value?.invoke(f)
                        VideoOverlayNative.scrubbing = true
                        VideoOverlayNative.show()
                    },
                    onHorizontalDrag = { change, _ ->
                        val f = fractionAt(change.position.x, size.width)
                        dragging = f
                        val edge = f <= 0f || f >= 1f
                        if (edge && !atEdge[0]) haptics.tick()
                        atEdge[0] = edge
                        scrub.value?.invoke(f)
                    },
                    onDragEnd = {
                        dragging?.let {
                            seek.value(it)
                            settleAt(it, from = it, glideIn = false)
                        }
                        dragging = null
                        scrub.value?.invoke(null)
                        VideoOverlayNative.scrubbing = false
                    },
                    onDragCancel = {
                        dragging = null
                        scrub.value?.invoke(null)
                        VideoOverlayNative.scrubbing = false
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(shownTrack)
                .clip(RoundedCornerShape(shownTrack / 2))
                .background(trackColor)
                .drawWithContent {
                    drawContent()
                    skipFractions.forEach { (begin, end) ->
                        val startPx = size.width * begin.coerceIn(0f, 1f)
                        val endPx = size.width * end.coerceIn(0f, 1f)
                        val left = if (rtl) size.width - endPx else startPx
                        val right = if (rtl) size.width - startPx else endPx
                        if (right > left) {
                            drawRect(
                                skipColor,
                                topLeft = Offset(left, 0f),
                                size = Size(right - left, size.height),
                            )
                        }
                    }
                },
        ) {
            if (buffered > 0f) {
                Box(Modifier.fillMaxWidth(buffered).fillMaxHeight().background(bufferedColor))
            }
            Box(Modifier.fillMaxWidth(shown).fillMaxHeight().background(fillColor))
        }
        Box(
            Modifier
                .offset { IntOffset((shown * (widthPx - thumbSize.toPx())).roundToInt().coerceAtLeast(0), 0) }
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .then(
                    if (focused) {
                        Modifier.drawBehind { drawCircle(thumbColor.copy(alpha = 0.3f), size.minDimension / 2 + FocusRing.toPx()) }
                    } else {
                        Modifier
                    },
                )
                .shadow(thumbShadow, CircleShape)
                .background(thumbColor, CircleShape),
        )
    }
}

private val FocusRing = 5.dp
