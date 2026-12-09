/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.core.content.ContextCompat
import android.os.BatteryManager
import android.content.IntentFilter
import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import com.wavlin.music.db.entities.LyricsEntity
import com.wavlin.music.integration.lyrics.LyricsEntry
import com.wavlin.music.integration.lyrics.LyricsUtils
import com.wavlin.music.models.MediaMetadata
import com.wavlin.music.playback.MusicService
import com.wavlin.music.ui.state.VoiceSearchController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import androidx.compose.foundation.layout.BoxScope

private const val PausedHideMs = 30_000L
private const val ExpandedIdleMs = 8_000L
private const val SwipeThreshold = 60f
private const val ChargingFlashMs = 4_000L

/** Between these shares of the open height the compact pill and the open card cross-fade. */
private const val CrossfadeStart = 0.2f
private const val CrossfadeSpan = 0.2f
private val ChargingGreen = Color(0xFF30D158)

/** How opaque the island surface is. 1f is solid black; lower lets the screen behind show through. */
private const val SurfaceAlpha = 0.86f

/** Landscape notch: flat against the top edge, rounded only at the bottom. */
internal val NotchCompactHeight = 32.dp
private val NotchCompactCorner = 14.dp
private val NotchExpandedCorner = 28.dp

/** Compact width without the gap for the camera: cover, level bars and their padding. */
private val CompactChrome = 61.dp
private val DefaultCameraGap = 76.dp
private val ExpandedMaxWidth = 340.dp

/** Lyrics perspective: the far (left) edge is this tall and this far across, compared with the near edge. */
internal const val LyricsFarEdgeScale = 0.74f
internal const val LyricsFarEdgeWidth = 0.9f

/** Cover half perspective: the far (right) edge. Milder than the lyrics, because the buttons are in it. */
private const val CoverFarEdgeScale = 0.82f
private const val CoverFarEdgeWidth = 0.94f
private val ExpandedSideMargin = 20.dp

/** Space the open card keeps above itself, so it never touches the top edge of the screen. */
internal val ExpandedMinTop = 8.dp

/** Same height in player and lyrics mode, so switching modes never moves the window. */
private val ExpandedBodyHeight = 184.dp

/** Fixed sizes of the island in both states, so the window never has to resize while it animates. */
internal data class IslandLayout(
    val compactWidth: Dp,
    val compactHeight: Dp,
    val cameraGap: Dp,
    val expandedWidth: Dp,
    val expandedHeight: Dp,
    val expandedTopInset: Dp,
    val expandedTopGap: Dp,
    val notch: Boolean,
) {
    /** The open card's window is taller than the card itself by the gap above it. */
    val expandedWindowHeight: Dp get() = expandedHeight + expandedTopGap
}

internal fun islandLayout(
    screenWidth: Dp,
    cameraGap: Dp = DefaultCameraGap,
    compactHeight: Dp = 36.dp,
    expandedTopInset: Dp = 0.dp,
    expandedTopGap: Dp = 0.dp,
    notch: Boolean = false,
) = IslandLayout(
    compactWidth = CompactChrome + cameraGap,
    compactHeight = compactHeight,
    cameraGap = cameraGap,
    expandedWidth = minOf(screenWidth - ExpandedSideMargin * 2, ExpandedMaxWidth),
    expandedHeight = ExpandedBodyHeight + expandedTopInset,
    expandedTopInset = expandedTopInset,
    expandedTopGap = expandedTopGap,
    notch = notch,
)

private enum class CardPage { PLAYER, LYRICS, QUEUE }

private data class Playback(
    val playing: Boolean = false,
    val position: Long = 0L,
    val duration: Long = 0L,
)

/**
 * The now-playing island. Compact: cover and level bars around the camera. Tap opens the player card with
 * lyrics, a seek bar and controls. Long press opens the app, swipe sideways changes song, swipe up closes
 * the card or hides the island until the next song.
 */
