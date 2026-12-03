package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A small icon action: the glyph centered in a [hitSize] circular hover/press target — the standard
 * is a 24dp glyph with 8dp around it (40dp).
 */
@Composable
fun ActionIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    hitSize: Dp = 40.dp,
    tint: Color = DesignColors.InkMuted,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ActionIconBox(
        modifier,
        Modifier.a11yActionLabel(contentDescription)
            .bounceClickable(enabled = enabled, role = Role.Button, pressedScale = 0.88f, onClick = onClick),
        hitSize,
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = tint.forEnabled(enabled))
    }
}

@Composable
fun ActionIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    hitSize: Dp = 40.dp,
    tint: Color = DesignColors.InkMuted,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ActionIconBox(
        modifier,
        Modifier.a11yActionLabel(contentDescription)
            .bounceClickable(enabled = enabled, role = Role.Button, pressedScale = 0.88f, onClick = onClick),
        hitSize,
    ) {
        Icon(painter, null, Modifier.size(iconSize), tint = tint.forEnabled(enabled))
    }
}

/** An on/off [ActionIcon]. Keep [contentDescription] fixed — screen readers announce [checked] themselves. */
@Composable
fun ToggleActionIcon(
    icon: ImageVector,
    contentDescription: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    hitSize: Dp = 40.dp,
    tint: Color = DesignColors.InkMuted,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val tick = rememberToggleTick()
    ActionIconBox(
        modifier,
        Modifier.a11yActionLabel(contentDescription)
            .bounceToggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    tick()
                    onCheckedChange(it)
                },
            ),
        hitSize,
    ) {
        Icon(icon, null, Modifier.size(iconSize).popOnChecked(checked), tint = tint.forEnabled(enabled))
    }
}

/** A disabled control's content is dimmed, so it never looks tappable (callers no longer hand-tint it). */
private fun Color.forEnabled(enabled: Boolean): Color = if (enabled) this else copy(alpha = alpha * DesignAlpha.Disabled)

@Composable
private fun ActionIconBox(
    modifier: Modifier,
    interaction: Modifier,
    hitSize: Dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(hitSize)
            .clip(CircleShape)
            .then(interaction),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
