package io.github.yeasirrifat.musico.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import io.github.yeasirrifat.musico.ui.resources.Res
import io.github.yeasirrifat.musico.ui.resources.hind_siliguri_bold
import io.github.yeasirrifat.musico.ui.resources.hind_siliguri_light
import io.github.yeasirrifat.musico.ui.resources.hind_siliguri_medium
import io.github.yeasirrifat.musico.ui.resources.hind_siliguri_regular
import io.github.yeasirrifat.musico.ui.resources.hind_siliguri_semibold
import io.github.yeasirrifat.musico.ui.resources.lato_bold
import io.github.yeasirrifat.musico.ui.resources.lato_light
import io.github.yeasirrifat.musico.ui.resources.lato_regular
import org.jetbrains.compose.resources.Font

/**
 * The UI typefaces: [latin] (Lato, Light → Bold) for English, [bengali] (Hind Siliguri, Light → Bold)
 * for Bengali script. The font files live in `composeResources/font/`.
 *
 * Compose never falls back from one app font family to another per glyph, so the two scripts are
 * told apart per text: [Text] (below) uses [bengali] when the string holds Bengali characters and
 * [latin] otherwise. Material's own labels (button text, etc.) take [latin] from the theme typography.
 */
@Immutable
class MusicoFonts(val latin: FontFamily, val bengali: FontFamily)

/** Null outside [MusicoTheme]: [Text] then behaves exactly like Material's. */
val LocalMusicoFonts = compositionLocalOf<MusicoFonts?> { null }

@Composable
internal fun rememberMusicoFonts(): MusicoFonts {
    // Lato has no Medium/Black file bundled here: Medium uses Regular, Black uses Bold. Drop real
    // lato_medium.ttf / lato_black.ttf into composeResources/font and point these two at them.
    val lato = listOf(
        Font(Res.font.lato_light, FontWeight.Light),
        Font(Res.font.lato_regular, FontWeight.Normal),
        Font(Res.font.lato_regular, FontWeight.Medium),
        Font(Res.font.lato_bold, FontWeight.Bold),
        Font(Res.font.lato_bold, FontWeight.Black),
    )
    val hind = listOf(
        Font(Res.font.hind_siliguri_light, FontWeight.Light),
        Font(Res.font.hind_siliguri_regular, FontWeight.Normal),
        Font(Res.font.hind_siliguri_medium, FontWeight.Medium),
        Font(Res.font.hind_siliguri_semibold, FontWeight.SemiBold),
        Font(Res.font.hind_siliguri_bold, FontWeight.Bold),
    )
    return remember(lato, hind) { MusicoFonts(latin = FontFamily(lato), bengali = FontFamily(hind)) }
}

/** [Typography] with [family] on every style. */
internal fun Typography.withFontFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

/** Bengali block, U+0980–U+09FF. */
private fun CharSequence.hasBengali(): Boolean = any { it in '\u0980'..'\u09FF' }

/**
 * The family a text takes: an explicit [fontFamily] (monospace, …) or a non-app family from [style]
 * wins; otherwise Hind Siliguri for text with Bengali characters and Lato for the rest.
 */
@Composable
private fun resolveFontFamily(text: CharSequence, fontFamily: FontFamily?, style: TextStyle): FontFamily? {
    val fonts = LocalMusicoFonts.current ?: return fontFamily
    if (fontFamily != null) return fontFamily
    val fromStyle = style.fontFamily
    if (fromStyle != null && fromStyle != fonts.latin && fromStyle != fonts.bengali) return fromStyle
    val bengali = remember(text) { text.hasBengali() }
    return if (bengali) fonts.bengali else fonts.latin
}

/**
 * Drop-in for Material's `Text` (same parameters): picks Lato or Hind Siliguri per string, see
 * [MusicoFonts]. Import this one instead of `androidx.compose.material3.Text`.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = resolveFontFamily(text, fontFamily, style),
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

/** [Text] for styled text. */
@Composable
fun Text(
    text: androidx.compose.ui.text.AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, androidx.compose.foundation.text.InlineTextContent> = mapOf(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    androidx.compose.material3.Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = resolveFontFamily(text.text, fontFamily, style),
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineContent,
        onTextLayout = onTextLayout,
        style = style,
    )
}
