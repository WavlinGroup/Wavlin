/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.min

private const val RevealMs = 480
private const val RevealRisePx = 24f
private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Fades and lifts the item in when its page opens, one item after the other. Skipped when glass effects are reduced. */
fun Modifier.staggeredReveal(index: Int, stepMs: Int = 45, maxSteps: Int = 8): Modifier = composed {
    if (LocalReduceGlass.current) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(RevealMs, delayMillis = min(index, maxSteps) * stepMs, easing = RevealEasing))
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * RevealRisePx * density
    }
}
