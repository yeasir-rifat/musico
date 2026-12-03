package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val ArtCorner = RoundedCornerShape(DesignCorners.Hero)

private val ArtMaxWidth = 420.dp

/**
 * YouTube Music's audio Now Playing hero: one big square cover, centred, with a soft shadow.
 * It eases down a little while paused and springs back up on play, crossfades on every track
 * change, and a sideways swipe on it skips (the same gesture as the mini-player).
 */
@Composable
internal fun SquareAlbumArt(
    url: String?,
    playing: Boolean,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    seed: String? = null,
    /** How far the queue has scrolled the cover away, 0..1: the cover shrinks and fades as it leaves. */
    scrolled: () -> Float = { 0f },
) {
    val scale by animateFloatAsState(
        if (playing) 1f else 0.88f,
        MusicoMotion.SoftSpring,
        label = "albumArtScale",
    )
    // The shadow settles with the cover: a lifted cover casts a wide shadow, a resting one a tight shadow.
    val elevation by animateDpAsState(
        if (playing) 28.dp else 8.dp,
        MusicoMotion.move(MusicoMotion.Emphasized),
        label = "albumArtShadow",
    )
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val f = scrolled()
                val leaving = 1f - 0.14f * f
                scaleX = leaving
                scaleY = leaving
                alpha = 1f - 0.85f * f
            }
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .swipeToSkip(onNext = onNext, onPrevious = onPrevious),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .widthIn(max = ArtMaxWidth)
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(elevation, ArtCorner, clip = false)
                .clip(ArtCorner)
                .background(DesignColors.Placeholder),
        ) {
            // Crossfade's own boxes wrap their content, and ArtImage fills its parent with
            // matchParentSize (which adds no size of its own): without fillMaxSize here the
            // art measured 0x0 and only the grey box behind it showed.
            Crossfade(
                url,
                modifier = Modifier.fillMaxSize(),
                animationSpec = MusicoMotion.move(MusicoMotion.Emphasized),
                label = "albumArt",
            ) { shown ->
                Box(Modifier.fillMaxSize()) { ArtImage(shown, ArtCorner, seed = seed) }
            }
        }
    }
}

/** The cover blurred and dimmed behind the hero, fading into the page surface at the bottom. */
@Composable
internal fun BoxScope.AmbientArtBackdrop(url: String?, seed: String? = null) {
    Box(Modifier.matchParentSize().clipToBounds()) {
        Crossfade(
            url,
            modifier = Modifier.fillMaxSize(),
            animationSpec = MusicoMotion.move(MusicoMotion.Backdrop),
            label = "ambientArt",
        ) { shown ->
            Box(Modifier.fillMaxSize().blur(56.dp).graphicsLayer { alpha = 0.45f }) { ArtImage(shown, RoundedCornerShape(0.dp), seed = seed) }
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    1f to DesignColors.Surface,
                ),
            ),
        )
    }
}
