package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlin.math.sin

/*
 * Flat surfaces. The helpers in this file keep the names and signatures the rest of the UI already calls, but
 * they no longer draw any glass: no blur, no sheen, no specular highlight, no press glow and no see-through
 * fills. A surface is its solid tone with a hairline border, nothing more.
 */

private val HairlineWidth = 0.5.dp

/** The hairline colour shared by every flat surface border. */
@Composable
internal fun flatBorderColor(): Color = DesignColors.Divider

/** A flat panel: [tone] as a solid fill clipped to [shape], with a hairline border. [opacity] and [sheenHeight] are ignored. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: Color,
    opacity: Float = 1f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = this
    .clip(shape)
    .background(tone.copy(alpha = 1f))
    .border(HairlineWidth, flatBorderColor(), shape)

/** [glassSurface] whose [tone] is read at draw time, for a tone that animates: it repaints, it never recomposes. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 1f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = this
    .clip(shape)
    .drawBehind { drawRect(tone().copy(alpha = 1f)) }
    .border(HairlineWidth, flatBorderColor(), shape)

/** Kept so the shell can still hand scroll deltas to something; nothing draws from it any more. */
internal class GlassMotion {
    private var travelled by mutableFloatStateOf(0f)

    /** -1..1. */
    val shift: Float get() = sin(travelled / 1100f)

    fun nudge(dy: Float) {
        travelled -= dy
    }
}

internal val LocalGlassMotion = staticCompositionLocalOf<GlassMotion?> { null }

/** No press glow: the control's own ripple is the only press feedback. */
@Composable
internal fun Modifier.glassPressGlow(shape: Shape): Modifier = this

/**
 * A floating bar (mini player, bottom bar): a solid [tone] capsule with a hairline border. [opacity], [haze] and
 * [flow] are ignored; there is no blur, sheen or moving light. [tone] is read at draw time.
 */
@Composable
internal fun Modifier.liquidGlass(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 1f,
    haze: HazeState? = null,
    flow: Boolean = false,
): Modifier = this
    .clip(shape)
    .drawBehind { drawRect(tone().copy(alpha = 1f)) }
    .border(HairlineWidth, flatBorderColor(), shape)

/** The flat border brush: a single hairline colour, so every border built from it is uniform. */
@Composable
internal fun glassRim(): Brush {
    val c = flatBorderColor()
    return Brush.linearGradient(listOf(c, c))
}

/** The flat hairline as a stroke, for components that take a [BorderStroke] (Surface, menus). */
@Composable
internal fun glassBorder(): BorderStroke = BorderStroke(HairlineWidth, flatBorderColor())

/** A control's hairline border only. [withRim] false draws nothing; [pressGlow] is ignored. */
@Composable
internal fun Modifier.glassFinish(shape: Shape, withRim: Boolean = true, pressGlow: Boolean = true): Modifier =
    if (withRim) border(HairlineWidth, flatBorderColor(), shape) else this

/** No sheen. */
@Composable
internal fun Modifier.glassSheen(height: Dp): Modifier = this

/** No highlight along the top edge. */
@Composable
internal fun Modifier.glassTopEdge(): Modifier = this

/** No highlight along the end edge. */
@Composable
internal fun Modifier.glassEndEdge(): Modifier = this

/** How opaque an overlay panel's tone is: fully, with no glass. */
internal const val GlassOverlayOpacity = 1f

/** Counts the overlays that are open at the moment; the shell reads it to dim itself behind them. */
internal class GlassOverlayHost {
    var open by mutableIntStateOf(0)
        private set

    fun enter() { open++ }

    fun leave() { open-- }
}

/** Provided by the shell around everything it dims; null outside the shell. */
internal val LocalGlassOverlayHost = staticCompositionLocalOf<GlassOverlayHost?> { null }

/** Call once inside the content of a menu, dialog or sheet: while it is composed, the shell behind it is dimmed. */
@Composable
internal fun GlassOverlayPresence() {
    val host = LocalGlassOverlayHost.current
    DisposableEffect(host) {
        host?.enter()
        onDispose { host?.leave() }
    }
}

