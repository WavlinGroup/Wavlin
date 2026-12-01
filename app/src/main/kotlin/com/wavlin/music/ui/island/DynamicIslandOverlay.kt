/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.wavlin.music.MainActivity
import com.wavlin.music.core.config.DynamicIslandEarbudsKey
import com.wavlin.music.core.config.DynamicIslandHideInLandscapeKey
import com.wavlin.music.core.config.DynamicIslandKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.playback.MusicService
import com.wavlin.music.ui.state.VoiceSearchHub
import com.wavlin.music.ui.state.VoiceSearchState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import kotlin.math.ceil
import kotlin.math.max

/** Time the island needs to finish its close animation before the window may shrink. */
private const val CollapseSettleMs = 450L
private const val PillHandoffMs = 80L

/** How long the earbuds card stays before it closes by itself. */
private const val EarbudsShownMs = 5_000L

/** Space kept between the camera cutout and the island edge, sideways. */
private const val CameraMarginDp = 5

/** Space above and below the camera cutout. Smaller than the sideways space to keep the pill low in height. */
private const val CameraVerticalMarginDp = 1

/** Free space kept above the floating pill, so it does not sit glued to the top edge. */
private const val CompactTopGapDp = 4

/**
 * Shows the now-playing island in system overlay windows while Wavlin is in the background.
 *
 * Two windows, neither of which ever changes size: a small one for the pill and a big one for the card.
 * Resizing one window to switch states made it jump sideways for a frame, so the card window is added on
 * open and removed once its close animation is done. The pill stays underneath the whole time.
 *
 * Both windows extend over the status bar and the camera cutout. With the accessibility service on they
 * are accessibility overlays, otherwise normal app overlays that need "Display over other apps".
 */
