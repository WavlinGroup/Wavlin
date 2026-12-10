/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wavlin.music.R
import com.wavlin.music.core.config.LoudnessLevel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val CrossfadeWindowSeconds = 14f
private const val LoudnessBarCount = 30
private const val LoudnessFloorLufs = -24f
private const val LoudnessRangeLufs = 18f
private const val LoudnessMinRatio = 0.3f
private const val QuietSongLevel = 0.26f
private const val LoudSongLevel = 0.94f
private const val SilentBarMax = 0.3f
private const val SkippedBarWeight = 0.04f
private const val SkippedDwell = 0.12f

private val SkipSilenceBars =
    floatArrayOf(0.8f, 0.6f, 0.9f, 0.14f, 0.1f, 0.12f, 0.1f, 0.85f, 0.7f, 0.95f, 0.12f, 0.1f, 0.14f, 0.1f, 0.9f, 0.75f, 0.8f)

/** How much of the timeline the overlap takes: none when crossfade is off, a hard cut instead. */
internal fun crossfadeOverlap(enabled: Boolean, seconds: Float): Float =
    if (enabled) (seconds / (seconds + CrossfadeWindowSeconds)).coerceIn(0f, 1f) else 0f

/** Bar height ratio the chosen loudness level evens every song out to. */
internal fun loudnessRatio(level: LoudnessLevel): Float =
    ((level.targetLufs - LoudnessFloorLufs) / LoudnessRangeLufs).coerceIn(LoudnessMinRatio, 1f)

/**
 * Volume of the song going out and the song coming in at [x] (0 to 1 along the timeline) for a fade that runs from
 * [start] to [end]. When the two meet there is no fade, only a cut. The curve matches the one the player uses.
 */
internal fun crossfadeGains(x: Float, start: Float, end: Float): Pair<Float, Float> {
    if (x <= start) return 1f to 0f
    if (x >= end) return 0f to 1f
    val rest = 1f - (x - start) / (end - start)
    return rest * rest to (1f - rest * rest)
}

/**
 * Loudness of a made-up timeline at [u] (cyclic, 0 until 2): a quiet song, a short rise, a loud song, a short drop.
 * Used to show what normalization smooths out.
 */
internal fun loudnessEnvelope(u: Float): Float {
    val m = ((u % 2f) + 2f) % 2f
    return when {
        m < 0.85f -> QuietSongLevel
        m < 1f -> lerp(QuietSongLevel, LoudSongLevel, smooth((m - 0.85f) / 0.15f))
        m < 1.85f -> LoudSongLevel
        else -> lerp(LoudSongLevel, QuietSongLevel, smooth((m - 1.85f) / 0.15f))
    }
}

private fun smooth(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

/** Relative width of one bar: a silent bar keeps its full width when skipping is off and nearly vanishes when it is on. */
internal fun skipSilenceBarWeight(ratio: Float, enabled: Boolean): Float =
    if (enabled && ratio < SilentBarMax) SkippedBarWeight else 1f

/**
 * Where the play position is, in bars, [phase] (0 to 1) into the loop. Every bar takes one time unit, except silent bars
 * when skipping is on, which are crossed almost at once; the loop therefore finishes early and waits at the end.
 */
internal fun skipSilencePlayhead(phase: Float, enabled: Boolean): Float {
    var remaining = phase.coerceIn(0f, 1f) * SkipSilenceBars.size
    for (i in SkipSilenceBars.indices) {
        val dwell = if (enabled && SkipSilenceBars[i] < SilentBarMax) SkippedDwell else 1f
        if (remaining < dwell) return i + remaining / dwell
        remaining -= dwell
    }
    return SkipSilenceBars.size.toFloat()
}

/** A 0 to 1 value that loops forever; held still at [fallback] when the user asked for reduced effects. */
@Composable
internal fun rememberLoopPhase(durationMs: Int, fallback: Float): State<Float> {
    if (LocalReduceGlass.current) return remember(fallback) { mutableStateOf(fallback) }
    val transition = rememberInfiniteTransition(label = "previewLoop")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = durationMs, easing = LinearEasing)),
        label = "previewPhase",
    )
}

