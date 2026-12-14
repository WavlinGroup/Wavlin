/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wavlin.music.ui.style.LocalWavlinLayout

/**
 * The page background Home uses: one soft wash of the theme color behind the top bar that stays put while the list scrolls,
 * and a fade of the page color under the status bar once content moves beneath it. [fade] is 0 at rest and 1 once scrolled.
 */
@Composable
fun Modifier.pageWash(fade: () -> Float = { 0f }): Modifier {
    if (!LocalWavlinLayout.current) return this
    val wash = MaterialTheme.colorScheme.primary
    val page = MaterialTheme.colorScheme.background
    val density = LocalDensity.current
    val washHeight = with(density) { 520.dp.toPx() }
    val scrimHeight = WindowInsets.statusBars.getTop(density) + with(density) { 22.dp.toPx() }
    return this
        .drawBehind {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(wash.copy(alpha = 0.2f), Color.Transparent),
                    endY = washHeight,
                ),
            )
        }.drawWithContent {
            drawContent()
            val f = fade()
            if (f > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to page.copy(alpha = 0.9f * f),
                        0.55f to page.copy(alpha = 0.7f * f),
                        1f to page.copy(alpha = 0f),
                        endY = scrimHeight.toFloat(),
                    ),
                    size = Size(size.width, scrimHeight.toFloat()),
                )
            }
        }
}

@Composable
fun Modifier.pageWash(state: LazyListState): Modifier =
    pageWash {
        if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
    }

@Composable
fun Modifier.pageWash(state: LazyGridState): Modifier =
    pageWash {
        if (state.firstVisibleItemIndex > 0) 1f else (state.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
    }
