package com.example.mallmap.ui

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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Ikon sederhana yang digambar dengan Canvas, jadi tidak perlu dependensi material-icons-extended. */
enum class Glyph { Pin, Store, Calendar, Tv, Logout, Eye, EyeOff, Mail, Lock, Chevron, Back, Plus }

@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val line = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(w * x, h * y)
        fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, p(x1, y1), p(x2, y2), sw, StrokeCap.Round)

        when (glyph) {
            Glyph.Eye, Glyph.EyeOff -> {
                val eye = Path().apply {
                    moveTo(w * 0.05f, h * 0.5f)
                    cubicTo(w * 0.25f, h * 0.15f, w * 0.75f, h * 0.15f, w * 0.95f, h * 0.5f)
                    cubicTo(w * 0.75f, h * 0.85f, w * 0.25f, h * 0.85f, w * 0.05f, h * 0.5f)
                    close()
                }
                drawPath(eye, tint, style = line)
                drawCircle(tint, radius = w * 0.13f, center = p(0.5f, 0.5f))
                if (glyph == Glyph.EyeOff) seg(0.18f, 0.86f, 0.82f, 0.14f)
            }
            Glyph.Pin -> {
                val pin = Path().apply {
                    moveTo(w * 0.5f, h * 0.95f)
                    cubicTo(w * 0.2f, h * 0.62f, w * 0.18f, h * 0.45f, w * 0.18f, h * 0.36f)
                    cubicTo(w * 0.18f, h * 0.18f, w * 0.32f, h * 0.05f, w * 0.5f, h * 0.05f)
                    cubicTo(w * 0.68f, h * 0.05f, w * 0.82f, h * 0.18f, w * 0.82f, h * 0.36f)
                    cubicTo(w * 0.82f, h * 0.45f, w * 0.8f, h * 0.62f, w * 0.5f, h * 0.95f)
                    close()
                }
                drawPath(pin, tint, style = line)
                drawCircle(tint, radius = w * 0.1f, center = p(0.5f, 0.36f))
            }
            Glyph.Store -> {
                val roof = Path().apply {
                    moveTo(w * 0.1f, h * 0.4f); lineTo(w * 0.2f, h * 0.12f)
                    lineTo(w * 0.8f, h * 0.12f); lineTo(w * 0.9f, h * 0.4f); close()
                }
                drawPath(roof, tint, style = line)
                drawRect(tint, topLeft = p(0.16f, 0.4f), size = Size(w * 0.68f, h * 0.5f), style = line)
                drawRect(tint, topLeft = p(0.42f, 0.62f), size = Size(w * 0.16f, h * 0.28f), style = line)
            }
            Glyph.Calendar -> {
                drawRoundRect(tint, topLeft = p(0.12f, 0.18f), size = Size(w * 0.76f, h * 0.7f), cornerRadius = CornerRadius(w * 0.1f), style = line)
                seg(0.12f, 0.4f, 0.88f, 0.4f)
                seg(0.32f, 0.08f, 0.32f, 0.26f)
                seg(0.68f, 0.08f, 0.68f, 0.26f)
                drawCircle(tint, radius = w * 0.06f, center = p(0.5f, 0.65f))
            }
            Glyph.Tv -> {
                drawRoundRect(tint, topLeft = p(0.08f, 0.16f), size = Size(w * 0.84f, h * 0.56f), cornerRadius = CornerRadius(w * 0.08f), style = line)
                seg(0.3f, 0.88f, 0.7f, 0.88f)
                seg(0.5f, 0.72f, 0.5f, 0.88f)
                val play = Path().apply {
                    moveTo(w * 0.42f, h * 0.3f); lineTo(w * 0.42f, h * 0.58f); lineTo(w * 0.64f, h * 0.44f); close()
                }
                drawPath(play, tint)
            }
            Glyph.Logout -> {
                val door = Path().apply {
                    moveTo(w * 0.45f, h * 0.15f); lineTo(w * 0.15f, h * 0.15f)
                    lineTo(w * 0.15f, h * 0.85f); lineTo(w * 0.45f, h * 0.85f)
                }
                drawPath(door, tint, style = line)
                seg(0.4f, 0.5f, 0.88f, 0.5f)
                seg(0.88f, 0.5f, 0.7f, 0.32f)
                seg(0.88f, 0.5f, 0.7f, 0.68f)
            }
            Glyph.Mail -> {
                drawRoundRect(tint, topLeft = p(0.08f, 0.22f), size = Size(w * 0.84f, h * 0.56f), cornerRadius = CornerRadius(w * 0.08f), style = line)
                val flap = Path().apply { moveTo(w * 0.12f, h * 0.3f); lineTo(w * 0.5f, h * 0.58f); lineTo(w * 0.88f, h * 0.3f) }
                drawPath(flap, tint, style = line)
            }
            Glyph.Lock -> {
                drawRoundRect(tint, topLeft = p(0.2f, 0.45f), size = Size(w * 0.6f, h * 0.45f), cornerRadius = CornerRadius(w * 0.08f), style = line)
                val shackle = Path().apply {
                    moveTo(w * 0.3f, h * 0.45f); lineTo(w * 0.3f, h * 0.32f)
                    cubicTo(w * 0.3f, h * 0.05f, w * 0.7f, h * 0.05f, w * 0.7f, h * 0.32f)
                    lineTo(w * 0.7f, h * 0.45f)
                }
                drawPath(shackle, tint, style = line)
            }
            Glyph.Chevron -> {
                val c = Path().apply { moveTo(w * 0.36f, h * 0.2f); lineTo(w * 0.66f, h * 0.5f); lineTo(w * 0.36f, h * 0.8f) }
                drawPath(c, tint, style = line)
            }
            Glyph.Back -> {
                val c = Path().apply { moveTo(w * 0.64f, h * 0.2f); lineTo(w * 0.34f, h * 0.5f); lineTo(w * 0.64f, h * 0.8f) }
                drawPath(c, tint, style = line)
            }
            Glyph.Plus -> {
                seg(0.5f, 0.2f, 0.5f, 0.8f)
                seg(0.2f, 0.5f, 0.8f, 0.5f)
            }
        }
    }
}