private fun DrawScope.glowDot(center: Offset, color: Color) {
    drawCircle(color.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = center)
    drawCircle(color, radius = 4.5.dp.toPx(), center = center)
}

/**
 * Two songs on a timeline: the first fades out while the next fades in, and a playhead rides along the curves so the
 * volume of each song is visible. The overlap is as wide as the chosen crossfade; with crossfade off the songs just cut.
 */
@Composable
fun CrossfadePreviewCard(
    enabled: Boolean,
    seconds: Float,
    modifier: Modifier = Modifier,
) {
    val overlap by animateFloatAsState(
        targetValue = crossfadeOverlap(enabled, seconds),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "crossfadeOverlap",
    )
    val phase by rememberLoopPhase(durationMs = 5200, fallback = 0.5f)
    val scheme = MaterialTheme.colorScheme
    val outgoing = scheme.primary
    val incoming = scheme.tertiary
    val grid = scheme.onSurface.copy(alpha = 0.07f)
    val playhead = scheme.onSurface.copy(alpha = 0.35f)
    SettingsPreviewFrame(label = stringResource(R.string.crossfade), modifier = modifier) {
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            Canvas(Modifier.matchParentSize().padding(horizontal = 16.dp, vertical = 16.dp)) {
                val w = size.width
                val h = size.height
                val start = 0.5f - overlap / 2f
                val end = 0.5f + overlap / 2f
                val steps = 72
                for (g in 1..3) {
                    drawLine(grid, Offset(0f, h * g / 4f), Offset(w, h * g / 4f), strokeWidth = 1.dp.toPx())
                }

                fun curve(incomingSong: Boolean, closed: Boolean): Path =
                    Path().apply {
                        for (i in 0..steps) {
                            val x = i / steps.toFloat()
                            val (go, gi) = crossfadeGains(x, start, end)
                            val y = h * (1f - if (incomingSong) gi else go)
                            if (i == 0) {
                                if (closed) {
                                    moveTo(0f, h)
                                    lineTo(0f, y)
                                } else {
                                    moveTo(0f, y)
                                }
                            } else {
                                lineTo(x * w, y)
                            }
                        }
                        if (closed) {
                            lineTo(w, h)
                            close()
                        }
                    }

                for (song in listOf(false, true)) {
                    val color = if (song) incoming else outgoing
                    drawPath(
                        path = curve(song, closed = true),
                        brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.02f))),
                    )
                    drawPath(
                        path = curve(song, closed = false),
                        color = color,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                val headX = phase * w
                drawLine(playhead, Offset(headX, 0f), Offset(headX, h), strokeWidth = 1.5.dp.toPx())
                val (go, gi) = crossfadeGains(phase, start, end)
                glowDot(Offset(headX, h * (1f - go)), outgoing)
                glowDot(Offset(headX, h * (1f - gi)), incoming)
            }
            if (enabled) {
                val n = seconds.roundToInt().coerceAtLeast(1)
                Text(
                    text = pluralStringResource(R.plurals.seconds, n, n),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                )
            }
        }
    }
}

/**
 * A level meter scrolling over a quiet song and then a loud one. With normalization off the bars follow the songs; with
 * it on they settle inside the band the chosen loudness level aims for, so both songs sound equally loud.
 */