class DynamicIslandOverlay(
    private val service: MusicService,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null
    private var voiceJob: Job? = null
    private var closeJob: Job? = null
    private var voice: Hosted? = null
    private var voiceWindowManager: WindowManager? = null
    private var voiceAccessibility: IslandAccessibilityService? = null
    private var voiceLandscape = false
    private var earbudsJob: Job? = null
    private var earbuds: Hosted? = null
    private var earbudsWindowManager: WindowManager? = null
    private var pill: Hosted? = null
    private var card: Hosted? = null
    private var host: WindowManager? = null
    private var hostContext: Context? = null
    private var hostedBy: IslandAccessibilityService? = null
    private var placement: Placement? = null
    private var expanded by mutableStateOf(false)

    private class Hosted(
        val view: ComposeView,
        val owner: OverlayOwner,
    )

    private data class Wanted(
        val visible: Boolean,
        val accessibility: IslandAccessibilityService?,
        val landscape: Boolean,
    )

    private data class VoiceTarget(
        val ready: Boolean,
        val show: Boolean,
        val accessibility: IslandAccessibilityService?,
        val landscape: Boolean,
    )

    private class Placement(
        val layout: IslandLayout,
        val density: Float,
        val screenWidthPx: Int,
        val xPx: Int,
        val yPx: Int,
        val accessibility: Boolean,
    )

    fun start() {
        job =
            scope.launch {
                combine(
                    combine(
                        service.dataStore.data.map { it[DynamicIslandKey] ?: false }.distinctUntilChanged(),
                        service.dataStore.data.map { it[DynamicIslandHideInLandscapeKey] ?: true }.distinctUntilChanged(),
                        ::Pair,
                    ),
                    combine(
                        ProcessLifecycleOwner.get().lifecycle.currentStateFlow
                            .map { it.isAtLeast(Lifecycle.State.STARTED) }
                            .distinctUntilChanged(),
                        service.currentMediaMetadata.map { it != null }.distinctUntilChanged(),
                        ::Pair,
                    ),
                    landscapeFlow(),
                    IslandAccessibilityService.instance,
                ) { (enabled, hideInLandscape), (inForeground, hasSong), landscape, accessibility ->
                    val canShow = accessibility != null || Settings.canDrawOverlays(service)
                    Wanted(
                        visible = enabled && !inForeground && hasSong && !(hideInLandscape && landscape) && canShow,
                        accessibility = accessibility,
                        landscape = landscape,
                    )
                }.distinctUntilChanged()
                    .collect { wanted ->
                        if (wanted.visible) show(wanted.accessibility, wanted.landscape) else hide()
                    }
            }
        startVoice()
        startEarbuds()
    }

    fun stop() {
        job?.cancel()
        job = null
        voiceJob?.cancel()
        voiceJob = null
        hideVoice()
        earbudsJob?.cancel()
        earbudsJob = null
        hideEarbuds()
        VoiceSearchHub.mutableIslandReady.value = false
        hide()
    }

    /**
     * Voice search shows in its own window, also while Wavlin is open, because that is where it is used.
     * It needs the island switch to be on and a way to draw over the screen. It also shows in landscape, in
     * games too, because it is the only sign that the microphone is listening.
     */
    private fun startVoice() {
        voiceJob =
            scope.launch {
                combine(
                    service.dataStore.data.map { it[DynamicIslandKey] ?: false }.distinctUntilChanged(),
                    landscapeFlow(),
                    IslandAccessibilityService.instance,
                    combine(VoiceSearchHub.state, VoiceSearchHub.handoffSong) { state, handoff ->
                        state !is VoiceSearchState.Idle || handoff != null
                    }.distinctUntilChanged(),
                ) { enabled, landscape, accessibility, active ->
                    val ready = enabled && (accessibility != null || Settings.canDrawOverlays(service))
                    VoiceTarget(ready = ready, show = ready && active, accessibility = accessibility, landscape = landscape)
                }.distinctUntilChanged()
                    .collect { target ->
                        VoiceSearchHub.mutableIslandReady.value = target.ready
                        if (target.show) showVoice(target.accessibility, target.landscape) else hideVoice()
                    }
            }
    }

    private fun showVoice(
        accessibility: IslandAccessibilityService?,
        landscape: Boolean,
    ) {
        if (voice != null && voiceAccessibility === accessibility && voiceLandscape == landscape) return
        hideVoice()
        val context: Context = accessibility ?: service
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val voicePlacement = buildPlacement(windowManager, accessibility != null, landscape)
        val layout = voicePlacement.layout
        val owner = OverlayOwner()
        val view =
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent { MaterialTheme(colorScheme = darkColorScheme()) { VoiceIsland(layout) } }
            }
        val params = layoutParams(voicePlacement, layout.expandedWidth, layout.compactHeight + VoiceBodyHeight)
        runCatching { windowManager.addView(view, params) }
            .onFailure { Timber.w(it, "Voice island window could not be added") }
            .onSuccess {
                owner.resume()
                voice = Hosted(view, owner)
                voiceWindowManager = windowManager
                voiceAccessibility = accessibility
                voiceLandscape = landscape
            }
    }

    private fun hideVoice() {
        val hosted = voice ?: return
        hosted.owner.destroy()
        runCatching { voiceWindowManager?.removeView(hosted.view) }
        hosted.view.disposeComposition()
        voice = null
        voiceWindowManager = null
        voiceAccessibility = null
    }

    private fun startEarbuds() {
        earbudsJob =
            scope.launch {
                // A new connection or a disconnect cancels the card that is showing.
                earbudsConnections(service).collectLatest { name ->
                    if (name != null) presentEarbuds(name)
                }
            }
    }

    private suspend fun presentEarbuds(name: String) {
        val preferences = service.dataStore.data.first()
        if (preferences[DynamicIslandKey] != true || preferences[DynamicIslandEarbudsKey] != true) return
        val displays = service.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val landscape = isLandscape(displays)
        if (landscape && (preferences[DynamicIslandHideInLandscapeKey] ?: true)) return
        val accessibility = IslandAccessibilityService.instance.value
        if (accessibility == null && !Settings.canDrawOverlays(service)) return
        if (voice != null) return

        val context: Context = accessibility ?: service
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val earbudsPlacement = buildPlacement(windowManager, accessibility != null, landscape)
        val layout = earbudsPlacement.layout
        val dismissed = CompletableDeferred<Unit>()
        var open by mutableStateOf(true)
        val owner = OverlayOwner()
        val view =
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        EarbudsIsland(layout, name, open) { dismissed.complete(Unit) }
                    }
                }
            }
        val params = layoutParams(earbudsPlacement, layout.expandedWidth, layout.compactHeight + EarbudsBodyHeight)
        changeExpanded(false)
        runCatching { windowManager.addView(view, params) }
            .onFailure {
                Timber.w(it, "Earbuds island window could not be added")
                return
            }
        owner.resume()
        earbuds = Hosted(view, owner)
        earbudsWindowManager = windowManager
        // The card is see-through, so the song pill must not sit behind it.
        setPillVisible(false)
        try {
            coroutineScope {
                val rotation =
                    launch {
                        landscapeFlow().first { it != landscape }
                        dismissed.complete(Unit)
                    }
                withTimeoutOrNull(EarbudsShownMs) { dismissed.await() }
                rotation.cancel()
            }
            open = false
            delay(CollapseSettleMs)
        } finally {
            hideEarbuds()
        }
    }

    private fun hideEarbuds() {
        val hosted = earbuds ?: return
        hosted.owner.destroy()
        runCatching { earbudsWindowManager?.removeView(hosted.view) }
        hosted.view.disposeComposition()
        earbuds = null
        earbudsWindowManager = null
        if (card == null) setPillVisible(true)
    }

    private fun landscapeFlow(): Flow<Boolean> =
        callbackFlow {
            val displays = service.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val listener =
                object : DisplayManager.DisplayListener {
                    override fun onDisplayAdded(displayId: Int) = Unit

                    override fun onDisplayRemoved(displayId: Int) = Unit

                    override fun onDisplayChanged(displayId: Int) {
                        if (displayId == Display.DEFAULT_DISPLAY) trySend(isLandscape(displays))
                    }
                }
            displays.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
            trySend(isLandscape(displays))
            awaitClose { displays.unregisterDisplayListener(listener) }
        }.distinctUntilChanged()

    @Suppress("DEPRECATION")
    private fun isLandscape(displays: DisplayManager): Boolean {
        val display = displays.getDisplay(Display.DEFAULT_DISPLAY) ?: return false
        val metrics = DisplayMetrics()
        display.getRealMetrics(metrics)
        return metrics.widthPixels > metrics.heightPixels
    }

    private fun show(
        accessibility: IslandAccessibilityService?,
        landscape: Boolean,
    ) {
        // Turning the phone rebuilds the windows: landscape gets the notch layout, portrait the floating island.
        if (pill != null && hostedBy === accessibility && placement?.layout?.notch == landscape) return
        hide()

        val context: Context = accessibility ?: service
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val newPlacement = buildPlacement(windowManager, accessibility != null, landscape)
        host = windowManager
        hostContext = context
        hostedBy = accessibility
        placement = newPlacement

        pill =
            addWindow(open = false) {
                DynamicIsland(
                    service = service,
                    layout = newPlacement.layout,
                    expanded = false,
                    onExpandedChange = { if (it) openCard() },
                    onOpenApp = ::openApp,
                )
            }
        if (pill == null) hide()
        if (earbuds != null) setPillVisible(false)
    }

    private fun hide() {
        closeJob?.cancel()
        closeJob = null
        removeWindow(card)
        removeWindow(pill)
        card = null
        pill = null
        host = null
        hostContext = null
        hostedBy = null
        placement = null
        expanded = false
    }

    private fun addWindow(
        open: Boolean,
        content: @Composable () -> Unit,
    ): Hosted? {
        val windowManager = host ?: return null
        val context = hostContext ?: return null
        val currentPlacement = placement ?: return null
        val owner = OverlayOwner()
        val view =
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                if (open) {
                    setOnTouchListener { _, event ->
                        if (event.action == MotionEvent.ACTION_OUTSIDE) changeExpanded(false)
                        false
                    }
                }
                setContent { MaterialTheme(colorScheme = darkColorScheme(), content = content) }
            }
        return runCatching { windowManager.addView(view, layoutParams(currentPlacement, open)) }
            .onFailure { Timber.w(it, "Dynamic island window could not be added") }
            .map {
                owner.resume()
                Hosted(view, owner)
            }.getOrNull()
    }

    private fun removeWindow(hosted: Hosted?) {
        hosted ?: return
        hosted.owner.destroy()
        runCatching { host?.removeView(hosted.view) }
        hosted.view.disposeComposition()
    }

    private fun openCard() {
        closeJob?.cancel()
        closeJob = null
        if (card != null) {
            expanded = true
            // A close that was cut short may have shown the pill under the card already.
            setPillVisible(false)
            return
        }
        val currentPlacement = placement ?: return
        val added =
            addWindow(open = true) {
                DynamicIsland(
                    service = service,
                    layout = currentPlacement.layout,
                    expanded = expanded,
                    onExpandedChange = ::changeExpanded,
                    onOpenApp = ::openApp,
                )
            } ?: return
        card = added
        // The card starts as the pill, drawn on top of it, then grows. The pill is hidden once the card covers
        // it, because the card is see-through and the pill would show behind it.
        added.view.post {
            if (card === added) {
                expanded = true
                setPillVisible(false)
            }
        }
    }

    private fun setPillVisible(visible: Boolean) {
        pill?.view?.visibility = if (visible && earbuds == null) View.VISIBLE else View.INVISIBLE
    }

    /** The card closing by its own idle timer comes through here too. */
    private fun changeExpanded(open: Boolean) {
        if (open) {
            openCard()
            return
        }
        if (card == null) return
        expanded = false
        closeJob?.cancel()
        closeJob =
            scope.launch {
                delay(CollapseSettleMs)
                if (!expanded) {
                    // The pill shows under the card first and the card goes a moment later, so no frame is empty.
                    setPillVisible(true)
                    delay(PillHandoffMs)
                    removeWindow(card)
                    card = null
                }
            }
    }

    private fun buildPlacement(
        windowManager: WindowManager,
        accessibility: Boolean,
        landscape: Boolean,
    ): Placement {
        val density = service.resources.displayMetrics.density
        // The display's own width, so a rotation that the app resources have not caught up with yet does not skew it.
        val screenWidthPx = realDisplayWidthPx() ?: service.resources.displayMetrics.widthPixels
        val screenWidth = (screenWidthPx / density).dp
        // A normal app overlay is drawn under the status bar, which then takes every tap meant for the island.
        // Without the accessibility service the floating island therefore sits just below the bar.
        if (!accessibility && !landscape) {
            return Placement(
                layout = islandLayout(screenWidth = screenWidth, compactHeight = 32.dp),
                density = density,
                screenWidthPx = screenWidthPx,
                xPx = 0,
                yPx = statusBarHeightPx() + (CompactTopGapDp * density).toInt(),
                accessibility = false,
            )
        }
        val hole = findCameraCutout(windowManager, screenWidthPx)

        if (hole == null) {
            val yDp = if (landscape) 0.dp else 4.dp
            return Placement(
                layout =
                    islandLayout(
                        screenWidth = screenWidth,
                        compactHeight = if (landscape) NotchCompactHeight else 32.dp,
                        expandedTopGap = if (landscape) 0.dp else (ExpandedMinTop - yDp).coerceAtLeast(0.dp),
                        notch = landscape,
                    ),
                density = density,
                screenWidthPx = screenWidthPx,
                xPx = 0,
                yPx = (yDp.value * density).toInt(),
                accessibility = accessibility,
            )
        }

        val margin = CameraVerticalMarginDp * density
        val yPx = if (landscape) 0f else max(CompactTopGapDp * density, hole.top - margin)
        val heightPx = max(26 * density, hole.bottom + margin - yPx)
        val cameraGap = (hole.width() / density).dp + (2 * CameraMarginDp + 4).dp
        val topInset = ((hole.bottom + margin - yPx) / density).dp + 2.dp
        // The open card sits a little below the top edge. The notch in landscape stays flush.
        val topGap = if (landscape) 0.dp else (ExpandedMinTop - (yPx / density).dp).coerceAtLeast(0.dp)
        return Placement(
            layout =
                islandLayout(
                    screenWidth = screenWidth,
                    cameraGap = cameraGap,
                    compactHeight = (heightPx / density).dp,
                    expandedTopInset = (topInset - topGap - 14.dp).coerceAtLeast(0.dp),
                    expandedTopGap = topGap,
                    notch = landscape,
                ),
            density = density,
            screenWidthPx = screenWidthPx,
            xPx = hole.centerX() - screenWidthPx / 2,
            yPx = yPx.toInt(),
            accessibility = accessibility,
        )
    }

    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun statusBarHeightPx(): Int {
        val id = service.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) service.resources.getDimensionPixelSize(id) else 0
    }

    @Suppress("DEPRECATION")
    private fun realDisplayWidthPx(): Int? {
        val displays = service.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displays.getDisplay(Display.DEFAULT_DISPLAY) ?: return null
        val metrics = DisplayMetrics()
        display.getRealMetrics(metrics)
        return metrics.widthPixels.takeIf { it > 0 }
    }

    /** The cutout touching the top edge, if the phone has one and Android reports it. */
    private fun findCameraCutout(
        windowManager: WindowManager,
        screenWidthPx: Int,
    ): Rect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val displays = service.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val rects =
            runCatching { displays.getDisplay(Display.DEFAULT_DISPLAY)?.cutout?.boundingRects }.getOrNull()
                ?: runCatching { windowManager.currentWindowMetrics.windowInsets.displayCutout?.boundingRects }.getOrNull()
        return rects?.firstOrNull { it.top < screenWidthPx / 8 && it.width() in 1 until screenWidthPx / 2 }
    }

    private fun layoutParams(
        placement: Placement,
        open: Boolean,
    ): WindowManager.LayoutParams {
        val layout = placement.layout
        return layoutParams(
            placement,
            if (open) layout.expandedWidth else layout.compactWidth,
            if (open) layout.expandedWindowHeight else layout.compactHeight,
        )
    }

    private fun layoutParams(
        placement: Placement,
        width: Dp,
        height: Dp,
    ): WindowManager.LayoutParams {
        val widthPx = ceil(width.value * placement.density).toInt()
        val heightPx = ceil(height.value * placement.density).toInt()
        val maxShift = ((placement.screenWidthPx - widthPx) / 2).coerceAtLeast(0)
        val flags =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                // Touches outside the island go to the app underneath and close the card.
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                // Lets the window reach the top edge, over the status bar and the camera.
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            if (placement.accessibility) {
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            },
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = placement.xPx.coerceIn(-maxShift, maxShift)
            y = placement.yPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
            }
        }
    }

    private fun openApp() {
        changeExpanded(false)
        runCatching {
            service.startActivity(
                Intent(service, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }.onFailure { Timber.w(it, "Dynamic island could not open the app") }
    }

    /** Compose needs a lifecycle and a saved state owner, which a service window does not have by itself. */
    private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedState = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

        init {
            savedState.performRestore(null)
            registry.currentState = Lifecycle.State.CREATED
        }

        fun resume() {
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }
}
