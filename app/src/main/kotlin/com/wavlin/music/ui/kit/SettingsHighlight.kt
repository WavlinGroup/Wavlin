/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** The row a settings search result asked to show. Cleared by [SettingsScaffold] shortly after the page opens. */
object SettingsHighlight {
    var pending: String? by mutableStateOf(null)
}

/** Stable key for a settings row, derived from its title string so the catalog and the row cannot drift apart. */
fun settingsKey(@StringRes titleRes: Int): String = "s$titleRes"

/** Scroll state of the hosting [SettingsScaffold] and the height the header covers, so a row can be scrolled into view. */
class SettingsScroll(val state: ScrollState, val clearTop: Dp)

val LocalSettingsScroll = staticCompositionLocalOf<SettingsScroll?> { null }

private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val OpenSettleMs = 380L

private class RowPlacement {
    var coords: LayoutCoordinates? = null
}

private suspend fun SettingsScroll.reveal(target: LayoutCoordinates, density: Density) {
    if (!target.isAttached) return
    val delta = target.positionInRoot().y - with(density) { clearTop.toPx() }
    val to = (state.value + delta).roundToInt().coerceIn(0, state.maxValue)
    state.animateScrollTo(to, tween(durationMillis = 560, easing = RevealEasing))
}

/**
 * Flashes the row twice when a search result pointed at [key], after scrolling it under the header.
 * Rows without a key, or pages without a [SettingsScaffold], keep their normal behaviour (no scroll, flash only).
 */
@Composable
fun Modifier.settingsHighlight(key: String?): Modifier {
    if (key == null) return this
    val scroll = LocalSettingsScroll.current
    val density = LocalDensity.current
    val flash = remember { Animatable(0f) }
    val placement = remember { RowPlacement() }
    val color = MaterialTheme.colorScheme.primary
    val matches = SettingsHighlight.pending == key
    LaunchedEffect(key, matches) {
        if (matches) {
            delay(OpenSettleMs)
            val target = placement.coords
            if (target != null && scroll != null) {
                scroll.reveal(target, density)
            }
            for (pulse in 0 until 2) {
                flash.animateTo(1f, tween(260))
                flash.animateTo(0f, tween(420))
            }
        }
    }
    return this
        .onGloballyPositioned { placement.coords = it }
        .drawBehind {
            val a = flash.value
            if (a > 0f) drawRect(color.copy(alpha = 0.22f * a))
        }
}