@Composable
fun LoudnessPreviewCard(
    enabled: Boolean,
    level: LoudnessLevel,
    modifier: Modifier = Modifier,
) {
    val spec = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val evened by animateFloatAsState(if (enabled) 1f else 0f, spec, label = "loudnessEvened")
    val ratio by animateFloatAsState(loudnessRatio(level), spec, label = "loudnessRatio")
    val phase by rememberLoopPhase(durationMs = 9000, fallback = 0.2f)
    val scheme = MaterialTheme.colorScheme
    val barColor by animateColorAsState(
        targetValue = if (enabled) scheme.primary else scheme.onSurface.copy(alpha = 0.5f),
        animationSpec = tween(300),
        label = "loudnessBarColor",
    )
    SettingsPreviewFrame(label = stringResource(R.string.loudness_level), modifier = modifier) {
        Canvas(Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 16.dp, vertical = 16.dp)) {
            val slot = size.width / LoudnessBarCount
            val barWidth = slot * 0.56f
            val bandHeight = size.height * ratio
            drawRoundRect(
                color = scheme.primary.copy(alpha = 0.10f * evened),
                topLeft = Offset(0f, (size.height - bandHeight) / 2f),
                size = Size(size.width, bandHeight),
                cornerRadius = CornerRadius(12.dp.toPx()),
            )
            val scroll = phase * 2f
            for (i in 0 until LoudnessBarCount) {
                val u = scroll + i / LoudnessBarCount.toFloat()
                val detail = 0.78f + 0.22f * sin(u * 38f + i * 1.3f)
                val raw = loudnessEnvelope(u) * detail
                val even = ratio * (0.86f + 0.14f * detail)
                val fraction = lerp(raw, even, evened).coerceIn(0.05f, 1f)
                val barHeight = size.height * fraction
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(i * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
    }
}

/**
 * A waveform with quiet gaps and a playhead moving through it. With skip silence on, the gaps squeeze shut and the
 * playhead crosses them almost at once, so the track finishes sooner; with it off the playhead takes its time.
 */
@Composable
fun SkipSilencePreviewCard(
    enabled: Boolean,
    instant: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val spec = spring<Float>(
        dampingRatio = if (instant) 0.9f else 0.8f,
        stiffness = if (instant) Spring.StiffnessMedium else Spring.StiffnessLow,
    )
    val weights = SkipSilenceBars.mapIndexed { index, ratio ->
        animateFloatAsState(skipSilenceBarWeight(ratio, enabled), spec, label = "skipSilenceBar$index")
    }
    val phase by rememberLoopPhase(durationMs = 7000, fallback = 0.45f)
    val loud = scheme.onSurface.copy(alpha = 0.26f)
    val quiet = scheme.onSurfaceVariant.copy(alpha = 0.32f)
    val played = scheme.primary
    val skipped = scheme.tertiary
    SettingsPreviewFrame(label = stringResource(R.string.skip_silence), modifier = modifier) {
        Canvas(Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 16.dp, vertical = 16.dp)) {
            val n = SkipSilenceBars.size
            val gap = 3.dp.toPx()
            val usable = size.width - gap * (n - 1)
            val total = weights.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.001f)
            val unit = usable / total
            val head = skipSilencePlayhead(phase, enabled)
            val headIndex = min(head.toInt(), n - 1)
            var headX = size.width
            var x = 0f
            for (i in 0 until n) {
                val ratio = SkipSilenceBars[i]
                val silent = ratio < SilentBarMax
                val bw = weights[i].value * unit
                val bh = max(size.height * ratio, 6.dp.toPx())
                val top = (size.height - bh) / 2f
                val radius = CornerRadius(min(bw, bh) / 2f)
                drawRoundRect(if (silent) quiet else loud, Offset(x, top), Size(bw, bh), radius)
                val done = (head - i).coerceIn(0f, 1f)
                if (done > 0f) {
                    clipRect(left = x, top = 0f, right = x + bw * done, bottom = size.height) {
                        drawRoundRect(
                            color = if (silent && enabled) skipped else played,
                            topLeft = Offset(x, top),
                            size = Size(bw, bh),
                            cornerRadius = radius,
                        )
                    }
                }
                if (i == headIndex && head < n) headX = x + bw * done
                x += bw + gap
            }
            val crossingGap = enabled && head < n && SkipSilenceBars[headIndex] < SilentBarMax
            val headColor = if (crossingGap) skipped else played
            drawLine(headColor, Offset(headX, 0f), Offset(headX, size.height), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            glowDot(Offset(headX, size.height / 2f), headColor)
        }
    }
}
