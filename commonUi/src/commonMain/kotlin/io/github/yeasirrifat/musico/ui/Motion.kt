package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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

    fun <T> enter(durationMs: Int = Standard): TweenSpec<T> = tween(durationMs, easing = Decelerate)

    fun <T> exit(durationMs: Int = Quick): TweenSpec<T> = tween(durationMs, easing = Accelerate)

    fun <T> move(durationMs: Int = Standard): TweenSpec<T> = tween(durationMs, easing = Smooth)

    /** Press-down on anything tappable, and the little pop of a gesture's bump. */
    val PressSpring = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)

    /** A dragged thing snapping back to rest. */
    val SettleSpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Artwork easing between playing and paused: soft and slow. */
    val SoftSpring = spring<Float>(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)

    /** A new item sliding into place with no overshoot. */
    val LandSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    /** Full-screen sheets (the player) rising into place. No overshoot: it must not hit the status bar. */
    val SheetSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** A toggle turning on. */
    val PopSpring = spring<Float>(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium)

    /** A title (or any one-line label) replaced by the next: the new one rises in, the old one fades out. */
    fun titleSwap(): ContentTransform =
        (fadeIn(enter<Float>(Standard)) + slideInVertically(enter<IntOffset>(Standard)) { it / 3 }) togetherWith
            fadeOut(exit<Float>(Instant))
}
