/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.collection

import androidx.compose.ui.unit.Dp
import com.wavlin.music.core.config.GridItemSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wavlin.music.core.config.LibraryFilter
import com.wavlin.music.ui.kit.LocalReduceGlass
import com.wavlin.music.ui.kit.rememberLoopPhase
import com.wavlin.music.ui.kit.staggeredReveal

/** One scrolling row of pills for the library sections, each with its item count when known. Keeps the top of the page short. */
@Composable
fun LibraryHubGrid(
    categories: List<LibraryCategory>,
    counts: Map<LibraryFilter, Int>,
    onSelect: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        itemsIndexed(categories, key = { _, category -> category.filter.name }) { index, category ->
            LibraryHubChip(
                category = category,
                count = counts[category.filter],
                index = index,
                onClick = { onSelect(category.filter) },
            )
        }
    }
}

@Composable
private fun LibraryHubChip(
    category: LibraryCategory,
    count: Int?,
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
        label = "libraryHubPress",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .height(40.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        Icon(
            painter = painterResource(category.iconRes),
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            maxLines = 1,
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cs.primary,
            )
        }
    }
}

/** Smallest cell width of the library grids: three covers per row on a phone, four when the small size is chosen. */
internal fun libraryGridMinSize(size: GridItemSize): Dp = if (size == GridItemSize.BIG) 104.dp else 84.dp

/**
 * A collection as a square tile, the same shape as the covers in the grid below. Each collection gets its own accent
 * from the theme, a faint oversized icon as texture, and its name in the corner.
 */
@Composable
fun LibraryPinnedCard(
    collection: LibraryCollection,
    index: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val accent =
        when (collection.colorSlot % 3) {
            0 -> cs.primary
            1 -> cs.tertiary
            else -> cs.secondary
        }
    val onContainer = cs.onSurface
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryPinnedPress",
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .size(104.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.3f), cs.surfaceContainerHigh)))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(collection.iconRes),
            contentDescription = null,
            tint = accent.copy(alpha = 0.14f),
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-14).dp).size(84.dp),
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(12.dp),
        ) {
            Icon(
                painter = painterResource(collection.iconRes),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Home-style pill buttons for the two things you add to a library, in place of the floating buttons that covered the covers. */
@Composable
fun LibraryActionPills(
    onCreatePlaylist: () -> Unit,
    onImportSpotify: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        LibraryActionPill(
            iconRes = com.wavlin.music.R.drawable.add,
            label = androidx.compose.ui.res.stringResource(com.wavlin.music.R.string.create_playlist),
            onClick = onCreatePlaylist,
            modifier = Modifier.weight(1f),
        )
        LibraryActionPill(
            iconRes = com.wavlin.music.R.drawable.ic_spotify_logo,
            label = androidx.compose.ui.res.stringResource(com.wavlin.music.R.string.library_import_spotify),
            onClick = onImportSpotify,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LibraryActionPill(
    iconRes: Int,
    label: String,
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
        label = "libraryPillPress",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh.copy(alpha = 0.9f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = cs.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
