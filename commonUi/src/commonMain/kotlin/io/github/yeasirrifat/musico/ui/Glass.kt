package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/*
 * The app's surfaces: solid, opaque fills with a hairline outline. No blur, sheen or highlights; the helpers keep
 * their names so floating bars, panels, menus and sheets share one look.
 */

@Composable
private fun hairline(): Color = DesignColors.OutlineSoft

/** A panel: [tone] clipped to [shape] with a hairline outline. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: Color,
    opacity: Float = 1f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = clip(shape).background(tone).border(1.dp, hairline(), shape)

/** [glassSurface] whose [tone] is read at draw time, for a tone that animates: it repaints, it never recomposes. */
@Composable
internal fun Modifier.glassSurface(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 1f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = clip(shape).drawBehind { drawRect(tone()) }.border(1.dp, hairline(), shape)

/** Scroll distance the shell reports; kept so the shell's nested-scroll wiring stays put. */
internal class GlassMotion {
    fun nudge(dy: Float) = Unit
}

internal val LocalGlassMotion = staticCompositionLocalOf<GlassMotion?> { null }

@Suppress("UnusedReceiverParameter")
@Composable
internal fun Modifier.glassPressGlow(shape: Shape): Modifier = this

/** A floating bar (mini player): [tone] read at draw time, opaque, with a hairline outline. */
@Composable
internal fun Modifier.liquidGlass(
    shape: Shape,
    tone: () -> Color,
    opacity: Float = 1f,
    haze: HazeState? = null,
    flow: Boolean = false,
): Modifier = glassSurface(shape, tone)

@Composable
internal fun glassRim(): Brush = SolidColor(hairline())

@Composable
internal fun glassBorder(): BorderStroke = BorderStroke(1.dp, hairline())

/** A hairline outline over whatever fill a control already has; [withRim] false draws nothing. */
@Composable
internal fun Modifier.glassFinish(shape: Shape, withRim: Boolean = true, pressGlow: Boolean = true): Modifier =
    if (withRim) border(1.dp, hairline(), shape) else this

@Suppress("UnusedReceiverParameter")
@Composable
internal fun Modifier.glassSheen(height: Dp): Modifier = this

/** A hairline along the top edge. */
@Composable
internal fun Modifier.glassTopEdge(): Modifier {
    val line = hairline()
    return drawBehind { drawRect(line, size = Size(size.width, 1.dp.toPx())) }
}

/** A hairline along the end (right) edge. */
@Composable
internal fun Modifier.glassEndEdge(): Modifier {
    val line = hairline()
    return drawBehind {
        val w = 1.dp.toPx()
        drawRect(line, topLeft = Offset(size.width - w, 0f), size = Size(w, size.height))
    }
}

/** Overlay panels (menus, dialogs, sheets) are opaque. */
internal const val GlassOverlayOpacity = 1f

/** Counts the overlays that are open at the moment; the shell dims itself while any is. */
internal class GlassOverlayHost {
    var open by mutableIntStateOf(0)
        private set

    fun enter() {
        open++
    }

    fun leave() {
        open--
    }
}

internal val LocalGlassOverlayHost = staticCompositionLocalOf<GlassOverlayHost?> { null }

/** Call once inside the content of a menu, dialog or sheet: while it is composed, the shell behind it dims. */
@Composable
internal fun GlassOverlayPresence() {
    val host = LocalGlassOverlayHost.current
    DisposableEffect(host) {
        host?.enter()
        onDispose { host?.leave() }
    }
}

/** Dims what this modifier is on while [host] has an overlay open, easing in and out at draw time. */
@Composable
internal fun Modifier.glassOverlayBackdrop(host: GlassOverlayHost): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(host) {
        snapshotFlow { host.open > 0 }.collect { progress.animateTo(if (it) 1f else 0f, tween(220)) }
    }
    val dim = if (DesignColors.isDark) 0.45f else 0.30f
    return drawWithContent {
        drawContent()
        val p = progress.value
        if (p > 0f) drawRect(Color.Black.copy(alpha = dim * p))
    }
}

@Composable
internal fun glassOverlayOpacity(solid: Float = 1f): Float = 1f

@Composable
internal fun Modifier.glassOverlayPanel(
    shape: Shape,
    tone: Color = DesignColors.SurfaceElevated,
    opacity: Float = GlassOverlayOpacity,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = glassSurface(shape, tone)

/** The top corners of a bottom sheet. */
internal val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** A bottom sheet's container: pass it as the `modifier` of a ModalBottomSheet with a transparent container. */
@Composable
internal fun Modifier.glassSheet(tone: Color, opacity: Float = GlassOverlayOpacity): Modifier =
    clip(GlassSheetShape).background(tone)

/** This colour with its alpha scaled by [factor], so a colour that is already transparent stays transparent. */
internal fun Color.scaleAlpha(factor: Float): Color = copy(alpha = alpha * factor)

/** A hairline along the bottom edge; [alpha] fades it, for a bar whose lift animates. */
@Composable
internal fun Modifier.glassBottomEdge(alpha: () -> Float = { 1f }): Modifier {
    val line = hairline()
    return drawBehind {
        val a = alpha()
        if (a > 0f) {
            val h = 1.dp.toPx()
            drawRect(line.scaleAlpha(a), topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
        }
    }
}

internal enum class GlassTier { Chrome, Panel, Overlay }

internal val LocalGlassHaze = staticCompositionLocalOf<HazeState?> { null }

/** True while the shell lets the active screen scroll under its app bar. */
internal val LocalTopBarGlass = staticCompositionLocalOf { false }

/**
 * How tall the app bar is when the screen scrolls under it: a screen that honours it adds this to the top of its
 * scrolling content so its first item still starts below the bar. 0 where the shell pads the content itself.
 */
internal val LocalTopBarInset = compositionLocalOf { 0.dp }

/** A bar's backdrop: [tone], opaque. */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun Modifier.glassBackdrop(
    haze: HazeState?,
    tone: Color,
    tier: GlassTier = GlassTier.Chrome,
    tint: Float = 1f,
): Modifier = background(tone)

internal val LocalCardHaze = staticCompositionLocalOf<HazeState?> { null }

@Composable
internal fun AmbientGlassBackdrop(content: @Composable () -> Unit) = content()

/** A settings card: [tone] with a hairline outline. */
@Composable
internal fun Modifier.glassPanel(
    shape: Shape,
    tone: Color,
    haze: HazeState?,
    opacity: Float = 1f,
    sheenHeight: Dp = Dp.Unspecified,
): Modifier = glassSurface(shape, tone)
