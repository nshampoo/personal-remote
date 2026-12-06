package com.shampoe.remote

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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Glyph {
    Power, PlayPause, Rewind, FastForward, Home, Back, Menu, Mute, Up, Down, Left, Right, Plus, Minus, Cross,
    Bulb, Qr, Alert, Bolt, Tv, Grid,
}

// Simple drawn icons so the remote needs no icon library.
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * w, y1 * w), Offset(x2 * w, y2 * w), stroke.width, StrokeCap.Round)
        fun triangle(vararg p: Float) = drawPath(path(*p), color)
        when (glyph) {
            Glyph.Power -> {
                drawArc(color, -60f, 300f, false, Offset(w * 0.15f, w * 0.15f), Size(w * 0.7f, w * 0.7f), style = stroke)
                line(0.5f, 0.08f, 0.5f, 0.45f)
            }
            Glyph.PlayPause -> {
                triangle(0.08f, 0.2f, 0.48f, 0.5f, 0.08f, 0.8f)
                line(0.66f, 0.22f, 0.66f, 0.78f)
                line(0.88f, 0.22f, 0.88f, 0.78f)
            }
            Glyph.Rewind -> {
                triangle(0.5f, 0.22f, 0.1f, 0.5f, 0.5f, 0.78f)
                triangle(0.9f, 0.22f, 0.5f, 0.5f, 0.9f, 0.78f)
            }
            Glyph.FastForward -> {
                triangle(0.1f, 0.22f, 0.5f, 0.5f, 0.1f, 0.78f)
                triangle(0.5f, 0.22f, 0.9f, 0.5f, 0.5f, 0.78f)
            }
            Glyph.Home -> {
                drawPath(path(0.12f, 0.5f, 0.5f, 0.15f, 0.88f, 0.5f), color, style = stroke)
                drawPath(path(0.24f, 0.42f, 0.24f, 0.85f, 0.76f, 0.85f, 0.76f, 0.42f), color, style = stroke)
            }
            Glyph.Back -> {
                drawPath(path(0.42f, 0.18f, 0.14f, 0.45f, 0.42f, 0.72f), color, style = stroke)
                line(0.16f, 0.45f, 0.86f, 0.45f)
            }
            Glyph.Menu -> {
                line(0.18f, 0.28f, 0.82f, 0.28f)
                line(0.18f, 0.5f, 0.82f, 0.5f)
                line(0.18f, 0.72f, 0.82f, 0.72f)
            }
            Glyph.Mute -> {
                triangle(0.08f, 0.38f, 0.26f, 0.38f, 0.5f, 0.16f, 0.5f, 0.84f, 0.26f, 0.62f, 0.08f, 0.62f)
                line(0.64f, 0.36f, 0.92f, 0.64f)
                line(0.92f, 0.36f, 0.64f, 0.64f)
            }
            Glyph.Up -> chevron(color, stroke, 0f)
            Glyph.Right -> chevron(color, stroke, 90f)
            Glyph.Down -> chevron(color, stroke, 180f)
            Glyph.Left -> chevron(color, stroke, 270f)
            Glyph.Plus -> {
                line(0.5f, 0.2f, 0.5f, 0.8f)
                line(0.2f, 0.5f, 0.8f, 0.5f)
            }
            Glyph.Minus -> line(0.2f, 0.5f, 0.8f, 0.5f)
            Glyph.Cross -> {
                line(0.25f, 0.25f, 0.75f, 0.75f)
                line(0.75f, 0.25f, 0.25f, 0.75f)
            }
            Glyph.Bulb -> {
                drawArc(color, 135f, 270f, false, Offset(w * 0.25f, w * 0.13f), Size(w * 0.5f, w * 0.5f), style = stroke)
                drawPath(path(0.323f, 0.553f, 0.4f, 0.7f, 0.6f, 0.7f, 0.677f, 0.553f), color, style = stroke)
                line(0.42f, 0.86f, 0.58f, 0.86f)
            }
            Glyph.Qr -> {
                for ((x, y) in listOf(0.12f to 0.12f, 0.58f to 0.12f, 0.12f to 0.58f)) {
                    drawRect(color, Offset(x * w, y * w), Size(w * 0.3f, w * 0.3f), style = stroke)
                }
                drawRect(color, Offset(0.6f * w, 0.6f * w), Size(w * 0.12f, w * 0.12f))
                drawRect(color, Offset(0.78f * w, 0.78f * w), Size(w * 0.12f, w * 0.12f))
            }
            Glyph.Alert -> {
                drawPath(path(0.5f, 0.12f, 0.92f, 0.86f, 0.08f, 0.86f).apply { close() }, color, style = stroke)
                line(0.5f, 0.4f, 0.5f, 0.6f)
                drawCircle(color, w * 0.05f, Offset(0.5f * w, 0.73f * w))
            }
            Glyph.Bolt -> triangle(0.54f, 0.06f, 0.16f, 0.58f, 0.46f, 0.58f, 0.42f, 0.94f, 0.8f, 0.42f, 0.5f, 0.42f)
            Glyph.Tv -> {
                drawRoundRect(color, Offset(0.08f * w, 0.2f * w), Size(0.84f * w, 0.54f * w), CornerRadius(0.12f * w), style = stroke)
                line(0.33f, 0.88f, 0.67f, 0.88f)
            }
            Glyph.Grid -> {
                for ((x, y) in listOf(0.12f to 0.12f, 0.58f to 0.12f, 0.12f to 0.58f, 0.58f to 0.58f)) {
                    drawRoundRect(color, Offset(x * w, y * w), Size(w * 0.3f, w * 0.3f), CornerRadius(0.08f * w), style = stroke)
                }
            }
        }
    }
}

// Points are fractions of the icon size: x1, y1, x2, y2, ...
private fun DrawScope.path(vararg p: Float) = Path().apply {
    val w = size.width
    moveTo(p[0] * w, p[1] * w)
    for (i in 2 until p.size step 2) lineTo(p[i] * w, p[i + 1] * w)
}

private fun DrawScope.chevron(color: Color, stroke: Stroke, degrees: Float) {
    rotate(degrees) {
        val w = size.width
        val p = Path().apply {
            moveTo(0.22f * w, 0.64f * w)
            lineTo(0.5f * w, 0.36f * w)
            lineTo(0.78f * w, 0.64f * w)
        }
        drawPath(p, color, style = stroke)
    }
}
