package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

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
): Modifier {
    val sheen = glassLight(strong = 0.45f, soft = 0.12f)
    val specular = glassLight(strong = 0.70f, soft = 0.22f)
    val glow = glassLight(strong = 0.30f, soft = 0.07f)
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
            drawRect(
                Brush.radialGradient(
                    listOf(specular, Color.Transparent),
                    center = Offset(size.width * 0.18f, 0f),
                    radius = size.width * 0.45f,
                ),
            )
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, glow), startY = size.height * 0.55f, endY = size.height))
        }
        .border(1.dp, rim, shape)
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
 * [withRim] false keeps only the sheen, for a control that already draws its own border.
 */
@Composable
internal fun Modifier.glassFinish(shape: Shape, withRim: Boolean = true): Modifier {
    val sheen = glassLight(strong = 0.40f, soft = 0.10f)
    val rim = glassRim()
    return this
        .background(Brush.verticalGradient(listOf(sheen, Color.Transparent)), shape)
        .then(if (withRim) Modifier.border(1.dp, rim, shape) else Modifier)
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

/** The top corners of a glass bottom sheet. */
internal val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * A glass bottom sheet's container: [tone] at [opacity] with a sheen over its top and the rim. Pass it as the
 * `modifier` of a ModalBottomSheet whose `containerColor` is transparent and whose `shape` is [GlassSheetShape].
 */
@Composable
internal fun Modifier.glassSheet(tone: Color, opacity: Float = 0.92f): Modifier =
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