@Composable
internal fun DynamicIsland(
    service: MusicService,
    layout: IslandLayout,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenApp: () -> Unit,
) {
    val metadata by service.currentMediaMetadata.collectAsStateWithLifecycle()
    val song = metadata ?: return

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

    // The window keeps one size per state; only this surface grows and shrinks inside it.
    val transition = updateTransition(expanded, label = "island")
    val settle = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val width by transition.animateDp({ settle }, label = "islandWidth") { if (it) layout.expandedWidth else layout.compactWidth }
    val height by transition.animateDp({ settle }, label = "islandHeight") { if (it) layout.expandedHeight else layout.compactHeight }
    val corner by transition.animateDp({ settle }, label = "islandCorner") {
        when {
            it -> if (layout.notch) NotchExpandedCorner else 34.dp
            layout.notch -> NotchCompactCorner
            else -> layout.compactHeight / 2
        }
    }
    val topGap by transition.animateDp({ settle }, label = "islandTopGap") { if (it) layout.expandedTopGap else 0.dp }
    val shape =
        if (layout.notch) {
            RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = corner, bottomStart = corner)
        } else {
            RoundedCornerShape(corner)
        }
    // The fade follows the size of the surface, not a timer, so the card never empties out while it is
    // still shrinking, and the pill never pops in before the surface has nearly reached its size.
    val heightSpan = (layout.expandedHeight - layout.compactHeight).value
    val growth = if (heightSpan > 0f) ((height - layout.compactHeight).value / heightSpan).coerceIn(0f, 1f) else if (expanded) 1f else 0f
    val expandedAlpha = ((growth - CrossfadeStart) / CrossfadeSpan).coerceIn(0f, 1f)

    // The small floating pill is solid black so the status bar behind it cannot show through. The card and the landscape notch stay see-through.
    val surfaceAlpha = if (layout.notch) SurfaceAlpha else SurfaceAlpha + (1f - SurfaceAlpha) * (1f - expandedAlpha)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.padding(top = topGap).width(width).height(height).islandSurface(accent, shape, surfaceAlpha),
        ) {
            if (expandedAlpha < 1f) {
                CompactIsland(
                    service = service,
                    song = song,
                    layout = layout,
                    playing = playback.playing,
                    progress = if (playback.duration > 0) playback.position.toFloat() / playback.duration else 0f,
                    accent = accent,
                    onExpand = { onExpandedChange(true) },
                    onOpenApp = onOpenApp,
                    onHide = { dismissedId = song.id },
                    modifier = Modifier.graphicsLayer { alpha = 1f - expandedAlpha },
                )
            }
            if (expandedAlpha > 0f) {
                ExpandedIsland(
                    service = service,
                    song = song,
                    playback = playback,
                    accent = accent,
                    layout = layout,
                    onCollapse = { onExpandedChange(false) },
                    onOpenApp = onOpenApp,
                    modifier = Modifier.graphicsLayer { alpha = expandedAlpha },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactIsland(
    service: MusicService,
    song: MediaMetadata,
    layout: IslandLayout,
    playing: Boolean,
    progress: Float,
    accent: Color,
    onExpand: () -> Unit,
    onOpenApp: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hide by rememberUpdatedState(onHide)
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            modifier
                .requiredWidth(layout.compactWidth)
                .height(layout.compactHeight)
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
                .padding(start = 6.dp, end = 9.dp),
    ) {
        CoverWithProgress(song = song, progress = progress, accent = accent)
        val charge = rememberChargingFlash()
        AnimatedContent(
            targetState = charge,
            transitionSpec = { (fadeIn(tween(220)) + scaleIn()) togetherWith (fadeOut(tween(160)) + scaleOut()) },
            contentAlignment = Alignment.CenterEnd,
            label = "islandTrailing",
        ) { percent ->
            if (percent == null) {
                LevelBars(playing = playing, color = accent, modifier = Modifier.size(width = 20.dp, height = 16.dp))
            } else {
                Text(text = "$percent%", color = ChargingGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/** Round cover inside a ring that fills as the song plays. A new song flips the cover over. */
@Composable
private fun CoverWithProgress(
    song: MediaMetadata,
    progress: Float,
    accent: Color,
) {
    val filled by animateFloatAsState(progress.coerceIn(0f, 1f), tween(400, easing = LinearEasing), label = "islandRing")
    val flip = remember { Animatable(0f) }
    var shownId by remember { mutableStateOf(song.id) }
    LaunchedEffect(song.id) {
        if (shownId != song.id) {
            shownId = song.id
            flip.snapTo(-180f)
            flip.animateTo(0f, tween(520))
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(26.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 1.8.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, useCenter = false, topLeft = topLeft, size = arc, style = Stroke(stroke))
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * filled,
                useCenter = false,
                topLeft = topLeft,
                size = arc,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = song.title,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(20.dp)
                    // Past the half turn the face would be mirrored, so mirror it back.
                    .graphicsLayer { rotationY = if (flip.value < -90f) flip.value + 180f else flip.value }
                    .clip(CircleShape),
        )
    }
}

/** Battery percent for a few seconds after a charger is plugged in, otherwise null. */
@Composable
private fun rememberChargingFlash(): Int? {
    val context = LocalContext.current
    var percent by remember { mutableStateOf<Int?>(null) }
    var plugs by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        var wasPlugged: Boolean? = null
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    received: Context?,
                    intent: Intent?,
                ) {
                    if (intent == null) return
                    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    // The first delivery only says how things stand; flash on a change to plugged.
                    if (plugged && wasPlugged == false && level >= 0 && scale > 0) {
                        percent = level * 100 / scale
                        plugs++
                    }
                    if (!plugged) percent = null
                    wasPlugged = plugged
                }
            }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(plugs) {
        if (plugs > 0) {
            delay(ChargingFlashMs)
            percent = null
        }
    }
    return percent
}

@Composable
private fun ExpandedIsland(
    service: MusicService,
    song: MediaMetadata,
    playback: Playback,
    accent: Color,
    layout: IslandLayout,
    onCollapse: () -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val collapse by rememberUpdatedState(onCollapse)
    // Any touch anywhere on the card restarts the idle countdown, and a finger held down keeps it open.
    var lastTouchMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var fingerDown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val idleMs = if (fingerDown) 0L else SystemClock.uptimeMillis() - lastTouchMs
            if (idleMs >= ExpandedIdleMs) {
                collapse()
                return@LaunchedEffect
            }
            delay(ExpandedIdleMs - idleMs)
        }
    }

    val lyrics by remember(song.id) { service.database.lyrics(song.id) }.collectAsStateWithLifecycle(initialValue = null)
    val lines =
        remember(lyrics?.lyrics) {
            lyrics
                ?.lyrics
                ?.takeIf { it != LyricsEntity.LYRICS_NOT_FOUND && it.trimStart().startsWith("[") }
                ?.let(LyricsUtils::parseLyrics)
                .orEmpty()
        }

    // The app only saves lyrics when its lyrics screen asks for them, so look them up here when missing.
    var lookingUp by remember(song.id) { mutableStateOf(false) }
    LaunchedEffect(song.id) {
        if (service.database.lyrics(song.id).first() != null) return@LaunchedEffect
        lookingUp = true
        try {
            val fetched = service.lyricsHelper.getLyrics(song)
            service.database.query {
                upsert(LyricsEntity(id = song.id, lyrics = fetched.lyrics, provider = fetched.provider))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.w(error, "Dynamic island lyrics lookup failed")
        } finally {
            lookingUp = false
        }
    }

    var page by remember { mutableStateOf(CardPage.PLAYER) }
    var dragUp by remember { mutableFloatStateOf(0f) }
    val touch: () -> Unit = { lastTouchMs = SystemClock.uptimeMillis() }
    val topPadding = 14.dp + layout.expandedTopInset

    Box(
        modifier =
            modifier
                .requiredWidth(layout.expandedWidth)
                // Measured at full height so the content never squeezes while the surface is still growing.
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .height(layout.expandedHeight)
                .pointerInput(Unit) {
                    // Only watches, never consumes: every touch on the card counts as still being used.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            lastTouchMs = SystemClock.uptimeMillis()
                            fingerDown = event.changes.any { it.pressed }
                        }
                    }
                }.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            dragUp = 0f
                            touch()
                        },
                        onDragEnd = { if (dragUp < -SwipeThreshold) collapse() },
                    ) { change, amount ->
                        change.consume()
                        dragUp += amount.y
                    }
                },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "islandMode",
            modifier = Modifier.fillMaxSize(),
        ) { shown ->
            when (shown) {
                CardPage.LYRICS ->
                    SideMode(service, song, playback, topPadding, touch) {
                        IslandLyrics(
                            lines = lines,
                            position = playback.position,
                            lookingUp = lookingUp && lyrics == null,
                            modifier = sidePaneModifier(0.46f, topPadding),
                        )
                    }
                CardPage.QUEUE ->
                    SideMode(service, song, playback, topPadding, touch) {
                        IslandQueue(service, accent, playback.playing, touch, sidePaneModifier(0.48f, topPadding))
                    }
                CardPage.PLAYER ->
                    PlayerMode(
                        service, song, playback, accent, topPadding, touch, onOpenApp,
                        onClose = { collapse() },
                        onVoice = {
                            collapse()
                            VoiceSearchController.get(service).startFromIsland()
                        },
                    )
            }
        }

        // Over the lyrics or the queue the buttons lean the same way as that side; on the flat player page they lie flat.
        val lean by animateFloatAsState(if (page == CardPage.PLAYER) 0f else 1f, tween(260), label = "islandButtonLean")
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topPadding, end = 16.dp)
                    .perspectiveTilt(
                        farRight = false,
                        farHeight = 1f - (1f - LyricsFarEdgeScale) * lean,
                        farWidth = 1f - (1f - LyricsFarEdgeWidth) * lean,
                    ),
        ) {
            PageButton(R.drawable.queue_music) {
                touch()
                page = if (page == CardPage.QUEUE) CardPage.PLAYER else CardPage.QUEUE
            }
            PageButton(R.drawable.lyrics) {
                touch()
                page = if (page == CardPage.LYRICS) CardPage.PLAYER else CardPage.LYRICS
            }
        }
    }
}

