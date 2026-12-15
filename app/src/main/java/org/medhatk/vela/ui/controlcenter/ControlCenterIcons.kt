package org.medhatk.vela.ui.controlcenter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class QuickTileIcon {
    WIFI,
    BLUETOOTH,
    SOUND,
    THEMES,
    STANDBY,
    LAUNCHER_SETTINGS,
    SYSTEM_SETTINGS,
    LOCK,
    SCREENSHOT,
    BRIGHTNESS,
}

@Composable
internal fun QuickTileGlyph(
    icon: QuickTileIcon,
    tint: Color,
    size: Dp = 20.dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.8.dp.toPx()
        when (icon) {
            QuickTileIcon.WIFI -> drawWifi(tint, stroke)
            QuickTileIcon.BLUETOOTH -> drawBluetooth(tint, stroke)
            QuickTileIcon.SOUND -> drawSound(tint, stroke)
            QuickTileIcon.THEMES -> drawThemes(tint, stroke)
            QuickTileIcon.STANDBY -> drawStandby(tint, stroke)
            QuickTileIcon.LAUNCHER_SETTINGS -> {
                val style = Stroke(width = stroke)
                drawCircle(tint, radius = size.width * 0.34f, center = center, style = style)
                drawCircle(tint, radius = size.width * 0.13f, center = center, style = style)
            }
            QuickTileIcon.SYSTEM_SETTINGS -> drawSliders(tint, stroke)
            QuickTileIcon.LOCK -> drawLock(tint, stroke)
            QuickTileIcon.SCREENSHOT -> drawScreenshot(tint, stroke)
            QuickTileIcon.BRIGHTNESS -> drawSun(tint, stroke)
        }
    }
}

private fun DrawScope.drawWifi(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawArc(tint, -140f, 100f, false, Offset(w * 0.08f, h * 0.16f), Size(w * 0.84f, h * 0.84f), style = style)
    drawArc(tint, -135f, 90f, false, Offset(w * 0.24f, h * 0.36f), Size(w * 0.52f, h * 0.52f), style = style)
    drawCircle(tint, radius = stroke * 0.85f, center = Offset(w * 0.50f, h * 0.78f))
}

private fun DrawScope.drawBluetooth(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.28f, h * 0.30f)
        lineTo(w * 0.74f, h * 0.70f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.74f, h * 0.30f)
        lineTo(w * 0.28f, h * 0.70f)
    }
    drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
}

private fun DrawScope.drawSound(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    val cone = Path().apply {
        moveTo(w * 0.14f, h * 0.38f)
        lineTo(w * 0.32f, h * 0.38f)
        lineTo(w * 0.54f, h * 0.20f)
        lineTo(w * 0.54f, h * 0.80f)
        lineTo(w * 0.32f, h * 0.62f)
        lineTo(w * 0.14f, h * 0.62f)
        close()
    }
    drawPath(cone, tint, style = style)
    drawArc(tint, -45f, 90f, false, Offset(w * 0.50f, h * 0.28f), Size(w * 0.36f, h * 0.44f), style = style)
}

private fun DrawScope.drawThemes(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    val diamond = Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.86f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.14f, h * 0.50f)
        close()
    }
    drawPath(diamond, tint, style = style)
    drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.50f))
}

private fun DrawScope.drawStandby(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawArc(tint, -55f, 290f, false, Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.68f), style = style)
    drawRoundLine(tint, Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.44f), stroke)
}

private fun DrawScope.drawSliders(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawRoundLine(tint, Offset(w * 0.12f, h * 0.30f), Offset(w * 0.88f, h * 0.30f), stroke)
    drawCircle(tint, radius = stroke * 1.3f, center = Offset(w * 0.36f, h * 0.30f))
    drawRoundLine(tint, Offset(w * 0.12f, h * 0.70f), Offset(w * 0.88f, h * 0.70f), stroke)
    drawCircle(tint, radius = stroke * 1.3f, center = Offset(w * 0.66f, h * 0.70f))
}

private fun DrawScope.drawLock(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawArc(tint, 180f, 180f, false, Offset(w * 0.28f, h * 0.14f), Size(w * 0.44f, h * 0.44f), style = style)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.20f, h * 0.44f),
        size = Size(w * 0.60f, h * 0.42f),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = style,
    )
}

private fun DrawScope.drawScreenshot(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.56f),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = style,
    )
    drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.50f), style = style)
}

private fun DrawScope.drawSun(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.5f), style = style)
    drawRoundLine(tint, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.18f), stroke)
    drawRoundLine(tint, Offset(w * 0.50f, h * 0.82f), Offset(w * 0.50f, h * 0.92f), stroke)
    drawRoundLine(tint, Offset(w * 0.08f, h * 0.50f), Offset(w * 0.18f, h * 0.50f), stroke)
    drawRoundLine(tint, Offset(w * 0.82f, h * 0.50f), Offset(w * 0.92f, h * 0.50f), stroke)
}

private fun DrawScope.drawRoundLine(tint: Color, start: Offset, end: Offset, stroke: Float) {
    drawLine(tint, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
}
