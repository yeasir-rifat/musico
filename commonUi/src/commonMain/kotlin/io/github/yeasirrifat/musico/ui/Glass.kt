package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The "liquid glass" look, without a real backdrop blur: a translucent tinted fill, a soft sheen falling
 * from the top, and a hairline rim that is bright where light would catch the edge and fades away from it.
 * Everything is static (no animation) and drawn with plain brushes, so it costs next to nothing.
 */

/** The bright end of a glass rim and the sheen: white on dark themes, a stronger white on light ones. */
@Composable
private fun glassLight(strong: Float, soft: Float): Color =
    Color.White.copy(alpha = if (DesignColors.isDark) soft else strong)

/**
 * A glass panel: [tone] at [opacity] clipped to [shape], a sheen over its top [sheenHeight] (the whole panel
 * when unspecified) and a gradient rim, bright at the top-start corner and faint at the bottom-end one.
 */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: Color,
    opacity: Float = 0.80f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier {
    val sheen = glassLight(strong = 0.45f, soft = 0.12f)
    val rim = glassRim()
    val sheenEnd = if (sheenHeight == Dp.Unspecified) Float.POSITIVE_INFINITY else with(androidx.compose.ui.platform.LocalDensity.current) { sheenHeight.toPx() }
    return this
        .clip(shape)
        .background(tone.copy(alpha = opacity))
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent), startY = 0f, endY = sheenEnd), shape)
        .border(1.dp, rim, shape)
}

/** [glassSurface] whose [tone] is read at draw time, for a tone that animates: it repaints, it never recomposes. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 0.80f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier {
    val sheen = glassLight(strong = 0.45f, soft = 0.12f)
    val rim = glassRim()
    val sheenEnd = if (sheenHeight == Dp.Unspecified) Float.POSITIVE_INFINITY else with(androidx.compose.ui.platform.LocalDensity.current) { sheenHeight.toPx() }
    return this
        .clip(shape)
        .drawBehind { drawRect(tone().copy(alpha = opacity)) }
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent), startY = 0f, endY = sheenEnd), shape)
        .border(1.dp, rim, shape)
}

/*
 * Light that responds: the specular highlight drifts with scrolling ([GlassMotion]), a pressed control brightens
 * ([glassPressGlow]) and the mini player lets a slow band of light cross it while music plays (liquidGlass' `flow`).
 * Everything is read at draw time, so none of it recomposes; reduced motion switches the drift and the band off.
 */

/**
 * How far the app has been scrolled, as a small signed [shift] (-1..1) that the glass highlights lean by. The shell
 * feeds it every scroll delta through a nested-scroll connection; [shift] is a slow sine of the distance, so it eases
 * back and forth instead of pinning at one end however far the list goes.
 */
internal class GlassMotion {
    private var travelled by mutableFloatStateOf(0f)

    /** -1..1. Read at draw time. */
    val shift: Float get() = sin(travelled / 1100f)

    fun nudge(dy: Float) {
        travelled -= dy
    }
}

/** Provided by the shell; null outside it, where the highlights stay put. */
internal val LocalGlassMotion = staticCompositionLocalOf<GlassMotion?> { null }

/**
 * A pressed control brightens: a soft white wash over [shape] and a brighter rim that ease in on touch and fade out
 * on release (a quick tap flashes). It watches the pointer on the initial pass without consuming anything, so it works
 * on whatever clickable it is put beside, and it lets go the moment a drag (a scroll) takes the gesture over.
 */
@Composable
internal fun Modifier.glassPressGlow(shape: Shape): Modifier {
    val glow = remember { Animatable(0f) }
    val wash = glassLight(strong = 0.50f, soft = 0.14f)
    val edge = glassLight(strong = 0.95f, soft = 0.45f)
    return this
        .pointerInput(Unit) {
            coroutineScope {
                var job: Job? = null
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    // A short hold-off, so the first moments of a scroll that starts on a card do not make it flash.
                    job?.cancel()
                    job = launch {
                        delay(60)
                        glow.animateTo(1f, tween(90))
                    }
                    var released = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (event.changes.fastAll { !it.pressed }) {
                            released = true
                            break
                        }
                        if (event.changes.fastAny { it.pressed && it.isConsumed }) break
                    }
                    job?.cancel()
                    job = launch {
                        if (released && glow.value < 0.6f) glow.animateTo(0.85f, tween(50))
                        glow.animateTo(0f, tween(360))
                    }
                }
            }
        }
        .drawBehind {
            val g = glow.value
            if (g > 0f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(outline, wash.scaleAlpha(g))
                drawOutline(outline, edge.scaleAlpha(g), style = Stroke(1.5.dp.toPx()))
            }
        }
}

