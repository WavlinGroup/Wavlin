/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Layout after the Library screen of Mochy Music (GPL-3.0).
 */

package com.wavlin.music.ui.pages.collection

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.wavlin.music.R
import com.wavlin.music.core.config.LibraryFilter
import com.wavlin.music.ui.kit.LocalReduceGlass
import com.wavlin.music.ui.kit.rememberLoopPhase
import com.wavlin.music.ui.kit.staggeredReveal

/** A section of the library as a dashboard tile: its name, how many it holds and a cover from inside it. */
data class LibraryStat(
    val filter: LibraryFilter,
    val label: String,
    @DrawableRes val iconRes: Int,
    val count: Int?,
    val thumbUrl: String?,
)

@Composable
fun LibrarySearchPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(48.dp)
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh.copy(alpha = 0.9f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.search),
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.library_search_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurfaceVariant,
        )
    }
}

/** A strip of icons drifting past above "Import your music here!". Tapping opens the Spotify import; the cross hides it. */
@Composable
fun LibraryImportBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dismissed by rememberSaveable { mutableStateOf(false) }
    AnimatedVisibility(
        visible = !dismissed,
        exit = shrinkVertically(tween(260)) + fadeOut(tween(200)),
    ) {
        val cs = MaterialTheme.colorScheme
        val phase = rememberLoopPhase(durationMs = 16000, fallback = 0f)
        val icons = listOf(
            R.drawable.ic_spotify_logo,
            R.drawable.music_note,
            R.drawable.playlist_play,
            R.drawable.album,
            R.drawable.artist,
            R.drawable.mic,
        )
        val tints = listOf(Color(0xFF1DB954), cs.primary, cs.tertiary, cs.secondary, cs.primary, cs.tertiary)
        val tile = 52.dp
        val gap = 14.dp
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(cs.surfaceContainerLow)
                .clickable(onClick = onClick),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 16.dp),
            ) {
                Box(Modifier.fillMaxWidth().height(tile).clipToBounds()) {
                    val cycle = (tile + gap) * icons.size
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        modifier = Modifier
                            .wrapContentWidth(align = Alignment.Start, unbounded = true)
                            .graphicsLayer { translationX = -phase.value * cycle.toPx() },
                    ) {
                        repeat(3) {
                            icons.forEachIndexed { i, res ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(tile).clip(RoundedCornerShape(16.dp)).background(tints[i]),
                                ) {
                                    Icon(
                                        painter = painterResource(res),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.library_import_banner),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
            Icon(
                painter = painterResource(R.drawable.close),
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { dismissed = true }
                    .padding(5.dp),
            )
        }
    }
}

/** Four large tiles for songs, playlists, albums and artists, then compact ones for whatever else the library has. */
@Composable
fun LibraryStatsGrid(
    stats: List<LibraryStat>,
    onSelect: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        stats.take(4).chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEachIndexed { column, stat ->
                    LibraryStatTile(
                        stat = stat,
                        index = row * 2 + column,
                        onClick = { onSelect(stat.filter) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size < 2) Spacer(Modifier.weight(1f))
            }
        }
        stats.drop(4).chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEachIndexed { column, stat ->
                    LibraryLinkTile(
                        stat = stat,
                        index = 4 + row * 2 + column,
                        onClick = { onSelect(stat.filter) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size < 2) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LibraryStatTile(
    stat: LibraryStat,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryStatPress",
    )
    Box(
        modifier = modifier
            .height(92.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainerLow)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        if (stat.thumbUrl != null) {
            AsyncImage(
                model = stat.thumbUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 14.dp, y = 14.dp)
                    .size(64.dp)
                    .graphicsLayer { rotationZ = -8f }
                    .clip(RoundedCornerShape(14.dp)),
            )
        } else {
            Icon(
                painter = painterResource(stat.iconRes),
                contentDescription = null,
                tint = cs.onSurface.copy(alpha = 0.08f),
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 10.dp).size(64.dp),
            )
        }
        Column(Modifier.padding(start = 16.dp, top = 12.dp)) {
            Text(
                text = stat.label,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (stat.count != null) {
                Text(
                    text = stat.count.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                )
            }
        }
    }
}

@Composable
private fun LibraryLinkTile(
    stat: LibraryStat,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryLinkPress",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .height(60.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainerLow)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(34.dp).clip(CircleShape).background(cs.primary.copy(alpha = 0.16f)),
        ) {
            Icon(
                painter = painterResource(stat.iconRes),
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = stat.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A collection in the quick row: its name in the corner and a small tinted icon, in the same dark card as the tiles above. */
@Composable
fun LibraryCollectionTile(
    title: String,
    @DrawableRes iconRes: Int,
    accent: Color,
    index: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryCollectionPress",
    )
    Box(
        modifier = Modifier
            .width(132.dp)
            .height(76.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainerLow)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp, end = 14.dp),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}
