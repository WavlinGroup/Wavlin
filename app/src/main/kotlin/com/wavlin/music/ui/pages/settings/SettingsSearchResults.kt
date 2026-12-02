/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.settings

import androidx.compose.foundation.shape.CircleShape
import com.wavlin.music.ui.kit.LocalReduceGlass
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wavlin.music.R
import com.wavlin.music.ui.kit.staggeredReveal
import java.util.Locale

/** Catalog entries with their strings in the current language; rebuilt when the language changes. */
@Composable
fun rememberSettingsSearchHits(updaterAvailable: Boolean): List<SettingsSearchHit> {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(updaterAvailable, configuration) {
        settingsSearchEntries(updaterAvailable).map { entry ->
            SettingsSearchHit(
                entry = entry,
                title = context.getString(entry.titleRes),
                page = context.getString(entry.pageRes),
                description = entry.descriptionRes?.let { context.getString(it) },
            )
        }
    }
}

@Composable
fun SettingsSearchResults(
    query: String,
    hits: List<SettingsSearchHit>,
    onOpen: (SettingsSearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember(hits, query) { searchSettings(hits, query) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_search_empty, query.trim()),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 32.dp)
                    .staggeredReveal(0),
            )
        } else {
            results.forEachIndexed { index, hit ->
                SettingsSearchResultRow(hit, query, onClick = { onOpen(hit) }, modifier = Modifier.staggeredReveal(index))
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    hit: SettingsSearchHit,
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !LocalReduceGlass.current) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "settingsResultPress",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(scheme.onSurface.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.settings), contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = highlightMatch(hit.title, query, scheme.primary),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hit.entry.highlightKey != null) {
                Text(
                    text = hit.page,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (hit.description != null) {
                Text(
                    text = hit.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Bolds and tints the first occurrence of [query] in [text]; the text is unchanged when it only matches by other words. */
private fun highlightMatch(text: String, query: String, color: androidx.compose.ui.graphics.Color): AnnotatedString {
    val q = query.trim()
    val start = if (q.isEmpty()) -1 else text.lowercase(Locale.getDefault()).indexOf(q.lowercase(Locale.getDefault()))
    if (start < 0 || start + q.length > text.length) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), start, start + q.length)
    }
}
