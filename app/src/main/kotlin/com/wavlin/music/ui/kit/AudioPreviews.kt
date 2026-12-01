/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wavlin.music.R
import com.wavlin.music.core.config.LoudnessLevel
import kotlin.math.abs
import kotlin.math.sin

private const val CrossfadeWindowSeconds = 14f
private const val BarCount = 24
private const val QuietBars = 12
private const val LoudnessFloorLufs = -24f
private const val LoudnessRangeLufs = 18f
private const val LoudnessMinRatio = 0.3f

private val RawBarHeights =
    floatArrayOf(
        0.25f, 0.30f, 0.22f, 0.35f, 0.28f, 0.30f, 0.20f, 0.32f, 0.27f, 0.24f, 0.30f, 0.26f,
        0.90f, 0.70f, 0.95f, 0.80f, 0.60f, 0.92f, 0.75f, 0.98f, 0.70f, 0.85f, 0.90f, 0.65f,
    )

/** How much of the timeline the overlap takes: none when crossfade is off, a hard cut instead. */
internal fun crossfadeOverlap(enabled: Boolean, seconds: Float): Float =
    if (enabled) (seconds / (seconds + CrossfadeWindowSeconds)).coerceIn(0f, 1f) else 0f

/** Bar height ratio the chosen loudness level evens every song out to. */
internal fun loudnessRatio(level: LoudnessLevel): Float =
    ((level.targetLufs - LoudnessFloorLufs) / LoudnessRangeLufs).coerceIn(LoudnessMinRatio, 1f)

/** Two volume curves crossing: the old song fading out while the next fades in, as wide as the chosen crossfade. */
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
    val scheme = MaterialTheme.colorScheme
    val outgoing = scheme.primary
    val incoming = scheme.tertiary
    SettingsPreviewFrame(label = stringResource(R.string.crossfade), modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(96.dp).padding(14.dp)) {
            val w = size.width
            val h = size.height
            val mid = w / 2f
            val half = w * overlap / 2f
            val start = mid - half
            val end = mid + half
            val stroke = Stroke(width = 2.5.dp.toPx())

            val fadeOut = Path().apply {
                moveTo(0f, 0f)
                lineTo(start, 0f)
                lineTo(end, h)
                lineTo(0f, h)
                close()
            }
            val fadeIn = Path().apply {
                moveTo(start, h)
                lineTo(end, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                close()
            }
            drawPath(fadeOut, outgoing.copy(alpha = 0.28f))
            drawPath(fadeIn, incoming.copy(alpha = 0.28f))
            drawPath(
                Path().apply {
                    moveTo(0f, 0f)
                    lineTo(start, 0f)
                    lineTo(end, h)
                },
                outgoing,
                style = stroke,
            )
            drawPath(
                Path().apply {
                    moveTo(start, h)
                    lineTo(end, 0f)
                    lineTo(w, 0f)
                },
                incoming,
                style = stroke,
            )
        }
    }
}

/** A quiet song followed by a loud one: with normalization on, both bars settle to the same height. */
@Composable
fun LoudnessPreviewCard(
    enabled: Boolean,
    level: LoudnessLevel,
    modifier: Modifier = Modifier,
) {
    val spec = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val evened by animateFloatAsState(if (enabled) 1f else 0f, spec, label = "loudnessEvened")
    val ratio by animateFloatAsState(loudnessRatio(level), spec, label = "loudnessRatio")
    val scheme = MaterialTheme.colorScheme
    SettingsPreviewFrame(label = stringResource(R.string.loudness_level), modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxWidth().height(96.dp).padding(14.dp)) {
            val slot = size.width / BarCount
            val barWidth = slot * 0.55f
            for (i in 0 until BarCount) {
                val even = ratio * (0.82f + 0.18f * abs(sin(i * 1.7f)))
                val fraction = lerp(RawBarHeights[i], even, evened)
                val barHeight = size.height * fraction
                drawRoundRect(
                    color = if (i < QuietBars) scheme.onSurface.copy(alpha = 0.55f) else scheme.primary,
                    topLeft = Offset(i * slot + (slot - barWidth) / 2f, (size.height - barHeight) / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
    }
}

private val SkipSilenceBars =
    floatArrayOf(0.8f, 0.6f, 0.9f, 0.14f, 0.1f, 0.12f, 0.1f, 0.85f, 0.7f, 0.95f, 0.12f, 0.1f, 0.14f, 0.1f, 0.9f, 0.75f, 0.8f)
private const val SilentBarMax = 0.3f
private const val SkippedBarWeight = 0.04f

/** Relative width of one bar: a silent bar keeps its full width when skipping is off and nearly vanishes when it is on. */
internal fun skipSilenceBarWeight(ratio: Float, enabled: Boolean): Float =
    if (enabled && ratio < SilentBarMax) SkippedBarWeight else 1f

/** A waveform with quiet gaps. Turning skip silence on squeezes the gaps out, so the loud parts close up. */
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
    SettingsPreviewFrame(label = stringResource(R.string.skip_silence), modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            SkipSilenceBars.forEachIndexed { index, ratio ->
                val weight by animateFloatAsState(skipSilenceBarWeight(ratio, enabled), spec, label = "skipSilenceBar$index")
                val silent = ratio < SilentBarMax
                Box(
                    Modifier
                        .weight(weight.coerceAtLeast(0.001f))
                        .fillMaxHeight(ratio)
                        .clip(RoundedCornerShape(50))
                        .background(if (silent) scheme.onSurfaceVariant.copy(alpha = 0.45f) else scheme.primary),
                )
            }
        }
    }
}