@Composable
private fun PageButton(
    icon: Int,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                // Lit from above, so the button reads as a raised disc.
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFC4C8D0))))
                .clickable(onClick = onClick),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
    }
}

/** Where the lyrics or the queue sit: the right part of the card, below the page buttons. */
private fun BoxScope.sidePaneModifier(
    widthFraction: Float,
    topPadding: Dp,
): Modifier =
    Modifier
        .align(Alignment.CenterEnd)
        .fillMaxHeight()
        .fillMaxWidth(widthFraction)
        .padding(start = 4.dp, end = 16.dp, top = topPadding + 40.dp, bottom = 14.dp)

@Composable
private fun PlayerMode(
    service: MusicService,
    song: MediaMetadata,
    playback: Playback,
    accent: Color,
    topPadding: Dp,
    onTouch: () -> Unit,
    onOpenApp: () -> Unit,
    onClose: () -> Unit,
    onVoice: () -> Unit,
) {
    val dbSong by remember(song.id) { service.database.song(song.id) }.collectAsStateWithLifecycle(initialValue = null)
    val liked = dbSong?.song?.liked == true
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = topPadding, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 82.dp)) {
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

        SeekRow(service, song, playback, onTouch)

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IslandButton(
                if (liked) R.drawable.favorite else R.drawable.favorite_border,
                if (liked) Color(0xFFFF453A) else Color.White,
                buttonSize = 46.dp,
            ) {
                onTouch()
                service.toggleLike()
            }
            TransportButtons(service, playback, onTouch, buttonSize = 46.dp)
            IslandButton(R.drawable.mic, Color.White, buttonSize = 46.dp) {
                onTouch()
                onVoice()
            }
            IslandButton(R.drawable.close, Color.White.copy(alpha = 0.7f), buttonSize = 46.dp) { onClose() }
        }
    }
}

