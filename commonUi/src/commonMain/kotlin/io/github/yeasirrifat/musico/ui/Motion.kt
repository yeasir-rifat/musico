package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset

/**
 * The one motion language of Musico. Every animation in the app picks its timing, easing and
 * spring from here instead of inventing numbers, so a sheet, a title, a press and a fade all
 * feel like the same hand made them.
 *
 * The rules:
 *  - Things that ENTER decelerate (arrive fast, settle softly): [enter].
 *  - Things that LEAVE accelerate and are shorter than their entrance: [exit].
 *  - Things that MOVE or cross-fade in place ease in and out: [move].
 *  - Things the finger drives (drag, press, snap back) are springs, never tweens:
 *    [PressSpring], [SettleSpring], [LandSpring], [SheetSpring].
 *  - Durations come only from the five steps below.
 */
object MusicoMotion {
    /**
     * True while the OS asks for reduced motion (Android animations removed, iOS Reduce Motion).
     * Set by [MusicoTheme]. While true every spec below settles at once and without overshoot;
     * while false nothing here changes. A snapshot state, so readers recompose when it flips.
     */
    var reduced by mutableStateOf(false)
        internal set

    private val Settled = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)

    /** Micro feedback: a skip flick leaving, a ripple. */
    const val Instant = 100

    /** Small state changes: glyph swaps, fades of overlays. */
    const val Quick = 160

    /** The default: titles, tab swipes, drawers, dismissing a sheet. */
    const val Standard = 240

    /** Large surfaces: artwork cross-fades, the player sheet. */
    const val Emphasized = 360

    /** Slow ambient changes: the blurred backdrop behind the artwork. */
    const val Backdrop = 480

    /** Arrives fast and settles gently. */
    val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** Leaves gently and then speeds away. */
    val Accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** Moves between two resting states. */
    val Smooth = FastOutSlowInEasing

    fun <T> enter(durationMs: Int = Standard): TweenSpec<T> = tween(if (reduced) 0 else durationMs, easing = Decelerate)

    fun <T> exit(durationMs: Int = Quick): TweenSpec<T> = tween(if (reduced) 0 else durationMs, easing = Accelerate)

    fun <T> move(durationMs: Int = Standard): TweenSpec<T> = tween(if (reduced) 0 else durationMs, easing = Smooth)

    /** Press-down on anything tappable, and the little pop of a gesture's bump. */
    val PressSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)

    /** A dragged thing snapping back to rest. */
    val SettleSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Artwork easing between playing and paused: soft and slow. */
    val SoftSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)

    /** A new item sliding into place with no overshoot. */
    val LandSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    /** Full-screen sheets (the player) rising into place. No overshoot: it must not hit the status bar. */
    val SheetSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** A toggle turning on. */
    val PopSpring: SpringSpec<Float>
        get() = if (reduced) Settled else spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium)

    /** A title (or any one-line label) replaced by the next: the new one rises in, the old one fades out. */
    fun titleSwap(): ContentTransform =
        (fadeIn(enter<Float>(Standard)) + slideInVertically(enter<IntOffset>(Standard)) { it / 3 }) togetherWith
            fadeOut(exit<Float>(Instant))

    /** A page opening on top of another: it slides in a short way from the end edge while fading up. */
    fun pagePush(): ContentTransform {
        val incoming = slideInHorizontally(enter<IntOffset>(Standard)) { (it * 0.14f).toInt() } + fadeIn(enter<Float>(Standard))
        return (incoming togetherWith fadeOut(exit<Float>(Instant))).apply { targetContentZIndex = 1f }
    }

    /** The page being left slides back out the way it came, over the one underneath. */
    fun pagePop(): ContentTransform {
        val outgoing = slideOutHorizontally(exit<IntOffset>(Quick)) { (it * 0.14f).toInt() } + fadeOut(exit<Float>(Quick))
        return (fadeIn(enter<Float>(Standard)) togetherWith outgoing).apply { targetContentZIndex = -1f }
    }

    /** The search page opening: it fades up from slightly smaller, hanging from the top edge where its pill grows. */
    fun searchOpen(): ContentTransform {
        val incoming = fadeIn(enter<Float>(Standard)) +
            scaleIn(enter<Float>(Standard), initialScale = if (reduced) 1f else 0.96f, transformOrigin = TransformOrigin(0.5f, 0f))
        return (incoming togetherWith fadeOut(exit<Float>(Instant))).apply { targetContentZIndex = 1f }
    }

    /** The search page closing: it shrinks a little toward the top edge while fading, over the page under it. */
    fun searchClose(): ContentTransform {
        val outgoing = fadeOut(exit<Float>(Quick)) +
            scaleOut(exit<Float>(Quick), targetScale = if (reduced) 1f else 0.96f, transformOrigin = TransformOrigin(0.5f, 0f))
        return (fadeIn(enter<Float>(Standard)) togetherWith outgoing).apply { targetContentZIndex = -1f }
    }

    /** One pane of a list replaced by another in place (search history, suggestions, empty): the old one clears, the new one fades up. */
    fun paneSwap(): ContentTransform = fadeIn(enter<Float>(Standard)) togetherWith fadeOut(exit<Float>(Quick))

    /** Switching between top-level sections: the old one clears quickly, the new one eases up from slightly smaller. */
    fun sectionSwap(): ContentTransform {
        val inMs = if (reduced) 0 else Standard - Instant
        val delayMs = if (reduced) 0 else Instant
        return (
            fadeIn(tween(inMs, delayMillis = delayMs, easing = Decelerate)) +
                scaleIn(tween(inMs, delayMillis = delayMs, easing = Decelerate), initialScale = if (reduced) 1f else 0.96f)
            ) togetherWith fadeOut(tween(if (reduced) 0 else Instant, easing = Accelerate))
    }
}
