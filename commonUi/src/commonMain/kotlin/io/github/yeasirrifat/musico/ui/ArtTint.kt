package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The song's own color for the player: the dominant hue of its artwork, softened into a background
 * tint (YouTube Music style). Now Playing paints it as a top-to-bottom gradient, and the mini player,
 * the pinned queue header and the playing queue row borrow it, so the whole player reads as one object
 * that takes on the color of whatever is playing.
 */
/** The animated tint as a [State]: readers take `.value` inside draw/graphics lambdas, so the color animation
 * repaints instead of recomposing the whole player. Null while no tinted player is composed. */
internal val LocalNowPlayingTint = staticCompositionLocalOf<State<Color>?> { null }

/** The dominant hue of an artwork: [colorful] is false for near-gray art (black, white, monochrome). */
internal class ArtHue(val hue: Float, val sat: Float, val colorful: Boolean)

private val ArtHueCache = mutableMapOf<String, ArtHue>()

private const val ArtSamplePx = 64
private const val HueBins = 12

/** The soft player tint: deep and rich in dark themes, a light pastel in the light theme. */
internal fun ArtHue.tint(dark: Boolean): Color = when {
    colorful && dark -> Color.hsv(hue, sat.coerceIn(0.45f, 0.80f), 0.36f)
    colorful -> Color.hsv(hue, (sat * 0.30f).coerceIn(0.10f, 0.28f), 0.97f)
    dark -> Color.hsv(hue, 0.08f, 0.20f)
    else -> Color.hsv(hue, 0.04f, 0.95f)
}

/** [this] mixed into [surface] by [fraction]: the tint at a given strength over the plain page color. */
internal fun Color.over(surface: Color, fraction: Float): Color = lerp(surface, this, fraction)

/**
 * The tint of [url]'s artwork, animated. While the next artwork's color is still being worked out, the
 * previous color stays (no flash through the plain surface); no artwork at all settles on the plain
 * surface. Colors are cached per url, so a track already seen tints on its first frame.
 */
@Composable
internal fun rememberArtTint(url: String?): State<Color> {
    val loader = LocalImageLoader.current
    val dark = DesignColors.isDark
    var shown by remember { mutableStateOf(url?.let { ArtHueCache[it] }) }
    LaunchedEffect(url, loader) {
        if (url == null) {
            shown = null
            return@LaunchedEffect
        }
        ArtHueCache[url]?.let {
            shown = it
            return@LaunchedEffect
        }
        if (loader == null) return@LaunchedEffect
        val bitmap = loader.loadOrNull(artImageRequest(url, ArtSamplePx, ArtSamplePx))
        if (bitmap == null) {
            shown = null
            return@LaunchedEffect
        }
        val hue = withContext(Dispatchers.Default) { bitmap.dominantHue() }
        if (ArtHueCache.size > 96) ArtHueCache.clear()
        ArtHueCache[url] = hue
        shown = hue
    }
    val target = shown?.tint(dark) ?: DesignColors.Surface
    return animateColorAsState(target, tween(MusicoMotion.Backdrop), label = "artTint")
}

/** Saturation-and-brightness-weighted hue histogram: the vivid part of the cover wins over its gray/black field. */
private fun ImageBitmap.dominantHue(): ArtHue {
    val w = width
    val h = height
    val px = IntArray(w * h)
    readPixels(px, 0, 0, w, h)
    val weight = FloatArray(HueBins)
    val satSum = FloatArray(HueBins)
    val hx = FloatArray(HueBins)
    val hy = FloatArray(HueBins)
    var total = 0f
    for (p in px) {
        val r = ((p shr 16) and 0xFF) / 255f
        val g = ((p shr 8) and 0xFF) / 255f
        val b = (p and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val d = max - min
        val s = if (max == 0f) 0f else d / max
        // Near-black, washed-out and gray pixels carry no hue worth tinting with.
        if (max < 0.18f || s < 0.2f) continue
        var hue = when (max) {
            r -> 60f * (((g - b) / d) % 6f)
            g -> 60f * ((b - r) / d + 2f)
            else -> 60f * ((r - g) / d + 4f)
        }
        if (hue < 0f) hue += 360f
        val bin = (hue / 30f).toInt().coerceIn(0, HueBins - 1)
        val wgt = s * max
        val rad = hue * (PI_F / 180f)
        weight[bin] += wgt
        satSum[bin] += s * wgt
        hx[bin] += cos(rad) * wgt
        hy[bin] += sin(rad) * wgt
        total += wgt
    }
    // Too little color anywhere: monochrome art, a quiet neutral tint.
    if (total < px.size * 0.02f) return ArtHue(0f, 0f, colorful = false)
    // A hue straddling a bin edge (reds at 0/360) counts for both: score each bin with its neighbours.
    var best = 0
    var bestScore = -1f
    for (i in 0 until HueBins) {
        val score = weight[i] + 0.5f * (weight[(i + HueBins - 1) % HueBins] + weight[(i + 1) % HueBins])
        if (score > bestScore) {
            bestScore = score
            best = i
        }
    }
    var sx = 0f
    var sy = 0f
    var sw = 0f
    var ss = 0f
    for (o in -1..1) {
        val i = (best + o + HueBins) % HueBins
        sx += hx[i]
        sy += hy[i]
        sw += weight[i]
        ss += satSum[i]
    }
    var hue = atan2(sy, sx) * (180f / PI_F)
    if (hue < 0f) hue += 360f
    return ArtHue(hue, if (sw > 0f) ss / sw else 0.5f, colorful = true)
}

private const val PI_F = 3.1415927f
