/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.wavlin.music.R
import com.wavlin.music.core.util.joinToArtistString
import com.wavlin.music.core.util.makeTimeString
import com.wavlin.music.integration.lyrics.LyricsUtils
import com.wavlin.music.models.MediaMetadata
import com.wavlin.music.playback.MusicService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PausedHideMs = 30_000L
private const val ExpandedIdleMs = 8_000L
private const val SwipeThreshold = 60f

private data class Playback(
    val playing: Boolean = false,
    val position: Long = 0L,
    val duration: Long = 0L,
)

/**
 * The now-playing island. Compact: cover and level bars. Tap opens the player card with a seek bar,
 * the current synced lyric line and controls. Long press opens the app, swipe sideways changes song,
 * swipe up closes the card or hides the island until the next song.
 */
@Composable
internal fun DynamicIsland(
    service: MusicService,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenApp: () -> Unit,
) {
    val metadata by service.currentMediaMetadata.collectAsStateWithLifecycle()
    val song = metadata ?: return
    // Games and videos run in landscape; stay out of their way.
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) return

    val playback by produceState(Playback(), service) {
        while (true) {
            val player = service.player
            value =
                Playback(
                    playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
                    position = player.currentPosition.coerceAtLeast(0L),
                    duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L,
                )
            delay(400L)
        }
    }

    var dismissedId by remember { mutableStateOf<String?>(null) }
    var idleHidden by remember { mutableStateOf(false) }
    LaunchedEffect(playback.playing, expanded) {
        idleHidden = false
        if (!playback.playing && !expanded) {
            delay(PausedHideMs)
            idleHidden = true
        }
    }
    if (idleHidden || dismissedId == song.id) return

    val accent = rememberIslandAccent(song.thumbnailUrl)

    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            (fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)))
                .using(
                    SizeTransform(clip = false) { _, _ ->
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    },
                )
        },
        contentAlignment = Alignment.TopCenter,
        label = "island",
    ) { open ->
        if (open) {
            ExpandedIsland(
                service = service,
                song = song,
                playback = playback,
                accent = accent,
                onCollapse = { onExpandedChange(false) },
                onOpenApp = onOpenApp,
            )
        } else {
            CompactIsland(
                service = service,
                song = song,
                playing = playback.playing,
                accent = accent,
                onExpand = { onExpandedChange(true) },
                onOpenApp = onOpenApp,
                onHide = { dismissedId = song.id },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactIsland(
    service: MusicService,
    song: MediaMetadata,
    playing: Boolean,
    accent: Color,
    onExpand: () -> Unit,
    onOpenApp: () -> Unit,
    onHide: () -> Unit,
) {
    val hide by rememberUpdatedState(onHide)
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .islandSurface(accent, CircleShape)
                .pointerInput(service) {
                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDragEnd = {
                            when {
                                dragY < -SwipeThreshold / 2 && -dragY > kotlin.math.abs(dragX) -> hide()
                                dragX < -SwipeThreshold -> service.skip(forward = true)
                                dragX > SwipeThreshold -> service.skip(forward = false)
                            }
                        },
                    ) { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                }.combinedClickable(onClick = onExpand, onLongClick = onOpenApp)
                .height(36.dp)
                .padding(horizontal = 7.dp),
    ) {
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = song.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(24.dp).clip(CircleShape),
        )
        Spacer(Modifier.width(76.dp))
        LevelBars(playing = playing, color = accent, modifier = Modifier.size(width = 20.dp, height = 16.dp))
        Spacer(Modifier.width(3.dp))
    }
}

@Composable
private fun ExpandedIsland(
    service: MusicService,
    song: MediaMetadata,
    playback: Playback,
    accent: Color,
    onCollapse: () -> Unit,
    onOpenApp: () -> Unit,
) {
    val collapse by rememberUpdatedState(onCollapse)
    // Any touch restarts the idle countdown.
    var touches by remember { mutableIntStateOf(0) }
    LaunchedEffect(touches) {
        delay(ExpandedIdleMs)
        collapse()
    }

    val dbSong by remember(song.id) { service.database.song(song.id) }.collectAsStateWithLifecycle(initialValue = null)
    val liked = dbSong?.song?.liked == true
    val lyrics by remember(song.id) { service.database.lyrics(song.id) }.collectAsStateWithLifecycle(initialValue = null)
    val lines =
        remember(lyrics?.lyrics) {
            lyrics?.lyrics?.takeIf { it.trimStart().startsWith("[") }?.let(LyricsUtils::parseLyrics).orEmpty()
        }
    val line = lines.getOrNull(LyricsUtils.findCurrentLineIndex(lines, playback.position))?.text?.takeIf { it.isNotBlank() }

    var dragFraction by remember(song.id) { mutableStateOf<Float?>(null) }
    var dragUp by remember { mutableFloatStateOf(0f) }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    Column(
        modifier =
            Modifier
                .width(minOf(screenWidth - 20.dp, 400.dp))
                .islandSurface(accent, RoundedCornerShape(34.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            dragUp = 0f
                            touches++
                        },
                        onDragEnd = { if (dragUp < -SwipeThreshold) collapse() },
                    ) { change, amount ->
                        change.consume()
                        dragUp += amount.y
                    }
                }.padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenApp),
            )
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenApp).padding(horizontal = 12.dp)) {
                Text(
                    text = song.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artists.joinToArtistString(" ${stringResource(R.string.and)} ") { it.name },
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LevelBars(playing = playback.playing, color = accent, modifier = Modifier.size(width = 22.dp, height = 20.dp))
        }

        if (line != null) {
            AnimatedContent(
                targetState = line,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                label = "islandLyric",
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) { text ->
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val progress =
            dragFraction ?: if (playback.duration > 0) (playback.position.toFloat() / playback.duration).coerceIn(0f, 1f) else 0f
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            TimeLabel(makeTimeString((progress * playback.duration).toLong()))
            Canvas(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(28.dp)
                        .padding(horizontal = 10.dp)
                        .pointerInput(song.id, playback.duration) {
                            detectTapGestures { offset ->
                                touches++
                                service.seekToFraction(offset.x / size.width, playback.duration)
                            }
                        }.pointerInput(song.id, playback.duration) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragFraction = (it.x / size.width).coerceIn(0f, 1f) },
                                onDragEnd = {
                                    dragFraction?.let { service.seekToFraction(it, playback.duration) }
                                    dragFraction = null
                                },
                                onDragCancel = { dragFraction = null },
                            ) { change, _ ->
                                change.consume()
                                touches++
                                dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            }
                        },
            ) {
                val thickness = if (dragFraction != null) 8.dp.toPx() else 5.dp.toPx()
                val top = (size.height - thickness) / 2
                val radius = CornerRadius(thickness / 2)
                drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(0f, top), Size(size.width, thickness), radius)
                drawRoundRect(Color.White, Offset(0f, top), Size(size.width * progress, thickness), radius)
            }
            TimeLabel("-" + makeTimeString(((1f - progress) * playback.duration).toLong()))
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IslandButton(if (liked) R.drawable.favorite else R.drawable.favorite_border, if (liked) Color(0xFFFF453A) else Color.White) {
                touches++
                service.toggleLike()
            }
            IslandButton(R.drawable.skip_previous) {
                touches++
                service.skip(forward = false)
            }
            IslandButton(if (playback.playing) R.drawable.pause else R.drawable.play, size = 34) {
                touches++
                service.togglePlayback()
            }
            IslandButton(R.drawable.skip_next) {
                touches++
                service.skip(forward = true)
            }
            IslandButton(R.drawable.close, Color.White.copy(alpha = 0.7f)) { collapse() }
        }
    }
}

