/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import android.text.format.Formatter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wavlin.music.R

/** Share of the total each size takes, in the same order; all zeros when nothing is stored yet. Negative sizes count as 0. */
internal fun storageFractions(vararg bytes: Long): List<Float> {
    val clean = bytes.map { it.coerceAtLeast(0L) }
    val total = clean.sum()
    if (total <= 0L) return clean.map { 0f }
    return clean.map { it.toDouble().div(total.toDouble()).toFloat() }
}

/** One stacked bar for what the app keeps on the device, with a legend. The segments grow in once and follow later changes. */
@Composable
fun StorageUsageCard(
    downloadBytes: Long,
    songCacheBytes: Long,
    imageCacheBytes: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val labels = listOf(R.string.downloaded_songs, R.string.song_cache, R.string.image_cache)
    val sizes = listOf(downloadBytes, songCacheBytes, imageCacheBytes)
    val colors = listOf(scheme.primary, scheme.tertiary, scheme.secondary)
    val spec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    val fractions = storageFractions(downloadBytes, songCacheBytes, imageCacheBytes)
    val animated = fractions.map { animateFloatAsState(it, spec, label = "storageSegment").value }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(durationMillis = 900, easing = SettingsCollapseEasing)) }
    val total = sizes.sumOf { it.coerceAtLeast(0L) }

    SettingsPreviewFrame(label = stringResource(R.string.storage), modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        ) {
            Text(
                text = Formatter.formatShortFileSize(context, total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(scheme.onSurface.copy(alpha = 0.08f)),
            ) {
                var used = 0f
                animated.forEachIndexed { index, fraction ->
                    val w = fraction * reveal.value
                    if (w > 0.001f) {
                        used += w
                        Box(Modifier.weight(w).fillMaxHeight().background(colors[index]))
                    }
                }
                val rest = 1f - used
                if (rest > 0.001f) Spacer(Modifier.weight(rest))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(colors[index]))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = Formatter.formatShortFileSize(context, sizes[index].coerceAtLeast(0L)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
