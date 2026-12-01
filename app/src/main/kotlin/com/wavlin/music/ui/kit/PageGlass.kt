/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import com.kyant.backdrop.drawBackdrop
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.wavlin.music.ui.style.LocalWavlinLayout
import com.kyant.backdrop.backdrops.LayerBackdrop

/**
 * Page content (cards, rows, buttons, settings groups) stays flat, like Mochy Music. Liquid glass is kept for the dock, the
 * mini player, menus and dialogs, so the pages stay calm and the chrome stands out. [pageGlass] does nothing while this is false.
 */
@Composable
fun pageGlassAvailable(): Boolean = false

/** Liquid glass for cards and buttons inside pages. Page content stays flat, so this leaves the modifier unchanged. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun Modifier.pageGlass(
    shape: Shape,
    tintAlpha: Float = 0.12f,
    lens: Boolean = true,
): Modifier = this

/**
 * One card surface for every page in the Wavlin layout. Apple Music style with a backdrop: liquid glass. Otherwise a tonal
 * fill with a lit rim, brighter on top. Other layouts get the plain fill, so callers can use it without checking.
 * [flat] skips the glass for long lists, where a lens or blur per row would cost too much while scrolling.
 */
@Composable
fun Modifier.wavlinPanel(
    shape: Shape,
    fill: Color,
    flat: Boolean = false,
): Modifier {
    if (!LocalWavlinLayout.current) return this.clip(shape).background(fill)
    if (!flat && pageGlassAvailable()) {
        return pageGlass(shape, 0.1f, lens = false).clip(shape)
    }
    return this.clip(shape).background(fill)
}

/** A [Surface] for cards: in the Wavlin layout it becomes a [wavlinPanel] (glass or lit rim), elsewhere it is the plain Surface. */
@Composable
fun WavlinSurface(
    shape: Shape,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (LocalWavlinLayout.current) {
        Box(modifier.wavlinPanel(shape, color.copy(alpha = 0.92f))) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, content = content)
    }
}

/** An opaque page background for a layer that sits on top of other content, such as the search suggestions over the results. */
@Composable
fun Modifier.opaquePageFill(base: Color): Modifier = this.background(base)