@Composable
private fun TimeLabel(text: String) {
    Text(text = text, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
}

@Composable
private fun IslandButton(
    icon: Int,
    tint: Color = Color.White,
    size: Int = 26,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(52.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size.dp))
    }
}

/** Black pane with a glow of the artwork colour at the bottom and a thin lit rim. */
private fun Modifier.islandSurface(
    accent: Color,
    shape: androidx.compose.ui.graphics.Shape,
): Modifier =
    clip(shape)
        .background(Brush.verticalGradient(0.35f to Color.Black, 1f to lerp(Color.Black, accent, 0.38f)))
        .border(0.75.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.28f))), shape)

/** Four bars that move while music plays and rest as dots when paused. */
@Composable
private fun LevelBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val phases =
        if (playing) {
            val transition = rememberInfiniteTransition(label = "levels")
            listOf(420, 310, 520, 360).map { duration ->
                transition.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(duration), RepeatMode.Reverse),
                    label = "level",
                )
            }
        } else {
            null
        }
    Canvas(modifier) {
        val bar = size.width / 7
        repeat(4) { index ->
            val height = maxOf(bar, size.height * (phases?.get(index)?.value ?: 0f))
            drawRoundRect(
                color = color,
                topLeft = Offset(index * bar * 2, (size.height - height) / 2),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

/** Dominant artwork colour, brightened so the bars stay visible on black. */
@Composable
private fun rememberIslandAccent(thumbnailUrl: String?): Color {
    val context = LocalContext.current
    val extracted by produceState(Color.White, thumbnailUrl) {
        value =
            withContext(Dispatchers.IO) {
                if (thumbnailUrl == null) return@withContext null
                val request =
                    ImageRequest
                        .Builder(context)
                        .data(thumbnailUrl)
                        .size(100, 100)
                        .allowHardware(false)
                        .build()
                val bitmap = runCatching { context.imageLoader.execute(request) }.getOrNull()?.image?.toBitmap()
                bitmap?.let {
                    val palette = Palette.from(it).maximumColorCount(8).generate()
                    val argb = palette.getVibrantColor(palette.getDominantColor(0))
                    if (argb == 0) null else lerp(Color(argb), Color.White, 0.2f)
                }
            } ?: Color.White
    }
    val animated by animateColorAsState(extracted, tween(500), label = "islandAccent")
    return animated
}

/** Listen Together guests follow the host, so their controls do nothing. */
private val MusicService.followsHost: Boolean
    get() = listenTogetherManager.isInRoom && !listenTogetherManager.isHost

private fun MusicService.togglePlayback() {
    if (followsHost) return
    val cast = castConnectionHandler
    if (cast?.isCasting?.value == true) {
        if (cast.castIsPlaying.value) cast.pause() else cast.play()
        return
    }
    if (player.playbackState == Player.STATE_IDLE) player.prepare()
    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0, 0)
    player.playWhenReady = !player.playWhenReady
}

private fun MusicService.skip(forward: Boolean) {
    if (followsHost) return
    val cast = castConnectionHandler
    if (cast?.isCasting?.value == true) {
        if (forward) cast.skipToNext() else cast.skipToPrevious()
        return
    }
    if (forward) player.seekToNext() else player.seekToPrevious()
    player.prepare()
    player.playWhenReady = true
}

private fun MusicService.seekToFraction(
    fraction: Float,
    duration: Long,
) {
    if (followsHost || duration <= 0) return
    val position = (fraction.coerceIn(0f, 1f) * duration).toLong()
    val cast = castConnectionHandler
    if (cast?.isCasting?.value == true) cast.seekTo(position) else player.seekTo(position)
}
