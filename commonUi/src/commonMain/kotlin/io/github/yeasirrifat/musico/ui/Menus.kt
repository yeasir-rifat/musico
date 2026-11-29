package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/** The one corner radius of every popup menu. */
private val MenuShape = RoundedCornerShape(14.dp)

/**
 * The app's popup menu: a raised, softly rounded surface with a hairline edge, so every ⋮ and dropdown
 * looks the same in light, dark and AMOLED. Use it in place of Material's `DropdownMenu`.
 */
@Composable
internal fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.glassSheen(72.dp),
        shape = MenuShape,
        containerColor = DesignColors.SurfaceElevated.copy(alpha = glassOverlayOpacity(solid = 0.93f)),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = glassBorder(),
    ) {
        // Composed only while the menu is open: the shell behind it blurs and dims for exactly that long.
        GlassOverlayPresence()
        content()
    }
}

/**
 * A thin divider along the bottom of a menu row, inset like a list's separators. Pass `show = false` on the
 * last row so the menu does not end on a line.
 */
@Composable
internal fun Modifier.menuHairline(show: Boolean = true): Modifier {
    if (!show) return this
    val color = DesignColors.Divider
    return drawBehind {
        val inset = 16.dp.toPx()
        val y = size.height - 0.5.dp.toPx() / 2
        drawLine(color, Offset(inset, y), Offset(size.width - inset, y), strokeWidth = 0.5.dp.toPx())
    }
}
