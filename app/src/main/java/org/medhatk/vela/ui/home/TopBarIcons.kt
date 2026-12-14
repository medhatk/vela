package org.medhatk.vela.ui.home

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.medhatk.vela.core.input.VelaTab

internal fun DrawScope.drawTopBarTabIcon(tab: VelaTab, color: Color) {
    when (tab) {
        VelaTab.GAMES -> drawGamepadIcon(color)
        is VelaTab.System -> drawConsoleSystemIcon(color)
        VelaTab.APPS -> drawAppsGridIcon(color)
        VelaTab.LIBRARY -> drawLibraryStackIcon(color)
        VelaTab.MEDIA -> drawMediaNoteIcon(color)
    }
}

private fun DrawScope.drawConsoleSystemIcon(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawCircle(color = color, radius = size.minDimension * 0.40f, style = stroke)
    drawCircle(color = color, radius = size.minDimension * 0.13f, style = stroke)
}

private fun DrawScope.drawGamepadIcon(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width * 0.08f, size.height * 0.25f),
        size = Size(size.width * 0.84f, size.height * 0.50f),
        cornerRadius = CornerRadius(size.height * 0.25f),
        style = stroke,
    )
    drawLine(
        color = color,
        start = Offset(size.width * 0.24f, size.height * 0.50f),
        end = Offset(size.width * 0.42f, size.height * 0.50f),
        strokeWidth = stroke.width,
    )
    drawLine(
        color = color,
        start = Offset(size.width * 0.33f, size.height * 0.41f),
        end = Offset(size.width * 0.33f, size.height * 0.59f),
        strokeWidth = stroke.width,
    )
    drawCircle(color, radius = size.minDimension * 0.06f, center = Offset(size.width * 0.65f, size.height * 0.55f))
    drawCircle(color, radius = size.minDimension * 0.06f, center = Offset(size.width * 0.74f, size.height * 0.45f))
}

private fun DrawScope.drawAppsGridIcon(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.11f)
    val cell = size.minDimension * 0.28f
    val offsets = listOf(0.16f, 0.56f)
    offsets.forEach { y ->
        offsets.forEach { x ->
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width * x, size.height * y),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(size.minDimension * 0.06f),
                style = stroke,
            )
        }
    }
}

private fun DrawScope.drawLibraryStackIcon(color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val topDiamond = Path().apply {
        moveTo(size.width * 0.50f, size.height * 0.15f)
        lineTo(size.width * 0.84f, size.height * 0.32f)
        lineTo(size.width * 0.50f, size.height * 0.49f)
        lineTo(size.width * 0.16f, size.height * 0.32f)
        close()
    }
    drawPath(topDiamond, color = color, style = stroke)
    listOf(0.52f, 0.70f).forEach { yStart ->
        val chevron = Path().apply {
            moveTo(size.width * 0.16f, size.height * yStart)
            lineTo(size.width * 0.50f, size.height * (yStart + 0.17f))
            lineTo(size.width * 0.84f, size.height * yStart)
        }
        drawPath(chevron, color = color, style = stroke)
    }
}

private fun DrawScope.drawMediaNoteIcon(color: Color) {
    val strokeW = size.minDimension * 0.10f
    drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.28f, size.height * 0.74f))
    drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.72f, size.height * 0.66f))
    drawLine(
        color = color,
        start = Offset(size.width * 0.38f, size.height * 0.72f),
        end = Offset(size.width * 0.38f, size.height * 0.24f),
        strokeWidth = strokeW,
    )
    drawLine(
        color = color,
        start = Offset(size.width * 0.82f, size.height * 0.64f),
        end = Offset(size.width * 0.82f, size.height * 0.17f),
        strokeWidth = strokeW,
    )
    drawLine(
        color = color,
        start = Offset(size.width * 0.38f, size.height * 0.24f),
        end = Offset(size.width * 0.82f, size.height * 0.17f),
        strokeWidth = strokeW * 1.2f,
    )
}
