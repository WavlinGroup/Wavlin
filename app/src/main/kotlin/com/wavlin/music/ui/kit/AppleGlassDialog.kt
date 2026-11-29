/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import kotlinx.coroutines.launch
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.animate
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.wavlin.music.LocalNavController
import com.wavlin.music.ui.pages.settings.AccountSettings
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Apple Music style account card: a small liquid-glass popover anchored under the account button
 * (top-right edge), like a popup menu, instead of a big centered dialog.
 *
 * A [androidx.compose.ui.window.Dialog] lives in its own window, so it can never sample the layer backdrop that
 * the tab bar and mini player refract. This is drawn in the main composition instead, as a sibling of the
 * backdrop source, so the card gets the same liquid glass as them.
 *
 * Opening scales/fades out of the top-right corner; closing plays the reverse and only then calls [onDismiss].
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AppleGlassAccountOverlay(
    onDismiss: () -> Unit,
    latestVersionName: String,
    /** Liquid glass (Apple Music style); otherwise the same card with a Material surface. */
    glass: Boolean = true,
) {
    val navController = LocalNavController.current
    val shape = RoundedCornerShape(26.dp)
    val pinkLily = LocalPinkLilyTheme.current
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val close: () -> Unit = { visibleState.targetState = false }
    BackHandler(onBack = close)

    // Leave composition only after the exit animation has finished.
    LaunchedEffect(visibleState.currentState, visibleState.isIdle) {
        if (visibleState.isIdle && !visibleState.currentState) onDismiss()
    }

    AnimatedVisibility(
        visibleState = visibleState,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .animateEnterExit(enter = fadeIn(tween(220)), exit = fadeOut(tween(180)))
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = close,
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 56.dp, end = 12.dp)
                    .animateEnterExit(
                        enter = fadeIn(tween(160)) +
                            scaleIn(
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                initialScale = 0.72f,
                                transformOrigin = TransformOrigin(1f, 0f),
                            ),
                        exit = fadeOut(tween(130)) +
                            scaleOut(
                                animationSpec = tween(150),
                                targetScale = 0.86f,
                                transformOrigin = TransformOrigin(1f, 0f),
                            ),
                    )
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 320.dp)
                    .clip(shape)
                    .then(
                        if (glass) {
                            Modifier
                                .appleGlass(
                                    shape,
                                    if (pinkLily) pinkLilyHazeStyle() else HazeMaterials.thin(),
                                    tintAlpha = if (pinkLily) 0.55f else 0.45f,
                                )
                                .then(
                                    if (pinkLily) {
                                        Modifier.pinkGlassEdge(shape, strong = LocalInterfaceAppleMusic.current)
                                    } else {
                                        Modifier.border(1.dp, glassStrokeBrush(), shape)
                                    },
                                )
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
                        },
                    )
                    // Swallow taps on the card so they don't fall through to the dismiss scrim.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // Rows inside the card must not try to glass themselves against the same backdrop.
                CompositionLocalProvider(
                    LocalGlassBackdrop provides null,
                    LocalPreferenceVerticalPadding provides 10.dp,
                ) {
                    AccountSettings(
                        navController = navController,
                        onClose = close,
                        latestVersionName = latestVersionName,
                        compact = true,
                    )
                }
            }
        }
    }
}

/** True inside the liquid glass menu sheet, so menu cards turn into clear panes instead of grey blocks. */
val LocalInGlassSheet = staticCompositionLocalOf { false }

/**
 * Apple Music style menu sheet.
 *
 * Same idea as [AppleGlassAccountOverlay]: a ModalBottomSheet is its own window and cannot sample anything,
 * so this sheet is drawn in the main composition, above the expanded player, and refracts [backdrop]
 * (the player's blurred artwork background).
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun AppleGlassMenuSheet(
    state: MenuState,
    backdrop: LayerBackdrop,
) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    // Registered only while open, so it is newer than the player's and the page's back handlers.
    if (state.isVisible) {
        BackHandler { state.dismiss() }
    }

    var dragOffset by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val dismissDistance = with(LocalDensity.current) { 110.dp.toPx() }

    fun settle(velocity: Float) {
        if (dragOffset > dismissDistance || (dragOffset > 0f && velocity > 1200f)) {
            state.dismiss()
        } else if (dragOffset > 0f) {
            scope.launch { animate(dragOffset, 0f) { value, _ -> dragOffset = value } }
        }
    }

    // Pulling down past the top of the menu list drags the sheet; pushing back up returns it first.
    val sheetScroll =
        remember(state) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y >= 0f || dragOffset <= 0f) return Offset.Zero
                    val used = maxOf(available.y, -dragOffset)
                    dragOffset += used
                    return Offset(0f, used)
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                    dragOffset += available.y
                    return Offset(0f, available.y)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (dragOffset <= 0f) return Velocity.Zero
                    settle(available.y)
                    return available
                }
            }
        }

    val sheetProgress = remember { Animatable(0f) }
    var sheetComposed by remember { mutableStateOf(false) }
    LaunchedEffect(state.isVisible) {
        if (state.isVisible) {
            dragOffset = 0f
            sheetComposed = true
            // Two frames to compose and measure the menu while it is still off screen, so that work is not
            // charged to the first frames of the slide (which made the animation jump).
            withFrameNanos { }
            withFrameNanos { }
            sheetProgress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        } else {
            sheetProgress.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            sheetComposed = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (sheetComposed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = sheetProgress.value }
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { state.dismiss() },
                    ),
            )
        }
        if (sheetComposed) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place(0, ((1f - sheetProgress.value) * placeable.height + dragOffset).roundToInt())
                        }
                    }
                    .fillMaxWidth()
                    // The player menu keeps its fixed height; other menus are as tall as their content.
                    .then(
                        if (state.heightFraction < 1f) {
                            Modifier.fillMaxHeight(state.heightFraction)
                        } else {
                            Modifier.heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.85f)
                        },
                    )
                    .nestedScroll(sheetScroll)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { dragOffset = (dragOffset + it).coerceAtLeast(0f) },
                        onDragStopped = { settle(it) },
                    )
                    .clip(shape)
                    // Swallow taps so they don't reach the dismiss scrim.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                // The glass lives on its own offscreen layer, a sibling of the content. Blur + lens + vibrancy are
                // rendered once and the cached texture is reused, instead of being re-run every time the menu
                // content scrolls, animates or recomposes.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .appleGlass(
                            shape,
                            if (LocalPinkLilyTheme.current) pinkLilyHazeStyle() else HazeMaterials.thin(),
                            tintAlpha = if (LocalPinkLilyTheme.current) 0.5f else 0.34f,
                            backdrop = backdrop,
                            // The offscreen layer above caches the lens, so it is not re-run while the list scrolls.
                            lensEnabled = LocalLensEnabled.current,
                            saturation = 1.5f,
                        )
                        .then(
                            if (LocalPinkLilyTheme.current) {
                                Modifier.pinkGlassEdge(shape, strong = true)
                            } else {
                                Modifier.border(1.dp, glassStrokeBrush(), shape)
                            },
                        ),
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 12.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
                // Content must not try to glass itself against the screen backdrop.
                CompositionLocalProvider(
                    LocalGlassBackdrop provides null,
                    LocalInGlassSheet provides true,
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .navigationBarsPadding(),
                    ) {
                        state.content(this)
                    }
                }
                }
            }
        }
    }
}
