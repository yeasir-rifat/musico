package io.github.yeasirrifat.musico.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The wireframe design language (design/final/…html) as a resolvable palette: the mockups are the
 * light theme (white surfaces, near-black #333 text, gray placeholders, the orange accent); the
 * dark palette mirrors each role on near-black surfaces. Composables read the active palette
 * through [DesignColors] — the call sites look exactly like the old constant object.
 *
 * On-artwork chrome (badge fills/scrims and text over thumbnails or video) is NOT part of the
 * palette split: it sits on imagery, not on the surface, so it keeps fixed colors in both themes
 * ([BadgeInk], [BadgeScrim], and the raw white/dark literals in the player and badge composables).
 */
@Immutable
data class DesignPalette(
    val isDark: Boolean,
    val Accent: Color,
    /** Strongest text — big titles (mockup #1A–#22 blacks). */
    val InkStrong: Color,
    val Ink: Color,
    val InkMuted: Color,
    val InkSoft: Color,
    val InkSecondary: Color,
    val InkFaint: Color,
    val IconDots: Color,
    /** Text/icons on an [InkStrong]-filled control (the play button, selected pills). */
    val OnInk: Color,
    /** Text/icons on an [Accent]-filled control (Sign in, Send, Retry). */
    val OnAccent: Color,
    val Placeholder: Color,
    val PlaceholderDim: Color,
    val PlaceholderIcon: Color,
    val StackNear: Color,
    val StackFar: Color,
    val StackTab: Color,
    val Outline: Color,
    val OutlineSoft: Color,
    val Divider: Color,
    val DividerMini: Color,
    val Surface: Color,
    val SurfaceDim: Color,
    val SurfaceElevated: Color,
    /** Settings section card fill — one visible step off [Surface] in both themes. */
    val SettingsCard: Color,
    /** The search input's gray pill fill. */
    val FieldPill: Color,
    val BrandGreen: Color,
) {
    /**
     * The accent as SMALL TEXT on a surface (section headers, text buttons, focused labels). Pure
     * [Accent] red is 4.0:1 on white — under AA's 4.5 for normal-size text — so text takes a step
     * darker in light themes and a step lighter in dark ones (≥4.5:1 on Surface, SettingsCard and
     * raised surfaces in all three themes). Fills, icons, indicators and progress keep [Accent].
     */
    val AccentText: Color
        get() = if (isDark) lerp(Accent, Color.White, 0.3f) else lerp(Accent, Color.Black, 0.15f)

    /** On-artwork badge fill — fixed across themes (sits on imagery, not the surface). */
    val BadgeInk = Color(0xFF333333)
    val BadgeScrim = Color(0xB8000000)
    val WatchedTrack = Color(0x66FFFFFF)
    val WatchedFill = Color(0xFFFF0000)
}

/** The accent when the user has not picked one. */
val DefaultAccent = Color(0xFFFF0000) // YouTube red

val LightDesignColors = DesignPalette(
    isDark = false,
    Accent = DefaultAccent,
    InkStrong = Color(0xFF0F0F0F),
    Ink = Color(0xFF0F0F0F),
    InkMuted = Color(0xFF3F3F3F),
    InkSoft = Color(0xFF606060),
    InkSecondary = Color(0xFF606060),
    InkFaint = Color(0xFF767676), // 4.5:1 on white (was #909090, 3.2:1)
    IconDots = Color(0xFF606060),
    OnInk = Color.White,
    OnAccent = Color.White,
    Placeholder = Color(0xFFE5E5E5),
    PlaceholderDim = Color(0xFFEBEBEB),
    PlaceholderIcon = Color(0xFFAAAAAA),
    StackNear = Color(0xFFEDEDED),
    StackFar = Color(0xFFF4F4F4),
    StackTab = Color(0xFFEDEDED),
    Outline = Color(0xFFCCCCCC),
    OutlineSoft = Color(0xFFE6E6E6),
    Divider = Color(0xFFEDEDED),
    DividerMini = Color(0xFFEDEDED),
    Surface = Color(0xFFFFFFFF),
    SurfaceDim = Color(0xFFF7F7F8),
    SurfaceElevated = Color(0xFFF1F1F3),
    SettingsCard = Color(0xFFF4F4F5),
    FieldPill = Color(0xFFF1F1F3),
    BrandGreen = DefaultAccent, // legacy name; no green anywhere — YouTube red
)

val DarkDesignColors = DesignPalette(
    isDark = true,
    Accent = DefaultAccent,
    InkStrong = Color(0xFFFFFFFF),
    Ink = Color(0xFFF1F1F1),
    InkMuted = Color(0xFFD0D0D0),
    InkSoft = Color(0xFFAAAAAA),
    InkSecondary = Color(0xFFAAAAAA),
    InkFaint = Color(0xFF8A8A8A), // ≥4.5:1 on Surface/SettingsCard/raised (was #717171, 3.9:1)
    IconDots = Color(0xFFAAAAAA),
    OnInk = Color(0xFF141414),
    OnAccent = Color.White,
    // YouTube-style dark: near-black #0F0F0F ground, #181818/#212121 raised surfaces, #272727 chips and
    // placeholders, and #AAAAAA secondary text; Amoled below drops every ground to pure black.
    Placeholder = Color(0xFF272727),
    PlaceholderDim = Color(0xFF222222),
    PlaceholderIcon = Color(0xFF717171),
    StackNear = Color(0xFF303030),
    StackFar = Color(0xFF272727),
    StackTab = Color(0xFF2C2C2C),
    Outline = Color(0xFF4D4D4D),
    OutlineSoft = Color(0xFF383838),
    Divider = Color(0xFF242424),
    DividerMini = Color(0xFF242424),
    Surface = Color(0xFF0F0F0F),
    SurfaceDim = Color(0xFF181818),
    SurfaceElevated = Color(0xFF222222),
    SettingsCard = Color(0xFF1C1C1C),
    FieldPill = Color(0xFF272727),
    BrandGreen = DefaultAccent,
)

/**
 * Dark with a pure-black ground for OLED screens. Only the page ground is #000; raised layers
 * (mini player, cards, sheets, pills) keep a faint step so they stay separable instead of
 * collapsing into one flat black, and hairlines are dimmer so black areas stay quiet.
 */
val AmoledDesignColors = DarkDesignColors.copy(
    Surface = Color.Black,
    SurfaceDim = Color(0xFF0A0A0A),
    SurfaceElevated = Color(0xFF141414),
    SettingsCard = Color(0xFF0E0E0E),
    FieldPill = Color(0xFF1A1A1A),
    Placeholder = Color(0xFF1A1A1A),
    PlaceholderDim = Color(0xFF151515),
    Divider = Color(0xFF1A1A1A),
    DividerMini = Color(0xFF1A1A1A),
    OutlineSoft = Color(0xFF2A2A2A),
)

/** [AppSettings.theme] value → whether the UI is dark; "" follows the system. */
fun isDarkTheme(theme: String, systemDark: Boolean): Boolean = when (theme) {
    "light" -> false
    "dark", "amoled" -> true
    else -> systemDark
}

/** [AppSettings.themeAccent] value (`RRGGBB`) → its color; blank or malformed is [DefaultAccent]. */
fun accentColorOf(hex: String): Color {
    // The theme is fixed to YouTube red: a stored custom accent is ignored.
    return DefaultAccent
}

/** The lightest an accent may be: white text on it (Sign in, Send) stays readable. The default sits right at it. */
const val MaxAccentLuminance = 0.3f

/** [color] darkened (same hue and saturation) until its luminance is at most [MaxAccentLuminance]. */
fun darkenedAccent(color: Color): Color {
    if (color.luminance() <= MaxAccentLuminance) return color
    var low = 0f
    var high = 1f
    repeat(16) {
        val mid = (low + high) / 2f
        if (Color(color.red * mid, color.green * mid, color.blue * mid).luminance() <= MaxAccentLuminance) low = mid else high = mid
    }
    return Color(color.red * low, color.green * low, color.blue * low)
}

fun accentHexOf(color: Color): String {
    fun channel(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
    return (channel(color.red) + channel(color.green) + channel(color.blue)).uppercase()
}

/** The palette for [AppSettings.theme] and [AppSettings.themeAccent]. */
fun designPaletteFor(theme: String, systemDark: Boolean, accentHex: String = ""): DesignPalette {
    val base = when {
        theme == "amoled" -> AmoledDesignColors
        isDarkTheme(theme, systemDark) -> DarkDesignColors
        else -> LightDesignColors
    }
    val accent = accentColorOf(accentHex)
    return if (accent == base.Accent) base else base.copy(Accent = accent)
}

val LocalDesignColors = staticCompositionLocalOf { LightDesignColors }

/** The active theme's palette — reads like the old `object DesignColors` at every call site. */
val DesignColors: DesignPalette
    @Composable @ReadOnlyComposable
    get() = LocalDesignColors.current

/** Alpha tokens shared by every component state. */
object DesignAlpha {
    /** Content of a disabled control (the Material convention). */
    const val Disabled = 0.38f
}

/**
 * The text sizes the app actually uses, named. New and shared UI takes its size from here instead of
 * a bare `NN.sp`; screens adopt it as they are redesigned (the raw literals still in screens are the
 * same values, so adoption changes nothing visually).
 */
object DesignType {
    val Micro = 11.sp
    val Caption = 12.sp
    val Label = 13.sp
    val Body = 14.sp
    val BodyLarge = 15.sp
    val Title = 16.sp
}

/** Label size of every chip and pill (filters, sort, tags, CTAs, Library actions). */
internal val ChipTextSize = 13.5.sp

/**
 * The spacing scale: every layout spacing (margins, gaps, paddings between elements) is one of
 * these steps — component-internal geometry (pill insets, badge chrome, the 5dp stack tab) is
 * shape, not rhythm, and stays free. Feed layout bands live in `feedLayoutFor`: `<320dp` square
 * list, 16:9 list up to `FEED_GRID_MIN_WIDTH` (580dp, two 270dp cards), then the grid — the most
 * columns keeping cards ≥270dp wide (`gridColumnsFor`; 3 columns from 890dp).
 */
object DesignSpacing {
    val Space2 = 2.dp
    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space16 = 16.dp
    val Space24 = 24.dp
    val Space32 = 32.dp
    val Space48 = 48.dp

    /** Window edge margin, compact/medium windows. */
    val MarginCompact = Space16

    /** Window edge margin, expanded (`≥840dp`) windows. */
    val MarginExpanded = Space24

    /** Navigation rail widths. Off the step scale: collapsed fits a 48dp target plus 12dp each side,
     *  expanded is wide enough for a 16:9 picture over the section labels. */
    val RailCollapsedWidth = 72.dp
    val RailExpandedWidth = 280.dp

    /** Between grid cards (expanded windows; mobile-class uses [Space8]). */
    val Gutter = Space16

    /** Feed list rows' vertical inset — rows sit 2× this apart. Deliberately off the step scale:
     *  [Space8]'s 16dp rhythm read cramped against 92dp thumbs (review 2026-07-31) and the next
     *  step doubles it, so the row rhythm takes the midpoint. */
    val ListRowVertical = 10.dp

    /** Vertical gap between grid rows, every width class (the compact gutter stays horizontal). */
    val GridRowGap = Space16

    /** Settings row insets inside a section card. Vertical is off the step scale — the rows were tuned
     *  to this rhythm before the scale existed. */
    val SettingsRowHorizontal = Space16
    val SettingsRowVertical = 14.dp

    /** Settings section card: its margin from the screen edge, corner, and the gap above each header. */
    val SettingsCardInset = Space16
    val SettingsCardCorner = 12.dp
    val SettingsSectionGap = Space24

    /** Row insets inside the elevated-bar picker dialog ([ElevatedBarDialog]) — the choice rows align
     *  with the title (24) and take a 12 midpoint vertical, matching the content-region picker. */
    val DialogRowHorizontal = Space24
    val DialogRowVertical = 12.dp

    /** Max width for a single-column form (Feedback) — full-bleed text fields on an expanded
     *  window read as ribbons, so the column caps here and centers; matches [ElevatedBarDialog]'s
     *  560 max so forms and dialogs share one content width. */
    val FormMaxWidth = 560.dp
}

/**
 * Per-window-class grid metrics. [inset] is each card's hover/ripple breathing room — half the
 * gutter, so cards sit exactly one gutter apart with zero structural row spacing (callers lay rows
 * with `margin - inset` edges and `gutter - 2×inset` gaps).
 */
class GridMetrics(val margin: androidx.compose.ui.unit.Dp, val gutter: androidx.compose.ui.unit.Dp) {
    val inset = gutter / 2
}

fun gridMetricsFor(windowWidth: androidx.compose.ui.unit.Dp): GridMetrics {
    val expanded = windowWidth >= 840.dp
    return GridMetrics(
        margin = if (expanded) DesignSpacing.MarginExpanded else DesignSpacing.MarginCompact,
        gutter = if (expanded) DesignSpacing.Gutter else DesignSpacing.Space8,
    )
}

private fun schemeFor(c: DesignPalette) = with(c) {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    base.copy(
        primary = Accent,
        onPrimary = OnAccent,
        secondary = Ink,
        onSecondary = OnInk,
        tertiary = BrandGreen,
        background = Surface,
        onBackground = Ink,
        surface = Surface,
        onSurface = Ink,
        surfaceVariant = Placeholder,
        onSurfaceVariant = InkSecondary,
        primaryContainer = lerp(Surface, Accent, if (isDark) 0.3f else 0.15f),
        onPrimaryContainer = if (isDark) lerp(Accent, Color.White, 0.35f) else lerp(Accent, Color.Black, 0.4f),
        secondaryContainer = if (isDark) Color(0xFF272727) else Color(0xFFF2F2F2),
        onSecondaryContainer = Ink,
        surfaceContainer = SurfaceDim,
        surfaceContainerLow = SurfaceDim,
        surfaceContainerHigh = SurfaceElevated,
        surfaceContainerHighest = Placeholder,
        outline = Outline,
        outlineVariant = DividerMini,
        scrim = BadgeScrim,
    )
}

/** Streaming-app corners: 12dp thumbnails and cards, 16dp sheets, 28dp dialogs. */
val MusicoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Shared corner tokens so Home, Library, Search, Downloads and the player agree. */
object DesignCorners {
    /** Thumbnails and cover art in lists and grids. */
    val Thumb = 12.dp

    /** Small art inside dense rows (queue, search results). */
    val ThumbSmall = 10.dp

    /** Floating surfaces: the mini player and highlighted rows. */
    val Floating = 16.dp

    /** The big Now Playing artwork. */
    val Hero = 20.dp
}

/** Default Material type scale with firmer titles and a little tracking on small labels (fonts are added in [MusicoTheme] via [withFontFamily]). */
private val BaseTypography = Typography()
val MusicoTypography = Typography(
    headlineLarge = BaseTypography.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    titleSmall = BaseTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseTypography.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(lineHeight = 20.sp),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = BaseTypography.labelMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    labelSmall = BaseTypography.labelSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
)

@Composable
fun MusicoTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MusicoTheme(if (dark) DarkDesignColors else LightDesignColors, content)

@Composable
fun MusicoTheme(palette: DesignPalette, content: @Composable () -> Unit) {
    val scheme = remember(palette) { schemeFor(palette) }
    CompositionLocalProvider(LocalDesignColors provides palette) {
        SyncSystemBars(palette.isDark)
        val fonts = rememberMusicoFonts()
        val typography = remember(fonts) { MusicoTypography.withFontFamily(fonts.latin) }
        MaterialTheme(colorScheme = scheme, shapes = MusicoShapes, typography = typography) {
            // No root Surface sets it, so an uncolored Text would fall back to black in dark theme.
            CompositionLocalProvider(LocalContentColor provides palette.Ink, LocalMusicoFonts provides fonts) {
                AccentRipple(palette.Accent, content)
            }
        }
    }
}

/** Every hover/press background renders in the accent (at the ripple's own alphas). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AccentRipple(accent: Color, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalRippleConfiguration provides
            androidx.compose.material3.RippleConfiguration(color = accent),
        content = content,
    )
}
