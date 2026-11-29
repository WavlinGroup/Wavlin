/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.wavlin.music.R
import com.wavlin.music.ui.pages.search.canRetry
import com.wavlin.music.ui.pages.search.messageRes
import com.wavlin.music.ui.state.VoiceSearchHub
import com.wavlin.music.ui.state.VoiceSearchState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Room under the camera for the words, the waves or the song. The window is this much taller than the pill. */
internal val VoiceBodyHeight = 48.dp

private val ListeningWidth = 236.dp
private val WideWidth = 288.dp
private val VoiceCorner = 30.dp
private const val FailedShownMs = 4_500L

/** How long the small song pill stays after voice search hands the song over. */
private const val HandoffShownMs = 2_500L

private enum class VoiceKind { Listening, Searching, Song, Failed }

private fun VoiceSearchState.kind(): VoiceKind =
    when (this) {
        is VoiceSearchState.Searching -> VoiceKind.Searching
        is VoiceSearchState.Speaking, is VoiceSearchState.Found -> VoiceKind.Song
        is VoiceSearchState.Failed -> VoiceKind.Failed
        else -> VoiceKind.Listening
    }

/**
 * Voice search drawn as a glass pill hanging from the camera: moving waves while listening, a spinner while
 * searching, then the song that was found. A tap cancels, or tries again after a failure.
 */
