package io.github.yeasirrifat.musico.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal val BrandRed = Color(0xFFFF0000)
internal val RemixiaRed = Color(0xFFE24B4A)
private val BrandWhite = Color.White

/** Sections whose icon carries its own colors: it is drawn untinted (`Color.Unspecified`). */
internal val AppSection.hasBrandIcon: Boolean
    get() = this == AppSection.Discover

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, true, false, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, false, -2 * r, 0f)
    close()
}

/** The Remixia app logo (red rounded square, white outlined play triangle), drawn untinted in the home bar. */
internal val RemixiaBrandIcon: ImageVector = ImageVector.Builder(
    name = "Remixia",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(Color(0xFFE24B4A))) {
        moveTo(6f, 0f)
        horizontalLineTo(18f)
        arcTo(6f, 6f, 0f, false, true, 24f, 6f)
        verticalLineTo(18f)
        arcTo(6f, 6f, 0f, false, true, 18f, 24f)
        horizontalLineTo(6f)
        arcTo(6f, 6f, 0f, false, true, 0f, 18f)
        verticalLineTo(6f)
        arcTo(6f, 6f, 0f, false, true, 6f, 0f)
        close()
    }
    path(
        fill = null,
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.1667f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(9.0833f, 7.3333f)
        lineTo(9.0833f, 16.6667f)
        lineTo(16.6667f, 12f)
        close()
    }
}.build()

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

/** The YouTube Music logo: red disc, white ring, white play triangle. */
internal val YoutubeMusicBrandIcon: ImageVector = ImageVector.Builder(
    name = "YouTubeMusic",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(fill = SolidColor(BrandRed)) { circle(12f, 12f, 12f) }
    path(fill = SolidColor(BrandWhite), pathFillType = PathFillType.EvenOdd) {
        circle(12f, 12f, 7.1f)
        circle(12f, 12f, 6.2f)
    }
    path(fill = SolidColor(BrandWhite)) {
        moveTo(9.9f, 9.0f)
        lineTo(15.3f, 12f)
        lineTo(9.9f, 15.0f)
        close()
    }
}.build()
