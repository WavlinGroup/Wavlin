/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.collection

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

/** Two cards per row for the library sections, each showing how much is in it when that is known. */
@Composable
fun LibraryHubGrid(
    categories: List<LibraryCategory>,
    counts: Map<LibraryFilter, Int>,
    onSelect: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        categories.chunked(2).forEachIndexed { rowIndex, rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEachIndexed { column, category ->
                    LibraryHubCard(
                        category = category,
                        count = counts[category.filter],
                        index = rowIndex * 2 + column,
                        onClick = { onSelect(category.filter) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size < 2) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LibraryHubCard(
    category: LibraryCategory,
    count: Int?,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val (start, end) =
        when (index % 3) {
            0 -> cs.primaryContainer to cs.tertiaryContainer
            1 -> cs.secondaryContainer to cs.primaryContainer
            else -> cs.tertiaryContainer to cs.secondaryContainer
        }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryHubPress",
    )
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .height(112.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(start.copy(alpha = 0.9f), end.copy(alpha = 0.72f))))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(category.iconRes),
            contentDescription = null,
            tint = cs.onPrimaryContainer.copy(alpha = 0.1f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 16.dp, y = 16.dp).size(96.dp),
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(cs.onPrimaryContainer.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        painter = painterResource(category.iconRes),
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (count != null) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.onPrimaryContainer.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A collection card with a slowly spinning record on its right edge. */
@Composable
fun LibraryVinylCard(
    collection: LibraryCollection,
    index: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val (start, end) =
        when (collection.colorSlot % 3) {
            0 -> cs.primaryContainer to cs.tertiaryContainer
            1 -> cs.secondaryContainer to cs.primaryContainer
            else -> cs.tertiaryContainer to cs.secondaryContainer
        }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalReduceGlass.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "libraryVinylPress",
    )
    val spin = rememberLoopPhase(durationMs = 18000, fallback = 0.08f)
    val ring = cs.onPrimaryContainer.copy(alpha = 0.16f)
    val shine = cs.onPrimaryContainer.copy(alpha = 0.34f)
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .width(168.dp)
            .height(116.dp)
            .staggeredReveal(index)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(start.copy(alpha = 0.9f), end.copy(alpha = 0.72f))))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.86f, size.height * 0.5f)
            val radius = size.height * 0.8f
            rotate(degrees = spin.value * 360f, pivot = center) {
                for (i in 1..3) {
                    drawCircle(ring, radius = radius * (0.38f + 0.2f * i), center = center, style = Stroke(width = 1.5.dp.toPx()))
                }
                drawArc(
                    color = shine,
                    startAngle = -30f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
                    size = Size(radius * 1.56f, radius * 1.56f),
                    style = Stroke(width = 4.dp.toPx()),
                )
            }
            drawCircle(cs.onPrimaryContainer.copy(alpha = 0.22f), radius = radius * 0.2f, center = center)
        }
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp).clip(CircleShape).background(cs.onPrimaryContainer.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painter = painterResource(collection.iconRes),
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.62f),
            )
        }
    }
}
