/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.foundation.Canvas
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

/** Big thin line illustrations that sit in the corner of a settings tile. Drawn in code, so they follow any color and size. */
enum class SettingsArt {
    PALETTE,
    APPS,
    EQUALIZER,
    RADIO,
    GLOBE,
    TRANSLATE,
    STEERING,
}

@Composable
fun SettingsArtImage(
    art: SettingsArt,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) { drawSettingsArt(art, color) }
}

private fun DrawScope.drawSettingsArt(art: SettingsArt, color: Color) {
    val s = size.minDimension / 100f
    val stroke = Stroke(width = 3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun p(x: Float, y: Float) = Offset(x * s, y * s)

    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(color, p(x1, y1), p(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)

    when (art) {
        SettingsArt.EQUALIZER ->
            rotate(8f, pivot = center) {
                drawRoundRect(color, p(18f, 14f), Size(64f * s, 72f * s), CornerRadius(14f * s), style = stroke)
                listOf(36f to 40f, 52f to 60f, 68f to 48f).forEach { (x, knob) ->
                    line(x, 26f, x, 74f)
                    drawCircle(color, radius = 6.5f * s, center = p(x, knob), style = stroke)
                }
            }
        SettingsArt.PALETTE -> {
            drawCircle(color, radius = 36f * s, center = p(50f, 50f), style = stroke)
            listOf(34f to 38f, 52f to 30f, 68f to 42f, 30f to 58f).forEach { (x, y) ->
                drawCircle(color, radius = 4.5f * s, center = p(x, y))
            }
            drawCircle(color, radius = 9f * s, center = p(62f, 66f), style = stroke)
        }
        SettingsArt.APPS ->
            rotate(-8f, pivot = center) {
                listOf(18f to 18f, 52f to 18f, 18f to 52f, 52f to 52f).forEach { (x, y) ->
                    drawRoundRect(color, p(x, y), Size(30f * s, 30f * s), CornerRadius(8f * s), style = stroke)
                }
            }
        SettingsArt.RADIO -> {
            drawCircle(color, radius = 5f * s, center = p(50f, 50f))
            listOf(18f, 30f, 42f).forEach { r ->
                val box = Size(2f * r * s, 2f * r * s)
                drawArc(color, -40f, 80f, false, p(50f - r, 50f - r), box, style = stroke)
                drawArc(color, 140f, 80f, false, p(50f - r, 50f - r), box, style = stroke)
            }
        }
        SettingsArt.GLOBE -> {
            drawCircle(color, radius = 38f * s, center = p(50f, 50f), style = stroke)
            drawOval(color, p(31f, 12f), Size(38f * s, 76f * s), style = stroke)
            line(12f, 50f, 88f, 50f)
            line(18f, 30f, 82f, 30f)
            line(18f, 70f, 82f, 70f)
        }
        SettingsArt.TRANSLATE -> {
            line(12f, 34f, 44f, 34f)
            line(28f, 22f, 28f, 34f)
            line(36f, 36f, 18f, 72f)
            line(20f, 46f, 40f, 72f)
            val a =
                Path().apply {
                    moveTo(50f * s, 80f * s)
                    lineTo(66f * s, 30f * s)
                    lineTo(82f * s, 80f * s)
                }
            drawPath(a, color, style = stroke)
            line(56f, 62f, 76f, 62f)
        }
        SettingsArt.STEERING -> {
            drawCircle(color, radius = 38f * s, center = p(50f, 50f), style = stroke)
            drawCircle(color, radius = 9f * s, center = p(50f, 50f), style = stroke)
            line(13f, 50f, 41f, 50f)
            line(59f, 50f, 87f, 50f)
            line(50f, 59f, 50f, 87f)
        }
    }
}