/**
 * Cover, title, seek bar and controls on the left, [side] (lyrics or queue) on the right. Both halves are drawn
 * in perspective, the left one receding to the right and the right one to the left, like a curved screen.
 */
@Composable
private fun SideMode(
    service: MusicService,
    song: MediaMetadata,
    playback: Playback,
    topPadding: Dp,
    onTouch: () -> Unit,
    side: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(0.62f)
                    .perspectiveTilt(farRight = true, farHeight = CoverFarEdgeScale, farWidth = CoverFarEdgeWidth),
        ) {
            // The cover fades out to transparent on its right side, so no edge shows against the card.
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = SurfaceAlpha
                            compositingStrategy = CompositingStrategy.Offscreen
                        }.drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(0f to Color.Black, 0.45f to Color.Black.copy(alpha = 0.6f), 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn,
                            )
                            // The tilt slants the top and bottom edges of the cover, so fade them out instead of
                            // leaving a hard diagonal line against the card.
                            drawRect(
                                brush =
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.18f to Color.Black,
                                        0.82f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
            ) {
                AsyncImage(
                    model = song.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.15f)))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.75f))))
            }

            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxHeight().fillMaxWidth(0.8f).padding(start = 18.dp, end = 4.dp, top = topPadding, bottom = 8.dp),
            ) {
                Column {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artists.joinToArtistString(" ${stringResource(R.string.and)} ") { it.name },
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column {
                    SeekRow(service, song, playback, onTouch)
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TransportButtons(service, playback, onTouch, buttonSize = 44.dp)
                    }
                }
            }
        }

        side()
    }
}

