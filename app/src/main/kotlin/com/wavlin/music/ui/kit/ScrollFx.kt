/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlin.math.min
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MaxVelocityPx = 90f
private const val MovingThresholdPx = 1.5f
private const val SettleDelayMs = 60L
private const val SpreadFactor = 0.12f
private const val EnterOffsetDp = 40
private const val EnterScaleFrom = 0.94f
private const val EnterAlphaFrom = 0.3f
private const val RevealBurstWindowMs = 120L
private const val RevealBurstStepMs = 60
private const val RevealBurstMaxSteps = 6
private const val RevealMs = 520
private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Smoothed vertical scroll velocity of a list in px per scroll event. Positive means the list is
 * moving toward later items (finger swiping up), negative toward earlier items. Settles to zero
 * shortly after scrolling stops.
 */
@Stable
class ScrollFxState(
    private val scope: CoroutineScope,
) {
    var velocity by mutableFloatStateOf(0f)
        private set

    private var settleJob: Job? = null

    val connection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = -available.y
                if (delta != 0f) {
                    velocity = (velocity * 0.5f + delta * 0.5f).coerceIn(-MaxVelocityPx, MaxVelocityPx)
                    settleJob?.cancel()
                    settleJob =
                        scope.launch {
                            delay(SettleDelayMs)
                            animate(
                                initialValue = velocity,
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessLow),
                            ) { value, _ -> velocity = value }
                        }
                }
                return Offset.Zero
            }
        }

    fun velocityWithoutObserving(): Float = Snapshot.withoutReadObservation { velocity }
}

/**
 * Keys of the items that already played their first reveal. Kept across a return to the screen, so
 * coming back to a list never replays the whole page landing again.
 */
@Stable
class ScrollFx(
    val state: ScrollFxState,
    val listState: LazyListState,
    val revealed: MutableSet<String> = HashSet(),
) {
    private var burstStartedAt = 0L
    private var burstCount = 0

    /** Items that appear in the same instant take turns instead of all moving at once. */
    fun nextRevealDelayMs(): Int {
        val now = SystemClock.uptimeMillis()
        if (now - burstStartedAt > RevealBurstWindowMs) {
            burstStartedAt = now
            burstCount = 0
        }
        return min(burstCount++, RevealBurstMaxSteps) * RevealBurstStepMs
    }
}

@Composable
fun rememberScrollFx(listState: LazyListState): ScrollFx? {
    val reduce = LocalReduceGlass.current
    val scope = rememberCoroutineScope()
    val revealed = rememberSaveable(
        saver = Saver<HashSet<String>, ArrayList<String>>(save = { ArrayList(it) }, restore = { HashSet(it) }),
    ) { HashSet<String>() }
    val fx = remember(listState, revealed) { ScrollFx(ScrollFxState(scope), listState, revealed) }
    return if (reduce) null else fx
}

fun Modifier.scrollFxConnection(fx: ScrollFx?): Modifier = if (fx == null) this else nestedScroll(fx.state.connection)

/**
 * Drop-in replacement for [LazyListScope.item] on a vertical list. An item that first appears
 * while the list is scrolling slides in from the edge the list is moving toward (from below when
 * scrolling down, from above when scrolling up) while fading and scaling up. Visible items also
 * stretch slightly with the scroll speed. Everything is read in the graphics layer, so scrolling
 * causes no recomposition. With a null [fx] the item is shown without any effect.
 */
fun LazyListScope.scrollFxItem(
    fx: ScrollFx?,
    key: Any? = null,
    contentType: Any? = null,
    content: @Composable LazyItemScope.() -> Unit,
) {
    item(key = key, contentType = contentType) {
        val itemScope = this
        ScrollFxItem(fx, key?.toString()) { itemScope.content() }
    }
}

@Composable
private fun ScrollFxItem(
    fx: ScrollFx?,
    revealKey: String?,
    content: @Composable () -> Unit,
) {
    if (fx == null) {
        content()
        return
    }
    val enterOffsetPx = with(LocalDensity.current) { EnterOffsetDp.dp.toPx() }
    val entryVelocity = remember { fx.state.velocityWithoutObserving() }
    val enterFrom = if (entryVelocity >= 0f) 1f else -1f
    val enteringByScroll = abs(entryVelocity) > MovingThresholdPx
    val firstTime = remember { revealKey == null || fx.revealed.add(revealKey) }
    val cascadeDelay = remember { if (!enteringByScroll && firstTime) fx.nextRevealDelayMs() else -1 }
    val alphaFrom = if (cascadeDelay >= 0) 0f else EnterAlphaFrom
    val progress = remember { Animatable(if (enteringByScroll || cascadeDelay >= 0) 0f else 1f) }
    // Plain array, not state: written on every placement while scrolling and read only in the
    // graphics layer below, so tracking the item's position never invalidates anything itself.
    val geometry = remember { floatArrayOf(0f, 0f, 0f) }
    var placed by remember { mutableStateOf(false) }

    LaunchedEffect(placed) {
        if (placed && progress.value < 1f) {
            if (cascadeDelay >= 0) {
                progress.animateTo(1f, tween(RevealMs, delayMillis = cascadeDelay, easing = RevealEasing))
            } else {
                progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    Box(
        modifier =
            Modifier
                .graphicsLayer {
                    val enter = progress.value
                    val velocity = fx.state.velocity
                    if (enter >= 1f && velocity == 0f) return@graphicsLayer
                    val vh = geometry[2]
                    val spread = if (vh > 0f) ((geometry[0] + geometry[1] / 2f) / vh - 0.5f).coerceIn(-0.5f, 1f) else 0f
                    translationY = enterFrom * (1f - enter) * enterOffsetPx + velocity * spread * SpreadFactor
                    val scale = EnterScaleFrom + (1f - EnterScaleFrom) * enter
                    scaleX = scale
                    scaleY = scale
                    alpha = alphaFrom + (1f - alphaFrom) * enter
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }.onGloballyPositioned { coordinates ->
                    geometry[0] = coordinates.positionInParent().y
                    geometry[1] = coordinates.size.height.toFloat()
                    geometry[2] = fx.listState.layoutInfo.viewportSize.height
                        .toFloat()
                    if (!placed) placed = true
                },
        propagateMinConstraints = true,
    ) {
        content()
    }
}
