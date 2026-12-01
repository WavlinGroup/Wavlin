/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Collapse mechanics (latch and settle, 900 ms ease) follow the Settings screens of Mochy Music (GPL-3.0).
 */

package com.wavlin.music.ui.kit

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavlin.music.R
import com.wavlin.music.LocalPlayerAwareWindowInsets
import kotlinx.coroutines.delay

val SettingsCollapseEasing = CubicBezierEasing(0.57f, 0.53f, 0f, 1f)
private const val SettingsCollapseMs = 900
private const val HighlightClearMs = 3000L
private val TopRowHeight = 56.dp
private val TitleBlockHeight = 72.dp
private val FieldBlockHeight = 60.dp

/**
 * Collapse progress for a scrolling settings page: 0 at rest, 1 once scrolled. Crossing the threshold flips a binary
 * target that always eases fully to 0 or 1, so the morph finishes smoothly after the finger lifts instead of being
 * pinned 1:1 to the scroll offset.
 */
@Composable
fun rememberSettingsCollapse(
    scrollState: ScrollState,
    enterDp: Dp = 24.dp,
    exitDp: Dp = 6.dp,
): State<Float> {
    val density = LocalDensity.current
    val enterPx = with(density) { enterDp.toPx() }
    val exitPx = with(density) { exitDp.toPx() }
    val latch = remember(scrollState) { booleanArrayOf(false) }
    val collapsed by remember(scrollState, enterPx, exitPx) {
        derivedStateOf {
            val offset = scrollState.value.toFloat()
            val next = when {
                offset > enterPx -> true
                offset < exitPx -> false
                else -> latch[0]
            }
            latch[0] = next
            next
        }
    }
    return animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = SettingsCollapseMs, easing = SettingsCollapseEasing),
        label = "settingsCollapse",
    )
}

/**
 * Page frame for the settings screens: a large title that blurs, shrinks and slides away as you scroll, leaving a small
 * title in the bar and (when [searchField] is set) the search field pinned under it. Content scrolls under the header.
 */
@Composable
fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    onBackLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    searchField: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val fieldHeight = if (searchField != null) FieldBlockHeight else 0.dp
    val expandedHeight = statusTop + TopRowHeight + TitleBlockHeight + fieldHeight + 8.dp
    val collapsedHeight = statusTop + TopRowHeight + fieldHeight
    val collapse = rememberSettingsCollapse(scrollState)
    val titleTravelPx = with(density) { TitleBlockHeight.toPx() }
    val scroll = remember(scrollState, collapsedHeight) { SettingsScroll(scrollState, collapsedHeight + 8.dp) }
    val pageColor = MaterialTheme.colorScheme.background
    val pink = LocalPinkLilyTheme.current
    val reduce = LocalReduceGlass.current
    val blurCache = remember { mutableMapOf<Int, RenderEffect>() }

    val pending = SettingsHighlight.pending
    LaunchedEffect(pending) {
        if (pending != null) {
            delay(HighlightClearMs)
            if (SettingsHighlight.pending == pending) SettingsHighlight.pending = null
        }
    }

    CompositionLocalProvider(LocalSettingsScroll provides scroll) {
        Box(modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    )
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(expandedHeight))
                content()
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(expandedHeight)
                    .then(
                        if (pink) {
                            Modifier
                        } else {
                            Modifier.drawWithCache {
                                onDrawBehind {
                                    val p = collapse.value.coerceIn(0f, 1f)
                                    if (p > 0.01f) {
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0f to pageColor.copy(alpha = p * 0.96f),
                                                0.7f to pageColor.copy(alpha = p * 0.8f),
                                                1f to Color.Transparent,
                                                startY = 0f,
                                                endY = size.height,
                                            ),
                                        )
                                    }
                                }
                            }
                        },
                    ),
            ) {
                Column(Modifier.padding(top = statusTop)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TopRowHeight)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, onLongClick = onBackLongClick) {
                            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                val p = collapse.value.coerceIn(0f, 1f)
                                alpha = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
                                translationY = (1f - p) * 10.dp.toPx()
                            },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(TitleBlockHeight)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .staggeredReveal(0)
                            .graphicsLayer {
                                val p = collapse.value.coerceIn(0f, 1f)
                                alpha = (1f - p * 1.6f).coerceIn(0f, 1f)
                                translationY = -p * titleTravelPx
                                val scale = 1f - p * 0.18f
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    val quantised = ((p * 14f) / 3f).toInt() * 3
                                    renderEffect = if (quantised > 0 && !reduce) {
                                        blurCache.getOrPut(quantised) {
                                            android.graphics.RenderEffect.createBlurEffect(
                                                quantised.toFloat(),
                                                quantised.toFloat(),
                                                android.graphics.Shader.TileMode.CLAMP,
                                            ).asComposeRenderEffect()
                                        }
                                    } else {
                                        null
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp,
                            ),
                            maxLines = 1,
                        )
                    }

                    if (searchField != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(FieldBlockHeight)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .staggeredReveal(1)
                                .graphicsLayer { translationY = -collapse.value.coerceIn(0f, 1f) * titleTravelPx },
                        ) {
                            searchField()
                        }
                    }
                }
            }
        }
    }
}
