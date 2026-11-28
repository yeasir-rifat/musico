package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * YouTube's loading language: while a feed loads it shows the shape of what is coming, a soft sweep of
 * light across gray cards, instead of a lone spinner. Once the content lands its cards rise in one after
 * another ([feedEntrance]).
 */
@Composable
internal fun FeedSkeleton(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().clearAndSetSemantics {}) {
        val width = railStableWidth(maxWidth)
        val metrics = gridMetricsFor(width)
        val layout = feedLayoutFor(width)
        val columns = if (layout != FeedLayout.Grid) 1 else gridColumnsFor(width)
        Column(
            Modifier.fillMaxSize().padding(horizontal = metrics.margin, vertical = DesignSpacing.Space8),
            verticalArrangement = Arrangement.spacedBy(DesignSpacing.Space16),
        ) {
            repeat(if (columns == 1) 4 else 3) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(metrics.gutter)) {
                    repeat(columns) { SkeletonCard(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** A feed card's silhouette: 16:9 picture, round avatar, two text lines. */
@Composable
private fun SkeletonCard(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(DesignSpacing.Space8)) {
        Spacer(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).shimmer())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.size(36.dp).clip(CircleShape).shimmer())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.fillMaxWidth(0.92f).height(14.dp).clip(RoundedCornerShape(4.dp)).shimmer())
                Spacer(Modifier.fillMaxWidth(0.6f).height(12.dp).clip(RoundedCornerShape(4.dp)).shimmer())
            }
        }
    }
}

/** A gray block with a soft band of light sweeping across it, left to right, on a loop. */
internal fun Modifier.shimmer(): Modifier = composed {
    // Reduced motion: no sweep, just the resting gray block.
    val phase = if (MusicoMotion.reduced) {
        null
    } else {
        rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmerPhase",
        )
    }
    val base = DesignColors.Placeholder
    val glow = lerp(base, DesignColors.InkStrong, 0.10f)
    drawBehind {
        drawRect(base)
        val band = size.width * 0.8f
        // The band starts fully off the left edge and ends fully off the right one.
        val center = -band / 2f + (size.width + band) * (phase?.value ?: 0f)
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, glow, Color.Transparent),
                startX = center - band / 2f,
                endX = center + band / 2f,
            ),
        )
    }
}

/**
 * Whether the feed's cards should rise in as they first appear: armed while a feed is loading (so
 * the first content of a fresh load animates), and disarmed shortly after it lands, so a tab switch to
 * an already-loaded feed, a chip tap or a scroll-back never replays it.
 */
@Stable
internal class FeedEntrance {
    var armed = false
}

internal val LocalFeedEntrance = compositionLocalOf<FeedEntrance?> { null }

/** Only the cards in the first screenful animate; further ones are scrolled to, not arrived at. */
private const val FeedEntranceMaxItems = 10
private const val FeedEntranceStaggerMs = 45L

/** Rise-and-fade entrance for feed card number [index]: each waits a beat after the one before it. */
@Composable
internal fun Modifier.feedEntrance(index: Int): Modifier {
    val entrance = LocalFeedEntrance.current
    val animate = remember { entrance != null && entrance.armed && index < FeedEntranceMaxItems }
    if (!animate) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * FeedEntranceStaggerMs)
        progress.animateTo(1f, tween(MusicoMotion.Emphasized, easing = MusicoMotion.Decelerate))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}
