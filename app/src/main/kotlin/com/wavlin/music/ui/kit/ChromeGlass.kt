/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Floating chrome look (dock, mini player) and the 3D press feel. The press math follows
 * realidkroo/Mochy-Music (GPL-3.0), reworked for Wavlin.
 */

package com.wavlin.music.ui.kit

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

/** Near-black base of the floating chrome. */
val ChromeTint = Color(0xFF131313)

/** Soft white wash behind the lit dock tab and under pressed mini player buttons. */
val ChromeHighlightColor = Color.White.copy(alpha = 0.10f)

private const val ChromeTintAlpha = 0.78f
private const val ChromeHairlineWidthPx = 2f
private val ChromeHairlineColor = Color.White.copy(alpha = 0.05f)

/** True when the active color scheme is dark, which is when the dark chrome look applies. */
@Composable
fun isChromeDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

fun chromeHazeStyle(): HazeStyle = HazeStyle(
    backgroundColor = ChromeTint,
    tints = listOf(HazeTint(ChromeTint.copy(alpha = ChromeTintAlpha))),
    blurRadius = 24.dp,
    noiseFactor = 0.06f,
)

/** A 2 px hairline just inside the edge, the same on every screen density. */
@Composable
fun Modifier.chromeHairline(shape: Shape): Modifier {
    val width = with(LocalDensity.current) { ChromeHairlineWidthPx.toDp() }
    return border(width, ChromeHairlineColor, shape)
}

/** Dark frosted glass over the shared Haze source. Falls back to a flat fill while nothing is recorded to blur. */
@Composable
fun Modifier.chromeGlass(shape: Shape): Modifier {
    val hazeState = LocalHazeState.current
    val sourceActive = LocalHazeSourceActive.current
    val clipped = clip(shape)
    val glass = if (sourceActive) {
        clipped.hazeEffect(state = hazeState, style = chromeHazeStyle())
    } else {
        clipped.background(ChromeTint.copy(alpha = 0.92f))
    }
    return glass.chromeHairline(shape)
}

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