/**
 * Draws the content in perspective, as if laid on a wall: one vertical edge keeps its full height and the
 * other edge is [farHeight] as tall and [farWidth] of the width away. [farRight] picks which edge recedes.
 * Only the drawing is bent, taps still land on the flat layout.
 */
internal fun Modifier.perspectiveTilt(
    farRight: Boolean,
    farHeight: Float,
    farWidth: Float,
): Modifier =
    drawWithContent {
        val tilt = tiltMatrix(size.width, size.height, farRight, farHeight, farWidth)
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.concat(tilt)
            this@drawWithContent.drawContent()
            native.restore()
        }
    }

internal fun tiltMatrix(
    width: Float,
    height: Float,
    farRight: Boolean,
    farHeight: Float,
    farWidth: Float,
): android.graphics.Matrix {
    val farInset = height * (1f - farHeight) / 2f
    val farX = width * farWidth
    val target =
        if (farRight) {
            floatArrayOf(0f, 0f, farX, farInset, farX, height - farInset, 0f, height)
        } else {
            floatArrayOf(width - farX, farInset, width, 0f, width, height, width - farX, height - farInset)
        }
    return android.graphics.Matrix().apply {
        setPolyToPoly(floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height), 0, target, 0, 4)
    }
}

@Composable
private fun SeekRow(
    service: MusicService,
    song: MediaMetadata,
    playback: Playback,
    onTouch: () -> Unit,
) {
    var dragFraction by remember(song.id) { mutableStateOf<Float?>(null) }
    val progress =
        dragFraction ?: if (playback.duration > 0) (playback.position.toFloat() / playback.duration).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        TimeLabel(makeTimeString((progress * playback.duration).toLong()))
        Canvas(
            modifier =
                Modifier
                    .weight(1f)
                    .height(28.dp)
                    .padding(horizontal = 10.dp)
                    .pointerInput(song.id, playback.duration) {
                        detectTapGestures { offset ->
                            onTouch()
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
                            onTouch()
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
}

@Composable
private fun TransportButtons(
    service: MusicService,
    playback: Playback,
    onTouch: () -> Unit,
    buttonSize: Dp = 52.dp,
) {
    IslandButton(R.drawable.skip_previous, buttonSize = buttonSize) {
        onTouch()
        service.skip(forward = false)
    }
    IslandButton(if (playback.playing) R.drawable.pause else R.drawable.play, size = 34, buttonSize = buttonSize) {
        onTouch()
        service.togglePlayback()
    }
    IslandButton(R.drawable.skip_next, buttonSize = buttonSize) {
        onTouch()
        service.skip(forward = true)
    }
}

/**
 * The current synced line in white with the next two dimmed below it. The block rolls up on each change and is
 * drawn in perspective, big on its right edge and receding to the left, like text laid onto a wall.
 */
@Composable
private fun IslandLyrics(
    lines: List<LyricsEntry>,
    position: Long,
    lookingUp: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.perspectiveTilt(farRight = false, farHeight = LyricsFarEdgeScale, farWidth = LyricsFarEdgeWidth),
    ) {
        if (lines.isEmpty()) {
            Text(
                text = stringResource(if (lookingUp) R.string.dynamic_island_lyrics_loading else R.string.dynamic_island_lyrics_none),
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
            )
            return@Box
        }
        val index = LyricsUtils.findCurrentLineIndex(lines, position).coerceAtLeast(0)
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                (slideInVertically(tween(280)) { it / 3 } + fadeIn(tween(280))) togetherWith
                    (slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(180)))
            },
            label = "islandLyrics",
        ) { current ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = lines.getOrNull(current)?.text?.ifBlank { "♪" } ?: "",
                    color = Color.White,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = Shadow(color = Color.White.copy(alpha = 0.55f), blurRadius = 14f)),
                )
                for (offset in 1..2) {
                    Text(
                        text = lines.getOrNull(current + offset)?.text.orEmpty(),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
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
    buttonSize: Dp = 52.dp,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(buttonSize).clip(CircleShape).clickable(onClick = onClick),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size.dp))
    }
}

