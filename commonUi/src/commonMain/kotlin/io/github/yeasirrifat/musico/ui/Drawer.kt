package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.app_name
import io.github.yeasirrifat.musico.ui.resources.badge_premium
import io.github.yeasirrifat.musico.ui.resources.update_check
import io.github.yeasirrifat.musico.ui.resources.musico_logo_square
import io.github.yeasirrifat.musico.ui.resources.musico_logo_transparent
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The premium badge's red chip (mockup values; dark counterparts keep the same relationships). */
private val BrandGreenInk: Color @Composable get() = if (DesignColors.isDark) Color(0xFFFF6B6B) else Color(0xFFCC0000)
private val BrandGreenBg: Color @Composable get() = if (DesignColors.isDark) Color(0xFF3A1414) else Color(0xFFFDECEC)
private val BrandGreenBorder: Color @Composable get() = if (DesignColors.isDark) Color(0xFF5A1F1F) else Color(0xFFF5C6C6)

/** The logo, clipped to its disc here: clipped layer by layer, the rim's antialiasing compounds into a hard step. */
@Composable
internal fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(Res.drawable.musico_logo_square),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}

/** The logo with no background and no clip, for the black drawer header. */
@Composable
internal fun DrawerLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(Res.drawable.musico_logo_transparent),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/** The sections the app's navigation lists, on both the drawer and the rail. */
internal fun listedSections(showCatalogue: Boolean, guest: Boolean, showDonate: Boolean): List<AppSection> =
    AppSection.entries
        .filter { it != AppSection.Catalogue || showCatalogue }
        .filter { it != AppSection.PlayAgain } // removed from the sidebar (Rewind/Play again)
        .filter { it != AppSection.Donate } // removed from the sidebar
        .filter { it != AppSection.Telegram } // removed from the sidebar
        .filter { it != AppSection.Feedback } // replaced by Dev. Info.

/** Everything behind the open drawer is dimmed by this (light: the page stays readable). */
internal val DrawerScrim = Color.Black.copy(alpha = 0.45f)

// The drawer follows the active theme (light, dark or AMOLED) through DesignColors.
private val DrawerBlack: Color @Composable get() = DesignColors.Surface
private val DrawerText: Color @Composable get() = DesignColors.Ink
private val DrawerIcon: Color @Composable get() = DesignColors.Ink
private val DrawerMuted: Color @Composable get() = DesignColors.InkSecondary
private val DrawerDivider: Color @Composable get() = DesignColors.Divider
private val DrawerActiveText: Color @Composable get() = DesignColors.AccentText

/** The navigation drawer: themed sheet (light, dark or AMOLED), brand header, one evenly spaced list of sections. */
@Composable
fun AppDrawer(
    section: AppSection,
    appVersion: String?,
    onSelect: (AppSection) -> Unit,
    showCatalogue: Boolean = false,
    guest: Boolean = false,
    /** The updater: "Check for update" is highlighted while it has an update waiting. */
    updates: AppUpdates? = null,
    /** "Check for update", or null where the app cannot update itself (iOS). */
    onCheckUpdate: (() -> Unit)? = null,
    /** Shows the PREMIUM badge. */
    premium: Boolean = false,
    /** Lists Donate (only where a donation screen exists). */
    showDonate: Boolean = false,
    websiteUrl: String = AppLinks(null).website,
    /** Whether the drawer is open: each opening lands keyboard focus on the current section's item. */
    open: Boolean = false,
    /** The window inset the drawer's parent pads at its start: the sheet reaches under it, or a closed drawer leaves only the parent, not the window. */
    startInset: Dp = 0.dp,
) {
    ModalDrawerSheet(
        modifier = Modifier.offset(x = -startInset).width(DrawerSheetWidth + startInset),
        drawerContainerColor = DrawerBlack,
        drawerShape = RoundedCornerShape(0.dp),
        windowInsets = WindowInsets(0),
    ) {
        Column(Modifier.fillMaxHeight().padding(start = startInset)) {
            val updateStatus = updates?.status?.collectAsStateWithLifecycle()?.value
            val updateWaiting = updateStatus is AppUpdateStatus.Offered
            DrawerHeader(appVersion, premium, onCheckUpdate, updateWaiting, websiteUrl)
            HorizontalDivider(color = DrawerDivider)
            val listed = listedSections(showCatalogue, guest, showDonate)
            // Keyed on open: Material3's drawer keeps its content composed while closed.
            val activeItemFocus = remember { FocusRequester() }
            LaunchedEffect(open) {
                if (open && section in listed) activeItemFocus.requestFocus()
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).listKeyboardNavigation().padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(DrawerItemGap),
            ) {
                listed.forEach { s ->
                    val active = s == section
                    DrawerItem(s, active = active, focusRequester = if (active) activeItemFocus else null, onDark = true) { onSelect(s) }
                }
            }
        }
    }
}