/**
 * The full "liquid glass" finish for a floating bar (mini player, bottom bar): a sheen falling from the top, a
 * specular highlight pooled at the top-start corner, a soft inner glow rising from the bottom edge and the
 * gradient rim, over either of two bodies:
 *  - [haze] given: the content behind the bar, really blurred (Haze) and tinted with [tone] at [opacity];
 *  - [haze] null: [tone] at [opacity] as a flat translucent fill (no content sits behind the bar, as in the
 *    desktop layout, or blur is not wanted).
 * [tone] is read at draw time, so a tone that animates repaints instead of recomposing.
 */
@Composable
internal fun Modifier.liquidGlass(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 0.80f,
    haze: HazeState? = null,
    flow: Boolean = false,
): Modifier {
    val sheen = glassLight(strong = 0.45f, soft = 0.12f)
    val specular = glassLight(strong = 0.70f, soft = 0.22f)
    val glow = glassLight(strong = 0.30f, soft = 0.07f)
    val flowLight = glassLight(strong = 0.22f, soft = 0.075f)
    val motion = LocalGlassMotion.current.takeIf { !MusicoMotion.reduced }
    // The slow band of light: one pass every nine seconds, only while [flow] (the mini player while music plays).
    val flowPhase = if (flow && !MusicoMotion.reduced) {
        rememberInfiniteTransition(label = "glassFlow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "glassFlowPhase",
        )
    } else {
        null
    }
    val rim = glassRim()
    val base = DesignColors.Surface
    val body = if (haze == null) {
        Modifier
    } else {
        Modifier.hazeEffect(haze) {
            val t = tone()
            backgroundColor = base
            blurRadius = 24.dp
            // Light tint: enough to keep the labels legible, little enough that the blurred content still reads.
            tints = listOf(HazeTint(t.copy(alpha = opacity * 0.55f)))
            // Where blur is unavailable the bar falls back to an almost opaque scrim instead.
            fallbackTint = HazeTint(t.copy(alpha = maxOf(opacity, 0.92f)))
            noiseFactor = 0.04f
        }
    }
    return this
        .clip(shape)
        .then(body)
        .drawBehind {
            if (haze == null) drawRect(tone().copy(alpha = opacity))
            drawRect(Brush.verticalGradient(listOf(sheen, Color.Transparent), startY = 0f, endY = size.height * 0.55f))
            // The highlight leans a little with the scrolling: it slides within ±14% of the width.
            val lean = motion?.shift ?: 0f
            drawRect(
                Brush.radialGradient(
                    listOf(specular, Color.Transparent),
                    center = Offset(size.width * (0.18f + 0.14f * lean), 0f),
                    radius = size.width * 0.45f,
                ),
            )
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, glow), startY = size.height * 0.55f, endY = size.height))
            val phase = flowPhase?.value
            if (phase != null) {
                val w = size.width
                val centre = w * (-0.3f + 1.6f * phase)
                val half = w * 0.22f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, flowLight, Color.Transparent),
                        start = Offset(centre - half, 0f),
                        end = Offset(centre + half, size.height),
                    ),
                )
            }
        }
        .border(1.dp, rim, shape)
        .glassPressGlow(shape)
}

/** The glass rim: bright at the top-start corner, faint at the bottom-end one. */
@Composable
internal fun glassRim(): Brush {
    val bright = glassLight(strong = 0.95f, soft = 0.34f)
    val faint = (if (DesignColors.isDark) Color.White else DesignColors.InkStrong).copy(alpha = if (DesignColors.isDark) 0.06f else 0.08f)
    return Brush.linearGradient(listOf(bright, faint))
}

/** [glassRim] as a stroke, for components that take a [BorderStroke] (Surface, menus). */
@Composable
internal fun glassBorder(): BorderStroke = BorderStroke(1.dp, glassRim())