/**
 * Black pane, see-through by [alpha], made to look like a lit glass object: a glossy highlight on top, a glow
 * of the artwork colour at the bottom, a bright rim in that colour and a thin inner bevel.
 */
internal fun Modifier.islandSurface(
    accent: Color,
    shape: androidx.compose.ui.graphics.Shape,
    alpha: Float = SurfaceAlpha,
): Modifier {
    val light = lerp(Color.White, accent, 0.55f)
    return clip(shape)
        .background(
            Brush.verticalGradient(
                0.35f to Color.Black.copy(alpha = alpha),
                1f to lerp(Color.Black, accent, 0.38f).copy(alpha = alpha),
            ),
        ).drawBehind {
            // Gloss across the top and a soft pool of light at the bottom.
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.38f to Color.Transparent))
            drawRect(Brush.verticalGradient(0.62f to Color.Transparent, 1f to accent.copy(alpha = 0.22f)))
        }.drawWithContent {
            drawContent()
            // Inner bevel: dark on the upper edge, light on the lower edge, like a rounded lip.
            inset(1.6.dp.toPx()) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.White.copy(alpha = 0.14f))),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }.border(
            1.5.dp,
            Brush.linearGradient(listOf(light.copy(alpha = 0.95f), accent.copy(alpha = 0.4f), light.copy(alpha = 0.75f))),
            shape,
        )
}

/** Four bars that move while music plays and rest as dots when paused. */
@Composable
internal fun LevelBars(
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
    val crossfaded = if (forward) crossfadeSkip(forward = true) else player.currentPosition <= 3000L && crossfadeSkip(forward = false)
    if (!crossfaded) {
        if (forward) player.seekToNext() else player.seekToPrevious()
    }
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
