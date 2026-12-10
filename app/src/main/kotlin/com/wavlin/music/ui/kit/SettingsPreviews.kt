/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavlin.music.R
import com.wavlin.music.core.config.MiniPlayerBackgroundStyle

private const val LyricsPreviewScale = 0.62f

/** A flat card with a small label and a dark well that shows a live miniature of the setting being changed. */
@Composable
fun SettingsPreviewFrame(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = isChromeDark()
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (dark) Color(0xFF1A1A1A) else scheme.surfaceContainerHigh)
                .padding(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = if (dark) 0.45f else 0.06f)),
            content = content,
        )
    }
}

/**
 * Three sample lyric lines drawn with the size, line spacing and alignment currently chosen. The highlight moves from
 * line to line on its own, the way the lyrics follow a song.
 */
@Composable
fun LyricsPreviewCard(
    textSize: Float,
    lineSpacing: Float,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
) {
    val spec = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val size by animateFloatAsState(textSize * LyricsPreviewScale, spec, label = "lyricsPreviewSize")
    val spacing by animateFloatAsState(lineSpacing, spec, label = "lyricsPreviewSpacing")
    val onSurface = MaterialTheme.colorScheme.onSurface
    val reduce = LocalReduceGlass.current
    var active by remember { mutableIntStateOf(1) }
    LaunchedEffect(reduce) {
        if (!reduce) {
            while (true) {
                delay(1900L)
                active = (active + 1) % 3
            }
        }
    }
    val originX =
        when (textAlign) {
            TextAlign.End -> 1f
            TextAlign.Center -> 0.5f
            else -> 0f
        }
    SettingsPreviewFrame(label = stringResource(R.string.lyrics), modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            listOf(
                R.string.preview_lyric_before,
                R.string.preview_lyric_now,
                R.string.preview_lyric_after,
            ).forEachIndexed { index, line ->
                val focus by animateFloatAsState(
                    targetValue = if (index == active) 1f else 0f,
                    animationSpec = tween(durationMillis = 420, easing = SettingsCollapseEasing),
                    label = "lyricsFocus$index",
                )
                Text(
                    text = stringResource(line),
                    textAlign = textAlign,
                    fontSize = size.sp,
                    lineHeight = (size * spacing).sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = 0.32f + 0.68f * focus
                                val scale = 0.94f + 0.06f * focus
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(originX, 0.5f)
                            },
                )
            }
        }
    }
}

/** A miniature mini player in the chosen background style, over drifting soft color so the glass reads as glass. */
@Composable
fun MiniPlayerStylePreviewCard(
    style: MiniPlayerBackgroundStyle,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val phase = rememberLoopPhase(durationMs = 9000, fallback = 0.25f)
    SettingsPreviewFrame(label = stringResource(R.string.mini_player_background_style), modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth().height(104.dp)) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 28.dp, top = 8.dp)
                    .size(64.dp)
                    .graphicsLayer {
                        val a = phase.value * 2f * PI.toFloat()
                        translationX = sin(a) * 18.dp.toPx()
                        translationY = cos(a) * 6.dp.toPx()
                    }
                    .background(scheme.primary.copy(alpha = 0.7f), CircleShape),
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 40.dp, bottom = 6.dp)
                    .size(52.dp)
                    .graphicsLayer {
                        val a = phase.value * 2f * PI.toFloat()
                        translationX = -sin(a) * 22.dp.toPx()
                        translationY = sin(a * 2f) * 6.dp.toPx()
                    }
                    .background(scheme.tertiary.copy(alpha = 0.7f), CircleShape),
            )
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(targetState = style, label = "miniPlayerStylePreview") { shown ->
                    MiniPlayerMock(shown, phase)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerMock(style: MiniPlayerBackgroundStyle, phase: State<Float>) {
    val scheme = MaterialTheme.colorScheme
    val brush: Brush =
        when (style) {
            MiniPlayerBackgroundStyle.DEFAULT -> SolidColor(Color.White.copy(alpha = 0.14f))
            MiniPlayerBackgroundStyle.BLUR ->
                Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.45f), scheme.tertiary.copy(alpha = 0.45f)))
            MiniPlayerBackgroundStyle.GRADIENT ->
                Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.9f), scheme.tertiary.copy(alpha = 0.9f)))
            MiniPlayerBackgroundStyle.PURE_BLACK -> SolidColor(Color.Black)
        }
    val shape = RoundedCornerShape(26.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(shape)
                .background(brush)
                .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
                .padding(horizontal = 9.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .drawBehind {
                        val stroke = 3.dp.toPx()
                        val topLeft = Offset(stroke / 2f, stroke / 2f)
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.25f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke),
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.95f),
                            startAngle = -90f,
                            sweepAngle = 360f * phase.value,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)))
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.width(84.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
            Box(Modifier.width(56.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
        }
        Spacer(Modifier.weight(1f))
        Canvas(Modifier.size(width = 26.dp, height = 22.dp)) {
            val bars = 3
            val slot = size.width / bars
            val barWidth = slot * 0.5f
            for (i in 0 until bars) {
                val level = 0.3f + 0.7f * abs(sin((phase.value * 3f + i / bars.toFloat()) * PI.toFloat()))
                val h = size.height * level
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = Offset(i * slot + (slot - barWidth) / 2f, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f),
                )
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}