/** Dims (never blurs) what this modifier is on while [host] has an overlay open, easing in and out. */
@Composable
internal fun Modifier.glassOverlayBackdrop(host: GlassOverlayHost): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(host) {
        snapshotFlow { host.open > 0 }.collect { progress.animateTo(if (it) 1f else 0f, tween(220)) }
    }
    val dim = if (DesignColors.isDark) 0.45f else 0.30f
    return this.drawWithContent {
        drawContent()
        val p = progress.value
        if (p > 0f) drawRect(Color.Black.copy(alpha = dim * p))
    }
}

/** Overlay panels are always opaque. */
@Composable
internal fun glassOverlayOpacity(solid: Float = 1f): Float = 1f

/** A flat panel for a menu, dialog or sheet. */
@Composable
internal fun Modifier.glassOverlayPanel(
    shape: Shape,
    tone: Color = DesignColors.SurfaceElevated,
    opacity: Float = GlassOverlayOpacity,
    sheenHeight: Dp = 120.dp,
): Modifier = glassSurface(shape, tone, opacity, sheenHeight)

/** The top corners of a bottom sheet. */
internal val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** A flat bottom sheet's container: [tone] solid with a hairline border. */
@Composable
internal fun Modifier.glassSheet(tone: Color, opacity: Float = GlassOverlayOpacity): Modifier =
    glassSurface(GlassSheetShape, tone, opacity, sheenHeight = 160.dp)

/** This colour with its alpha scaled by [factor], so a colour that is already transparent stays transparent. */
internal fun Color.scaleAlpha(factor: Float): Color = copy(alpha = alpha * factor)

/** A hairline along the bottom edge, drawn behind the content. [alpha] fades it, for a bar whose lift animates. */
@Composable
internal fun Modifier.glassBottomEdge(alpha: () -> Float = { 1f }): Modifier {
    val line = flatBorderColor()
    return drawBehind {
        val a = alpha()
        if (a > 0f) {
            val h = HairlineWidth.toPx()
            drawRect(
                color = line.scaleAlpha(a),
                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - h),
                size = androidx.compose.ui.geometry.Size(size.width, h),
            )
        }
    }
}

/** Kept for source compatibility; the tiers no longer blur anything. */
internal enum class GlassTier(val blurDp: Float, val tint: Float, val fallback: Float) {
    Chrome(blurDp = 0f, tint = 1f, fallback = 1f),
    Panel(blurDp = 0f, tint = 1f, fallback = 1f),
    Overlay(blurDp = 0f, tint = 1f, fallback = 1f),
}

/** Kept for source compatibility; nothing blurs the content behind a surface any more. */
internal val LocalGlassHaze = staticCompositionLocalOf<HazeState?> { null }

/** True while the shell lets the active screen scroll under its app bar. */
internal val LocalTopBarGlass = staticCompositionLocalOf { false }

/** How tall the app bar is when the screen scrolls under it (see the shell). */
internal val LocalTopBarInset = compositionLocalOf { 0.dp }

/** A flat backdrop: [tone] as a solid fill. [haze], [tier] and [tint] are ignored. */
@Composable
internal fun Modifier.glassBackdrop(
    haze: HazeState?,
    tone: Color,
    tier: GlassTier = GlassTier.Chrome,
    tint: Float = tier.tint,
): Modifier = background(tone.copy(alpha = 1f))

/** Kept for source compatibility; always null. */
internal val LocalCardHaze = staticCompositionLocalOf<HazeState?> { null }

/** The plain page ground under a screen of cards: no colour glows, no blur source. */
@Composable
internal fun AmbientGlassBackdrop(content: @Composable () -> Unit) {
    // Under the shell's flat chrome the page's ground is the shell's own wash, so no ground of its own is painted.
    val flatChrome = LocalChromeColor.current != null
    Box(
        Modifier.fillMaxSize().then(if (flatChrome) Modifier else Modifier.background(DesignColors.Surface)),
    ) { content() }
}

/** A flat card: [tone] solid with a hairline border. [haze], [opacity] and [sheenHeight] are ignored. */
@Composable
internal fun Modifier.glassPanel(
    shape: Shape,
    tone: Color,
    haze: HazeState?,
    opacity: Float = 1f,
    sheenHeight: Dp = 96.dp,
): Modifier = glassSurface(shape, tone, opacity, sheenHeight)
