package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsCardCorner = 24.dp
private val SettingsIconSize = 24.dp
private val SettingsIconGap = 16.dp
private val SettingsIconInset = DesignSpacing.SettingsRowHorizontal + SettingsIconSize + SettingsIconGap

/**
 * One row of a Settings card: optional leading [icon], [title] with an optional [subtitle] under it, then
 * the current [value], a custom [trailing] (a switch), and a [chevron] when the row opens something.
 * Without [onClick] the row is not a tap target (a toggle puts its own `toggleable` in [modifier]).
 */
@Composable
internal fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    subtitle: String? = null,
    value: String? = null,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = DesignSpacing.SettingsRowHorizontal, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(SettingsIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(SettingsIconSize), tint = DesignColors.Ink)
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 16.sp, color = DesignColors.Ink))
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = DesignColors.InkSecondary),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (value != null || trailing != null || chevron) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (value != null) {
                    Text(
                        value,
                        style = TextStyle(fontSize = 15.sp, color = DesignColors.InkSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                }
                trailing?.invoke()
                if (chevron) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(SettingsIconSize), tint = DesignColors.InkFaint)
                }
            }
        }
    }
}

@Composable
internal fun SettingsHeader(title: String) {
    Text(
        title,
        style = TextStyle(fontSize = DesignType.Label, fontWeight = FontWeight.SemiBold, color = DesignColors.AccentText),
        modifier = Modifier.semantics { heading() }.padding(
            start = DesignSpacing.SettingsCardInset + DesignSpacing.SettingsRowHorizontal,
            end = DesignSpacing.SettingsCardInset + DesignSpacing.SettingsRowHorizontal,
            top = DesignSpacing.SettingsSectionGap,
            bottom = DesignSpacing.Space8,
        ),
    )
}

@Composable
internal fun SettingsGap() {
    Spacer(Modifier.height(DesignSpacing.SettingsCardInset - 4.dp))
}

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignSpacing.SettingsCardInset)
            .glassPanel(RoundedCornerShape(SettingsCardCorner), DesignColors.SettingsCard, LocalCardHaze.current, opacity = 0.92f, sheenHeight = 96.dp),
        content = content,
    )
}

/** Hairline between two rows; [underIcon] starts it where the title does, as the row's icon sits to its left. */
@Composable
internal fun SettingsDivider(underIcon: Boolean) {
    HorizontalDivider(
        Modifier.padding(start = if (underIcon) SettingsIconInset else DesignSpacing.SettingsRowHorizontal),
        thickness = 0.5.dp,
        color = DesignColors.Divider,
    )
}

/** The round, card-toned button the Settings bar carries at both ends. */
@Composable
internal fun SettingsBarButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            // Clip first so the ripple stays round; the press spring scales the glass with the button.
            .clip(CircleShape)
            .bounceClickable(role = Role.Button, pressedScale = 0.92f, onClick = onClick)
            .glassSurface(CircleShape, DesignColors.SettingsCard, opacity = 0.92f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, Modifier.size(24.dp), tint = DesignColors.Ink)
    }
}