/**
 * The glass finish alone, over whatever fill a control already has: a sheen and the rim, clipped to [shape].
 * [withRim] false keeps only the sheen, for a control that already draws its own border. [pressGlow] brightens it
 * while it is pressed (see [glassPressGlow]).
 */
@Composable
internal fun Modifier.glassFinish(shape: Shape, withRim: Boolean = true, pressGlow: Boolean = true): Modifier {
    val sheen = glassLight(strong = 0.40f, soft = 0.10f)
    val rim = glassRim()
    return this
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent)), shape)
        .then(if (withRim) Modifier.border(1.dp, rim, shape) else Modifier)
        .then(if (pressGlow) Modifier.glassPressGlow(shape) else Modifier)
}

/** A sheen falling from the top edge over [height], drawn behind the content. */
@Composable
internal fun Modifier.glassSheen(height: Dp): Modifier {
    val sheen = glassLight(strong = 0.35f, soft = 0.08f)
    return drawBehind {
        val h = height.toPx().coerceAtMost(size.height)
        drawRect(
            brush = Brush.verticalGradient(listOf(sheen, Color.Transparent), startY = 0f, endY = h),
            size = Size(size.width, h),
        )
    }
}

/** A hairline along the top edge that is brightest in the middle and fades out toward both ends. */
@Composable
internal fun Modifier.glassTopEdge(): Modifier {
    val rim = glassLight(strong = 0.90f, soft = 0.22f)
    return drawBehind {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, rim, Color.Transparent)),
            size = Size(size.width, 1.dp.toPx()),
        )
    }
}

/** A hairline along the end (right) edge that is brightest near the top and fades out down the panel. */
@Composable
internal fun Modifier.glassEndEdge(): Modifier {
    val rim = glassLight(strong = 0.90f, soft = 0.20f)
    return drawBehind {
        val w = 1.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(listOf(rim, Color.Transparent), startY = 0f, endY = size.height * 0.6f),
            topLeft = Offset(size.width - w, 0f),
            size = Size(w, size.height),
        )
    }
}

/*
 * Overlays (menus, dialogs, sheets) open in their own windows, so Haze cannot see the content behind them.
 * Instead, while any is open the shell behind them blurs and dims itself ([glassOverlayBackdrop]) and the
 * overlay's own panel can be far more see-through ([GlassOverlayOpacity]): what shows through is already
 * soft and dark enough for the labels to stay legible.
 */

/** How opaque an overlay panel's tone is. Lower than the in-tree glass because the shell behind it is blurred and dimmed. */
internal const val GlassOverlayOpacity = 0.74f

/** Blur applied to the shell behind an open overlay. Real blur needs Android 12+ (and desktop/iOS); older Androids only dim. */
private const val OverlayBackdropBlurDp = 6f

/** Counts the overlays that are open at the moment; the shell reads it to decide whether to blur and dim itself. */
internal class GlassOverlayHost {
    var open by mutableIntStateOf(0)
        private set

    fun enter() { open++ }

    fun leave() { open-- }
}

/** Provided by the shell around everything it blurs; null outside the shell and where blur must not run. */
internal val LocalGlassOverlayHost = staticCompositionLocalOf<GlassOverlayHost?> { null }

/**
 * Call once inside the content of a menu, dialog or sheet: for as long as it is composed, the shell behind it is
 * blurred and dimmed. Nothing happens where there is no [LocalGlassOverlayHost].
 */
@Composable
internal fun GlassOverlayPresence() {
    val host = LocalGlassOverlayHost.current
    DisposableEffect(host) {
        host?.enter()
        onDispose { host?.leave() }
    }
}

/**
 * Blurs (where the platform can) and dims what this modifier is on while [host] has an overlay open, easing in
 * and out. The dim is drawn over the blurred layer, so it stays crisp. Both are read at draw time: the animation
 * repaints, it never recomposes.
 */
@Composable
internal fun Modifier.glassOverlayBackdrop(host: GlassOverlayHost): Modifier {
    // Animated off the composition (a snapshotFlow on the count), so an overlay opening never recomposes the shell.
    val progress = remember { Animatable(0f) }
    LaunchedEffect(host) {
        snapshotFlow { host.open > 0 }.collect { progress.animateTo(if (it) 1f else 0f, tween(220)) }
    }
    val dim = if (DesignColors.isDark) 0.45f else 0.30f
    return this
        .drawWithContent {
            drawContent()
            val p = progress.value
            if (p > 0f) drawRect(Color.Black.copy(alpha = dim * p))
        }
        .graphicsLayer {
            val p = progress.value
            if (p > 0f) {
                val radius = OverlayBackdropBlurDp.dp.toPx() * p
                // Ignored below Android 12, where only the dim shows.
                renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            }
        }
}

