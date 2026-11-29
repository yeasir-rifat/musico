package io.github.yeasirrifat.musico.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/**
 * List-item motion shared by the lazy lists: when a row is removed, added or re-sorted, the rows
 * around it glide to their new place (and a removed row fades out) instead of jumping. The specs
 * are the foundation defaults; reduced motion ([MusicoMotion.reduced]) turns all of it off.
 */
private val GlideFade: FiniteAnimationSpec<Float> = spring(stiffness = Spring.StiffnessMediumLow)
private val GlidePlacement: FiniteAnimationSpec<IntOffset> =
    spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

/** [fadeIn] false for rows that already run their own entrance animation (the Discover feed). [placement] false
 *  for a row the user is holding, which positions itself under the finger. */
internal fun LazyItemScope.glide(fadeIn: Boolean = true, placement: Boolean = true): Modifier {
    val off = MusicoMotion.reduced
    return Modifier.animateItem(
        fadeInSpec = if (fadeIn && !off) GlideFade else null,
        placementSpec = if (off || !placement) null else GlidePlacement,
        fadeOutSpec = if (off) null else GlideFade,
    )
}

internal fun LazyGridItemScope.glide(fadeIn: Boolean = true): Modifier {
    val off = MusicoMotion.reduced
    return Modifier.animateItem(
        fadeInSpec = if (fadeIn && !off) GlideFade else null,
        placementSpec = if (off) null else GlidePlacement,
        fadeOutSpec = if (off) null else GlideFade,
    )
}

/** [content] wrapped so the row glides: for row composables that take no modifier of their own. */
@Composable
internal fun LazyItemScope.Glide(content: @Composable () -> Unit) {
    Box(glide()) { content() }
}

@Composable
internal fun LazyGridItemScope.Glide(content: @Composable () -> Unit) {
    Box(glide()) { content() }
}

/**
 * One list key per item: `prefix:id`, with a `#n` suffix on repeats. A feed or history may list the
 * same id twice, and a repeated key crashes a lazy list, so the keys are made unique here.
 */
internal fun <T> uniqueKeys(prefix: String, items: List<T>, id: (T) -> String): List<String> {
    val seen = HashMap<String, Int>()
    return items.map { item ->
        val base = "$prefix:${id(item)}"
        val n = seen[base] ?: 0
        seen[base] = n + 1
        if (n == 0) base else "$base#$n"
    }
}
