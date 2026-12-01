/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Floating chrome look (dock, mini player) and the 3D press feel. The press math follows
 * realidkroo/Mochy-Music (GPL-3.0), reworked for Wavlin.
 */

package com.wavlin.music.ui.kit

import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch

/** True when the active color scheme is dark, which is when the dark card look applies. */
@Composable
fun isChromeDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * The liquid glass of the floating bars: a Haze blur of whatever scrolls under them with a lit rim. The dock and the mini
 * player both use it, so they always look the same.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun Modifier.floatingGlass(shape: Shape, pureBlack: Boolean): Modifier =
    this
        .legacyGlassPanel(
            shape = shape,
            style = if (pureBlack) pureBlackHazeStyle() else HazeMaterials.thin(),
            drawStroke = !LocalReduceGlass.current,
        ).background(
            if (pureBlack) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
            shape,
        )

private const val DefaultMaxTilt = 7f
private const val DefaultPressedScale = 0.97f
private val TiltSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)

/** Presses in and tilts toward the touch point while a finger is down. Never consumes the touch. */
fun Modifier.press3D(
    maxTilt: Float = DefaultMaxTilt,
    pressedScale: Float = DefaultPressedScale,
    enabled: Boolean = true,
    origin: TransformOrigin = TransformOrigin.Center,
): Modifier = composed {
    if (!enabled) return@composed this

    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    var normalized by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(IntSize.Zero) }

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitPointerEvent(PointerEventPass.Initial)
                        .changes.firstOrNull { it.pressed } ?: continue
                    val area = this.size
                    if (area.width > 0 && area.height > 0) {
                        normalized = Offset(
                            x = ((down.position.x / area.width) * 2f - 1f).coerceIn(-1f, 1f),
                            y = ((down.position.y / area.height) * 2f - 1f).coerceIn(-1f, 1f),
                        )
                        bounds = area
                    }
                    scope.launch { press.animateTo(1f, TiltSpring) }
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                    }
                    scope.launch { press.animateTo(0f, TiltSpring) }
                }
            }
        }
        .graphicsLayer {
            val t = press.value
            if (t > 0f) {
                val s = 1f - (1f - pressedScale) * t
                scaleX = s
                scaleY = s
                rotationX = -normalized.y * maxTilt * t
                rotationY = normalized.x * maxTilt * t
                cameraDistance = (bounds.width.takeIf { it > 0 }?.toFloat() ?: 1000f) * 3f
                transformOrigin = origin
            }
        }
}