@Composable
internal fun VoiceIsland(layout: IslandLayout) {
    val state by VoiceSearchHub.state.collectAsStateWithLifecycle()
    val current = state
    val handoff by VoiceSearchHub.handoffSong.collectAsStateWithLifecycle()
    val handoffSong = handoff
    if (current is VoiceSearchState.Idle && handoffSong == null) return
    // Once the song is handed over the pill shrinks to the small camera pill, with the cover and level bars.
    val compact = current is VoiceSearchState.Idle && handoffSong != null

    LaunchedEffect(compact) {
        if (compact) {
            delay(HandoffShownMs)
            VoiceSearchHub.mutableHandoff.value = null
        }
    }

    LaunchedEffect(current) {
        if (current is VoiceSearchState.Failed) {
            delay(FailedShownMs)
            VoiceSearchHub.requestCancel()
        }
    }

    val kind = current.kind()
    val maxWidth = layout.expandedWidth
    val targetWidth: Dp =
        when {
            compact -> layout.compactWidth
            kind == VoiceKind.Listening -> minOf(ListeningWidth, maxWidth)
            else -> minOf(WideWidth, maxWidth)
        }

    // The pill starts as small as the camera pill and grows, like the song island does.
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val settle = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val width by animateDpAsState(if (appeared) targetWidth else layout.compactWidth, settle, label = "voiceWidth")
    val height by animateDpAsState(
        if (appeared && !compact) layout.compactHeight + VoiceBodyHeight else layout.compactHeight,
        settle,
        label = "voiceHeight",
    )
    val bottomCorner by animateDpAsState(if (compact) layout.compactHeight / 2 else VoiceCorner, settle, label = "voiceCorner")
    val accent by animateColorAsState(
        when {
            compact -> Color.White
            kind == VoiceKind.Listening -> Color(0xFF7FA8FF)
            kind == VoiceKind.Failed -> Color(0xFFFF7A7A)
            else -> Color.White
        },
        tween(400),
        label = "voiceAccent",
    )
    val shape =
        RoundedCornerShape(
            topStart = layout.compactHeight / 2,
            topEnd = layout.compactHeight / 2,
            bottomEnd = bottomCorner,
            bottomStart = bottomCorner,
        )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier =
                Modifier
                    .width(width)
                    .height(height)
                    .islandSurface(accent, shape)
                    .clickable(enabled = !compact) {
                        if (current is VoiceSearchState.Failed && current.reason.canRetry()) {
                            VoiceSearchHub.requestRetry()
                        } else {
                            VoiceSearchHub.requestCancel()
                        }
                    },
        ) {
            Crossfade(targetState = compact, animationSpec = tween(220), label = "voiceCompact") { small ->
                if (small) {
                    if (handoffSong != null) CompactBody(handoffSong.thumbnail)
                } else {
                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(VoiceBodyHeight)) {
                        Crossfade(targetState = kind, animationSpec = tween(220), label = "voiceBody") { shown ->
                            val latest = current
                            when (shown) {
                                VoiceKind.Listening -> {
                                    val listening = latest as? VoiceSearchState.Listening
                                    if (listening != null) ListeningBody(transcript = listening.transcript, level = listening.level)
                                }
                                VoiceKind.Searching -> SearchingBody(query = (latest as? VoiceSearchState.Searching)?.query.orEmpty())
                                VoiceKind.Song -> {
                                    val song =
                                        (latest as? VoiceSearchState.Speaking)?.song ?: (latest as? VoiceSearchState.Found)?.song
                                    if (song != null) {
                                        SongBody(
                                            cover = song.thumbnail,
                                            title = song.title,
                                            artists = song.artists.joinToString(", ") { it.name },
                                        )
                                    }
                                }
                                VoiceKind.Failed -> {
                                    val failed = latest as? VoiceSearchState.Failed
                                    if (failed != null) FailedBody(stringResource(failed.reason.messageRes()))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactBody(cover: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(start = 7.dp, end = 10.dp),
    ) {
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(24.dp).clip(CircleShape),
        )
        LevelBars(playing = true, color = Color(0xFFFF9F43), modifier = Modifier.size(width = 20.dp, height = 16.dp))
    }
}

@Composable
private fun ListeningBody(
    transcript: String,
    level: Float,
) {
    // The state only updates about ten times a second, so ease between the readings.
    val smooth by animateFloatAsState(level, tween(140), label = "voiceLevel")
    val phase by rememberInfiniteTransition(label = "voiceWave").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "voiceWavePhase",
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawWaves(phase, smooth) }
        Text(
            text = transcript.ifBlank { stringResource(R.string.voice_search_listening) },
            color = Color.White.copy(alpha = if (transcript.isBlank()) 0.7f else 1f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp, start = 20.dp, end = 20.dp),
        )
    }
}

private class WaveSpec(
    val color: Color,
    val frequency: Float,
    val offset: Float,
)

private val waves =
    listOf(
        WaveSpec(Color(0xFFFFC857), 1.0f, 0f),
        WaveSpec(Color(0xFF7FB8FF), 1.4f, 1.8f),
        WaveSpec(Color.White, 0.7f, 3.4f),
    )

/** Three glowing lines whose height follows the loudness of the voice, kept visible even for a whisper. */
private fun DrawScope.drawWaves(
    phase: Float,
    level: Float,
) {
    val mid = size.height * 0.72f
    val amplitude = size.height * (0.06f + 0.2f * level)
    val steps = 48
    waves.forEach { wave ->
        val path = Path()
        for (step in 0..steps) {
            val t = step / steps.toFloat()
            val fade = sin(PI.toFloat() * t)
            val x = size.width * (0.08f + 0.84f * t)
            val y = mid + amplitude * fade * sin(2f * PI.toFloat() * wave.frequency * t + phase + wave.offset)
            if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, wave.color.copy(alpha = 0.3f), style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, wave.color.copy(alpha = 0.9f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun SearchingBody(query: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
    ) {
        Spinner(Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = stringResource(R.string.voice_search_searching),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (query.isNotBlank()) {
                Text(
                    text = query,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Spinner(modifier: Modifier = Modifier) {
    val rotation by rememberInfiniteTransition(label = "voiceSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "voiceSpinAngle",
    )
    Canvas(modifier.graphicsLayer { rotationZ = rotation }) {
        val dots = 8
        val ring = size.minDimension / 2 - 2.dp.toPx()
        repeat(dots) { index ->
            val angle = 2.0 * PI * index / dots
            drawCircle(
                color = Color.White.copy(alpha = (index + 1) / dots.toFloat()),
                radius = 1.8.dp.toPx(),
                center = Offset(center.x + ring * cos(angle).toFloat(), center.y + ring * sin(angle).toFloat()),
            )
        }
    }
}

@Composable
private fun SongBody(
    cover: String,
    title: String,
    artists: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
    ) {
        AsyncImage(
            model = cover,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (artists.isNotBlank()) {
                Text(
                    text = artists,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FailedBody(message: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