/**
 * The opacity for an overlay panel: [GlassOverlayOpacity] where the shell blurs and dims behind it, the old
 * near-opaque [solid] where it does not (desktop's native-surface layout, or outside the shell), so labels stay legible.
 */
@Composable
internal fun glassOverlayOpacity(solid: Float = 0.94f): Float =
    if (LocalGlassOverlayHost.current != null) GlassOverlayOpacity else solid

/** A see-through glass panel for a menu, dialog or sheet: [tone] at [opacity] under a sheen, with the rim. */
@Composable
internal fun Modifier.glassOverlayPanel(
    shape: Shape,
    tone: Color = DesignColors.SurfaceElevated,
    opacity: Float = GlassOverlayOpacity,
    sheenHeight: Dp = 120.dp,
): Modifier = glassSurface(shape, tone, opacity, sheenHeight)

/** The top corners of a glass bottom sheet. */
internal val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * A glass bottom sheet's container: [tone] at [opacity] with a sheen over its top and the rim. Pass it as the
 * `modifier` of a ModalBottomSheet whose `containerColor` is transparent and whose `shape` is [GlassSheetShape].
 */
@Composable
internal fun Modifier.glassSheet(tone: Color, opacity: Float = GlassOverlayOpacity): Modifier =
    glassSurface(GlassSheetShape, tone, opacity, sheenHeight = 160.dp)

/** This colour with its alpha scaled by [factor], so a colour that is already transparent stays transparent. */
internal fun Color.scaleAlpha(factor: Float): Color = copy(alpha = alpha * factor)

/**
 * A hairline along the bottom edge, drawn behind the content (so after any background modifier before it).
 * [alpha] fades it, for a bar whose lift animates. Dark ink on light themes, white on dark: a white line would
 * vanish on a light bar.
 */
@Composable
internal fun Modifier.glassBottomEdge(alpha: () -> Float = { 1f }): Modifier {
    val line = if (DesignColors.isDark) Color.White.copy(alpha = 0.14f) else DesignColors.InkStrong.copy(alpha = 0.10f)
    return drawBehind {
        val a = alpha()
        if (a > 0f) {
            val h = 1.dp.toPx()
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, line.scaleAlpha(a), line.scaleAlpha(a), Color.Transparent)),
                topLeft = Offset(0f, size.height - h),
                size = Size(size.width, h),
            )
        }
    }
}

/*
 * Glass tiers: one place that decides how blurry and how see-through each kind of glass is, so the bars,
 * panels and overlays read as one family. [tint] is how much of the surface tone is laid over the blurred
 * backdrop (low = the content behind shows through); [fallback] is the near-opaque scrim used where blur is
 * unavailable, so labels stay legible on every device.
 */
internal enum class GlassTier(val blurDp: Float, val tint: Float, val fallback: Float) {
    /** Status bar, app bar, tab row: the chrome that content scrolls under. */
    Chrome(blurDp = 28f, tint = 0.60f, fallback = 0.94f),

    /** Drawer, rail, settings panels: large surfaces that sit beside or over content. */
    Panel(blurDp = 24f, tint = 0.55f, fallback = 0.92f),

    /** Menus, dialogs, sheets: the top layer. They are separate windows, so Haze cannot see behind them;
     *  instead the shell blurs and dims itself while one is open (see [glassOverlayBackdrop]). */
    Overlay(blurDp = 32f, tint = 0.40f, fallback = 0.90f),
}

/**
 * The content the shell's glass blurs (Haze source), shared by every in-tree glass surface. Null where nothing
 * floats over content (the desktop layout) or outside the shell.
 */
internal val LocalGlassHaze = staticCompositionLocalOf<HazeState?> { null }

/** True while the shell lets the active screen scroll under its app bar, so the bar is real, blurred glass. */
internal val LocalTopBarGlass = staticCompositionLocalOf { false }

/**
 * How tall the app bar is when the screen scrolls under it: a screen that honours it adds this to the top of its
 * scrolling content (a list's `contentPadding`, a column's top padding) so its first item still starts below the
 * bar. 0 where the bar is not glass: the shell pads the content itself then.
 */