@Composable
private fun DrawerHeader(appVersion: String?, premium: Boolean, onCheckUpdate: (() -> Unit)?, updateWaiting: Boolean, websiteUrl: String) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 28.dp, bottom = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            DrawerLogo(56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.app_name),
                        style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = DrawerText),
                    )
                    if (premium) {
                        PremiumBadge()
                    }
                }
                appVersion?.let {
                    Text(it, style = TextStyle(fontSize = 12.sp, color = DrawerMuted))
                }
            }
        }
        DrawerLinks(onCheckUpdate, updateWaiting, websiteUrl, onDark = true)
    }
}

@Composable
internal fun PremiumBadge() {
    Text(
        stringResource(Res.string.badge_premium),
        style = TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.54.sp,
            color = BrandGreenInk,
        ),
        modifier = Modifier
            .background(BrandGreenBg, RoundedCornerShape(4.dp))
            .border(1.dp, BrandGreenBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Text links under the logo, as in MusicoLegacy's drawer header; accent and a trailing dot while an update is waiting. */
@Composable
internal fun DrawerLinks(onCheckUpdate: (() -> Unit)?, updateWaiting: Boolean, websiteUrl: String, onDark: Boolean = false) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.padding(top = DesignSpacing.Space16)) {
        if (onCheckUpdate != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeaderLink(stringResource(Res.string.update_check), highlighted = updateWaiting, onDark = onDark, onClick = onCheckUpdate)
                if (updateWaiting) {
                    Box(Modifier.size(DesignSpacing.Space8).background(DesignColors.Accent, CircleShape))
                }
            }
        }
        HeaderLink("yeasir-rifat.github.io/musico", onDark = onDark) { uriHandler.openUri(websiteUrl) }
    }
}

@Composable
private fun HeaderLink(text: String, highlighted: Boolean = false, onDark: Boolean = false, onClick: () -> Unit) {
    val rest = if (onDark) DrawerMuted else DesignColors.InkSecondary
    Text(
        text,
        style = TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) DesignColors.AccentText else rest,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(DesignSpacing.Space4))
            .bounceClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(DesignSpacing.Space4),
    )
}

@Composable
internal fun DrawerItem(
    section: AppSection,
    active: Boolean,
    focusRequester: FocusRequester? = null,
    iconStart: Dp = DrawerIconStart,
    onDark: Boolean = false,
    onClick: () -> Unit,
) = DrawerRow(section.icon, section.hasBrandIcon, stringResource(section.label), active, focusRequester, iconStart, onDark, onClick)

@Composable
private fun DrawerRow(
    icon: ImageVector,
    brandIcon: Boolean,
    label: String,
    active: Boolean,
    focusRequester: FocusRequester?,
    iconStart: Dp,
    onDark: Boolean,
    onClick: () -> Unit,
) {
    val focusMod = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    if (onDark) {
        // Every row: same 48dp height, same icon slot, same start; only the label turns red when selected.
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).then(focusMod)
                .clip(RoundedCornerShape(12.dp))
                .bounceClickable(pressedScale = 0.97f, onClick = onClick)
                .semantics { selected = active },
        ) {
            Row(
                Modifier.fillMaxWidth().height(DrawerItemHeight).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(DrawerIconSize), contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        null,
                        Modifier.size(DrawerIconSize),
                        tint = if (brandIcon) Color.Unspecified else DrawerIcon,
                    )
                }
                Text(
                    label,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) DrawerActiveText else DrawerText,
                    ),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        return
    }
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().then(focusMod)
            .bounceClickable(pressedScale = 0.97f, onClick = onClick)
            .semantics { selected = active }
            .background(if (active) scheme.primaryContainer else Color.Transparent),
    ) {
        if (active) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .size(width = 3.dp, height = 33.dp)
                    .background(DesignColors.Accent, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(start = iconStart, end = DrawerIconStart, top = 11.dp, bottom = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                null,
                Modifier.size(DrawerIconSize),
                tint = if (brandIcon) Color.Unspecified else if (active) scheme.onPrimaryContainer else DesignColors.Ink,
            )
            val labelStyle = when {
                active -> TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = scheme.onPrimaryContainer)
                else -> TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DesignColors.InkStrong)
            }
            Text(label, style = labelStyle, modifier = Modifier.weight(1f))
        }
    }
}

private val DrawerSheetWidth = 300.dp
internal val DrawerIconSize = DesignSpacing.Space24
private val DrawerIconStart = 20.dp
private val DrawerItemHeight = 48.dp
private val DrawerItemGap = 4.dp
