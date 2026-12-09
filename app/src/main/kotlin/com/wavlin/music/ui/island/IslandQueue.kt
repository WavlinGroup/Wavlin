/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import coil3.compose.AsyncImage
import com.wavlin.music.core.ext.metadata
import com.wavlin.music.playback.MusicService
import kotlinx.coroutines.delay

/** Songs listed from the current one on. Bounded because a queue can hold thousands. */
private const val QueueShown = 50
private const val QueueRefreshMs = 800L

private data class QueueRow(
    val index: Int,
    val mediaId: String,
    val title: String,
    val artists: String,
    val thumbnailUrl: String?,
)

/** The current song and what comes after it, in play order, so shuffle is respected. */
private fun Player.upcomingRows(): List<QueueRow> {
    val timeline = currentTimeline
    if (timeline.isEmpty) return emptyList()
    val rows = ArrayList<QueueRow>()
    val window = Timeline.Window()
    var index = currentMediaItemIndex
    while (index != C.INDEX_UNSET && rows.size < QueueShown) {
        val item = timeline.getWindow(index, window).mediaItem
        val song = item.metadata
        rows +=
            QueueRow(
                index = index,
                mediaId = item.mediaId,
                title = song?.title ?: item.mediaMetadata.title?.toString().orEmpty(),
                artists = song?.artists?.joinToString(", ") { it.name } ?: item.mediaMetadata.artist?.toString().orEmpty(),
                thumbnailUrl = song?.thumbnailUrl ?: item.mediaMetadata.artworkUri?.toString(),
            )
        index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffleModeEnabled)
    }
    return rows
}

private fun MusicService.playFromQueue(row: QueueRow) {
    // Listen Together guests follow the host.
    if (listenTogetherManager.isInRoom && !listenTogetherManager.isHost) return
    // The queue may have changed since the row was drawn.
    if (row.index >= player.mediaItemCount || player.getMediaItemAt(row.index).mediaId != row.mediaId) return
    val cast = castConnectionHandler
    if (cast?.isCasting?.value == true && cast.navigateToMediaIfInQueue(row.mediaId)) return
    if (!crossfadeToIndex(row.index)) player.seekToDefaultPosition(row.index)
    if (cast?.isCasting?.value != true) {
        player.prepare()
        player.playWhenReady = true
    }
}

/** Upcoming songs, tilted like the lyrics. Drag to scroll, tap a song to play it. */
@Composable
internal fun IslandQueue(
    service: MusicService,
    accent: Color,
    playing: Boolean,
    onTouch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows by produceState(emptyList<QueueRow>(), service) {
        while (true) {
            value = service.player.upcomingRows()
            delay(QueueRefreshMs)
        }
    }
    val latest by rememberUpdatedState(rows)
    val touch by rememberUpdatedState(onTouch)
    val list = rememberLazyListState()
    LaunchedEffect(rows.firstOrNull()?.index) { list.scrollToItem(0) }

    Box(
        modifier =
            modifier
                // The tilt only bends the drawing, so a tap is bent back before the row under it is looked up.
                .pointerInput(service) {
                    detectTapGestures { tap ->
                        val tilt =
                            tiltMatrix(size.width.toFloat(), size.height.toFloat(), false, LyricsFarEdgeScale, LyricsFarEdgeWidth)
                        val inverse = android.graphics.Matrix()
                        if (!tilt.invert(inverse)) return@detectTapGestures
                        val point = floatArrayOf(tap.x, tap.y)
                        inverse.mapPoints(point)
                        val hit =
                            list.layoutInfo.visibleItemsInfo.firstOrNull { point[1] >= it.offset && point[1] < it.offset + it.size }
                        val row = hit?.let { latest.getOrNull(it.index) } ?: return@detectTapGestures
                        touch()
                        service.playFromQueue(row)
                    }
                }.perspectiveTilt(farRight = false, farHeight = LyricsFarEdgeScale, farWidth = LyricsFarEdgeWidth),
    ) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
            items(rows, key = { it.index }) { row ->
                val current = row.index == rows.firstOrNull()?.index
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (current) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                            .padding(horizontal = 4.dp),
                ) {
                    AsyncImage(
                        model = row.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(
                            text = row.title,
                            color = Color.White.copy(alpha = if (current) 1f else 0.82f),
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = row.artists,
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (current) LevelBars(playing = playing, color = accent, modifier = Modifier.size(width = 12.dp, height = 12.dp))
                }
            }
        }
    }
}