internal val LocalTopBarInset = compositionLocalOf { 0.dp }

/**
 * A glass backdrop for [tone] in [tier]: the content behind blurred (Haze) and tinted when [haze] is given, else
 * [tone] as a near-opaque fill. Unlike [liquidGlass] it adds no sheen or rim: chrome pairs it with
 * [glassSheen] and [glassBottomEdge].
 */
@Composable
internal fun Modifier.glassBackdrop(
    haze: HazeState?,
    tone: Color,
    tier: GlassTier = GlassTier.Chrome,
    tint: Float = tier.tint,
): Modifier {
    if (haze == null) return background(tone.scaleAlpha(tier.fallback))
    val base = DesignColors.Surface
    return hazeEffect(haze) {
        backgroundColor = base
        blurRadius = tier.blurDp.dp
        tints = listOf(HazeTint(tone.scaleAlpha(tint)))
        fallbackTint = HazeTint(tone.scaleAlpha(tier.fallback))
        noiseFactor = 0.04f
    }
}

/** The ambient backdrop a panel screen's glass cards blur (see [AmbientGlassBackdrop]); null where there is none. */
internal val LocalCardHaze = staticCompositionLocalOf<HazeState?> { null }

/** The cool second hue of the ambient backdrop, set against the accent so the glass has two colours to pick up. */
private val AmbientSecondary = Color(0xFF5B6CFF)

/**
 * A screen of glass cards needs something coloured BEHIND them, or blurring a flat ground shows nothing. This lays
 * a fixed backdrop of soft colour glows (the section's accent, the playing art's colour when there is one, and a
 * cool second hue) under [content] and shares it as [LocalCardHaze]. The backdrop stays put while the cards scroll
 * over it, so each card's glass shifts with the colour beneath it.
 */
@Composable
internal fun AmbientGlassBackdrop(content: @Composable () -> Unit) {
    val haze = rememberHazeState()
    val accent = LocalChromeAccent.current ?: DesignColors.Accent
    // Under the shell's flat chrome the page's ground is the shell's own wash (the chrome colour fading into the page),
    // so this backdrop paints no ground of its own: a second ground would show as a step under the app bar.
    val flatChrome = LocalChromeColor.current != null
    val strength = if (DesignColors.isDark) 0.34f else 0.24f
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.matchParentSize().hazeSource(haze).then(if (flatChrome) Modifier else Modifier.background(DesignColors.Surface)).drawBehind {
                val w = size.width
                val h = size.height
                drawRect(
                    Brush.radialGradient(listOf(accent.copy(alpha = strength), Color.Transparent), center = Offset(w * 0.12f, h * 0.30f), radius = w * 0.85f),
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(AmbientSecondary.copy(alpha = strength * 0.8f), Color.Transparent),
                        center = Offset(w * 0.98f, h * 0.45f),
                        radius = w * 0.9f,
                    ),
                )
                drawRect(
                    Brush.radialGradient(listOf(accent.copy(alpha = strength * 0.7f), Color.Transparent), center = Offset(w * 0.2f, h * 0.98f), radius = w * 0.85f),
                )
            },
        )
        CompositionLocalProvider(LocalCardHaze provides haze) { content() }
    }
}

/**
 * A glass card: over [haze] (the ambient backdrop) the content behind is blurred and tinted with [tone], under a
 * sheen and the rim; without it, the flat translucent [glassSurface] at [opacity].
 */
@Composable
internal fun Modifier.glassPanel(
    shape: Shape,
    tone: Color,
    haze: HazeState?,
    opacity: Float = 0.92f,
    sheenHeight: Dp = 96.dp,
): Modifier {
    if (haze == null) return glassSurface(shape, tone, opacity, sheenHeight).glassPressGlow(shape)
    val sheen = glassLight(strong = 0.45f, soft = 0.12f)
    val rim = glassRim()
    val sheenEnd = with(androidx.compose.ui.platform.LocalDensity.current) { sheenHeight.toPx() }
    return clip(shape)
        .glassBackdrop(haze, tone, GlassTier.Panel, tint = 0.62f)
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent), startY = 0f, endY = sheenEnd), shape)
        .border(1.dp, rim, shape)
        .glassPressGlow(shape)
}
