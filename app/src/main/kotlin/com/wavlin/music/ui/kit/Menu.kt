/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import com.wavlin.music.R
import com.wavlin.music.ui.style.LocalWavlinLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Material3MenuGroup(
    items: List<Material3MenuItemData>
) {
    val pinkLily = LocalPinkLilyTheme.current
    val wavlinLayout = LocalWavlinLayout.current
    val outer = if (wavlinLayout) 20.dp else 24.dp
    val inner = if (wavlinLayout) 4.dp else 6.dp
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (pinkLily) 8.dp else if (wavlinLayout) 2.dp else 4.dp)
    ) {
        items.forEachIndexed { index, item ->
            val shape = when {
                items.size == 1 -> RoundedCornerShape(outer)
                index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
                index == items.size - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
                else -> RoundedCornerShape(inner)
            }

            if (pinkLily && item.cardColors == null) {
                // Secret Pink: each row is a stretchy glass pill.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .pinkGlassPanel(RoundedCornerShape(percent = 50)),
                ) {
                    Material3MenuItemRow(item = item)
                }
            } else {
                val glass = LocalInGlassSheet.current && item.cardColors == null
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = shape,
                    border = if (glass) glassPaneBorder() else null,
                    colors = item.cardColors ?: if (glass) glassPaneColors() else CardDefaults.cardColors(
                        containerColor = if (wavlinLayout) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Material3MenuItemRow(item = item)
                }
            }
        }
    }
}

/** Clear fill of a card lying on the glass sheet, so the refracted background stays visible through it. */
@Composable
internal fun glassPaneColors() =
    CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

/** Rim light of a card on the glass sheet: bright on the upper edge, faint below. */
@Composable
internal fun glassPaneBorder(): BorderStroke {
    val light = MaterialTheme.colorScheme.onSurface
    return BorderStroke(0.75.dp, Brush.verticalGradient(listOf(light.copy(alpha = 0.28f), light.copy(alpha = 0.05f))))
}

@Composable
private fun Material3MenuItemRow(
    item: Material3MenuItemData
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = item.onClick != null,
                onClick = { item.onClick?.invoke() }
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item.icon?.let { icon ->
            icon()
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(2.dp))
                ProvideTextStyle(
                    MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    desc()
                }
            }
        }
        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

data class Material3MenuItemData(
    val icon: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    val cardColors: CardColors? = null,
    val trailingContent: (@Composable () -> Unit)? = null
)
