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
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.wavlin.music.ui.style.LocalWavlinLayout
import com.kyant.backdrop.backdrops.LayerBackdrop

/**
 * The moving dynamic backdrop recorded as a layer, so glass inside pages can refract it. Pages are not allowed to sample
 * themselves, but the backdrop sits beside them. Null unless Apple Music style and the dynamic backdrop are both on.
 */
val LocalAmbientLayer = staticCompositionLocalOf<LayerBackdrop?> { null }

/** True when [pageGlass] draws real liquid glass instead of doing nothing. */
@Composable
fun pageGlassAvailable(): Boolean =
    LocalInterfaceAppleMusic.current && LocalAmbientLayer.current != null && appleGlassSupported()

/**
 * Liquid glass for cards and buttons inside pages (Apple Music style). It bends the moving backdrop behind it. Without
 * the layer this leaves the modifier unchanged, so callers keep their own flat look as the fallback.
 */
@Composable
fun Modifier.pageGlass(
    shape: Shape,
    tintAlpha: Float = 0.12f,
    lens: Boolean = true,
): Modifier {
    val layer = LocalAmbientLayer.current
    if (!pageGlassAvailable() || layer == null) return this
    // The tint is left to appleGlass so page glass is exactly as clear as the mini player; [tintAlpha] only darkens further.
    return appleGlass(
        shape = shape,
        tintAlpha = if (tintAlpha > 0.22f) tintAlpha else null,
        backdrop = layer,
        lensEnabled = lens && LocalLensEnabled.current,
    )
}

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
    val onSurface = MaterialTheme.colorScheme.onSurface
    if (!flat && pageGlassAvailable()) {
        return pageGlass(shape, 0.1f, lens = false).clip(shape)
    }
    val rim = Brush.verticalGradient(listOf(onSurface.copy(alpha = 0.2f), onSurface.copy(alpha = 0.04f)))
    return this.clip(shape).background(fill).border(0.75.dp, rim, shape)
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
        Box(modifier.wavlinPanel(shape, color.copy(alpha = 0.62f))) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, content = content)
    }
}

/**
 * An opaque page background for a layer that sits on top of other content, such as the search suggestions over the results.
 * With the page backdrop on, it paints the page colour and then draws the backdrop layer itself at the same position, so it
 * is pixel for pixel the same as the page and the top bar beside it. Without the backdrop it is the plain page colour.
 */
@Composable
fun Modifier.opaquePageFill(base: Color): Modifier {
    val layer = LocalAmbientLayer.current
    val withBase = this.background(base)
    if (layer == null || !LocalAmbientBackdrop.current) return withBase
    return withBase.drawBackdrop(
        backdrop = layer,
        shape = { RectangleShape },
        effects = {},
        onDrawBackdrop = { drawBackdrop -> drawBackdrop() },
        onDrawSurface = {},
    )
}
