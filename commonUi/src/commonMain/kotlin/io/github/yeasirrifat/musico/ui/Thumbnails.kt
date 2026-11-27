package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import io.github.yeasirrifat.musico.dynamicengine.yt.YtThumb
import io.github.yeasirrifat.musico.imageloader.AsyncImage
import io.github.yeasirrifat.musico.imageloader.ImageLoader
import io.github.yeasirrifat.musico.imageloader.ImageSource

/** Provided at the App root from [AppGraph.imageLoader]; null keeps every thumb a placeholder box. */
val LocalImageLoader = staticCompositionLocalOf<ImageLoader?> { null }

/** The largest variant: by declared area when sizes are known, else the last (source order ascends). */
internal fun List<YtThumb>.largestThumbUrl(): String? =
    maxByOrNull { (it.w ?: 0).toLong() * (it.h ?: 0) }?.takeIf { (it.w ?: 0) > 0 }?.url ?: lastOrNull()?.url

/**
 * Gray fill + icon shown only while a thumb is loading or failed. Must be passed as
 * [ArtImage]/[ThumbImage] `placeholder` so a loaded bitmap is not drawn over it (GPU overdraw).
 */
@Composable
internal fun BoxScope.ThumbPlaceholder(
    icon: ImageVector,
    iconSize: Dp,
    color: Color = DesignColors.Placeholder,
) {
    Box(Modifier.matchParentSize().background(color))
    Icon(icon, null, Modifier.size(iconSize), tint = DesignColors.PlaceholderIcon)
}

/**
 * Artwork for a track that has none (or whose image failed): a soft two-tone gradient whose hue
 * comes from [seed] (the title), so every track gets its own stable cover and no artwork box is
 * ever empty. The glyph scales with the box, so it suits a 40dp queue tile and the full player alike.
 */
@Composable
internal fun BoxScope.GeneratedArt(seed: String?) {
    val dark = DesignColors.isDark
    val hue = remember(seed) { (((seed ?: "").hashCode() % 360) + 360) % 360 }.toFloat()
    val top = Color.hsv(hue, 0.55f, if (dark) 0.46f else 0.86f)
    val bottom = Color.hsv((hue + 38f) % 360f, 0.62f, if (dark) 0.26f else 0.68f)
    Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(top, bottom))))
    Icon(
        Icons.Default.MusicNote,
        null,
        Modifier.align(Alignment.Center).fillMaxSize(0.42f),
        tint = Color.White.copy(alpha = 0.82f),
    )
}

/**
 * The image layer of a thumbnail box: fills the parent, clipped to [shape].
 * [placeholder] draws only until the bitmap lands (or on failure). The loader picks the variant
 * that covers the measured box (see [thumbRequestSources]) — a video's thumbs share its identity.
 */
@Composable
internal fun BoxScope.ThumbImage(
    thumbs: List<YtThumb>,
    shape: Shape,
    seed: String? = null,
    placeholder: (@Composable BoxScope.() -> Unit)? = null,
) {
    val request = thumbRequestSources(thumbs)
    ImageLayer(request?.first, request?.second.orEmpty(), shape, seed, placeholder)
}

/** One url into the thumbnail box; a YouTube thumbnail url joins its video's identity ([artRequestSources]). */
@Composable
internal fun BoxScope.ArtImage(
    url: String?,
    shape: Shape,
    seed: String? = null,
    placeholder: (@Composable BoxScope.() -> Unit)? = null,
) {
    val request = url?.let(::artRequestSources)
    ImageLayer(request?.first, request?.second.orEmpty(), shape, seed, placeholder)
}

@Composable
private fun BoxScope.ImageLayer(
    key: String?,
    sources: List<ImageSource>,
    shape: Shape,
    seed: String?,
    placeholder: (@Composable BoxScope.() -> Unit)?,
) {
    val loader = LocalImageLoader.current
    if (key == null || sources.isEmpty() || loader == null) {
        // No image to load: a caller's own placeholder, else generated artwork. Never an empty box.
        Box(Modifier.matchParentSize().clip(shape), contentAlignment = Alignment.Center) {
            if (placeholder != null) placeholder() else GeneratedArt(seed)
        }
        return
    }
    if (placeholder != null) {
        AsyncImage(
            loader,
            key,
            sources,
            contentDescription = null,
            modifier = Modifier.matchParentSize().clip(shape),
            contentScale = ContentScale.Crop,
            placeholder = placeholder,
            crossfadeMs = MusicoMotion.Quick,
        )
    } else {
        AsyncImage(
            loader,
            key,
            sources,
            contentDescription = null,
            modifier = Modifier.matchParentSize().clip(shape),
            contentScale = ContentScale.Crop,
            placeholder = { GeneratedArt(seed) },
            crossfadeMs = MusicoMotion.Quick,
        )
    }
}
