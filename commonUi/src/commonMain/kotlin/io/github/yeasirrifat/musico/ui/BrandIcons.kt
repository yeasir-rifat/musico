package io.github.yeasirrifat.musico.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal val BrandRed = Color(0xFFFF0000)
private val BrandWhite = Color.White

/** The Remixia mark (branding/remixia_logo.svg): outer ring, mid ring and the note, in the brand colours. */
internal val RemixiaMark: ImageVector = ImageVector.Builder(
    name = "Remixia",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 168f,
    viewportHeight = 168f,
).apply {
    addPath(addPathNodes("M84,0 A84,84 0 1,0 167.785,90 L155.75,90 A72,72 0 1,1 84,12 Z"), fill = SolidColor(RemixiaBlush))
    addPath(addPathNodes("M84,24 A60,60 0 1,0 120,36 L120,52.25 A48,48 0 1,1 84,36 Z"), fill = SolidColor(RemixiaRose))
    addPath(
        addPathNodes("M96,0.862 A84,84 0 0,1 167.785,78 L155.75,78 A72,72 0 0,0 108,16.118 L108,84 A24,24 0 1,1 96,63.215 Z"),
        fill = SolidColor(RemixiaPink),
    )
}.build()

/** Sections whose icon carries its own colors: it is drawn untinted (`Color.Unspecified`). */
internal val AppSection.hasBrandIcon: Boolean
    get() = this == AppSection.Discover

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, true, false, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, false, -2 * r, 0f)
    close()
}

/** The YouTube logo: red rounded play button with a white triangle. */
internal val YoutubeBrandIcon: ImageVector = ImageVector.Builder(
    name = "YouTube",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(BrandRed)) {
        moveTo(23.5f, 6.2f)
        curveTo(23.2f, 5.1f, 22.4f, 4.3f, 21.3f, 4.0f)
        curveTo(19.5f, 3.5f, 12f, 3.5f, 12f, 3.5f)
        curveTo(12f, 3.5f, 4.5f, 3.5f, 2.7f, 4.0f)
        curveTo(1.6f, 4.3f, 0.8f, 5.1f, 0.5f, 6.2f)
        curveTo(0f, 8.1f, 0f, 12f, 0f, 12f)
        curveTo(0f, 12f, 0f, 15.9f, 0.5f, 17.8f)
        curveTo(0.8f, 18.9f, 1.6f, 19.7f, 2.7f, 20.0f)
        curveTo(4.5f, 20.5f, 12f, 20.5f, 12f, 20.5f)
        curveTo(12f, 20.5f, 19.5f, 20.5f, 21.3f, 20.0f)
        curveTo(22.4f, 19.7f, 23.2f, 18.9f, 23.5f, 17.8f)
        curveTo(24f, 15.9f, 24f, 12f, 24f, 12f)
        curveTo(24f, 12f, 24f, 8.1f, 23.5f, 6.2f)
        close()
    }
    path(fill = SolidColor(BrandWhite)) {
        moveTo(9.6f, 15.6f)
        lineTo(15.8f, 12f)
        lineTo(9.6f, 8.4f)
        close()
    }
}.build()
