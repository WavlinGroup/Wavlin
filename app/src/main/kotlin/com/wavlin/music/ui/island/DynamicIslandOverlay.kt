/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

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
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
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
import com.wavlin.music.core.config.DynamicIslandHideInLandscapeKey
import com.wavlin.music.core.config.DynamicIslandKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.playback.MusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber
import kotlin.math.ceil
import kotlin.math.max

/** Time the island needs to finish its close animation before the window may shrink. */
private const val CollapseSettleMs = 450L

/** Space kept between the camera cutout and the island edge. */
private const val CameraMarginDp = 5

/**
 * Shows the now-playing island in a system overlay window while Wavlin is in the background.
 *
 * With the accessibility service on, the window is an accessibility overlay that may cover the status bar
 * and wraps the front camera. Without it the window is a normal app overlay under the status bar and needs
 * the "Display over other apps" permission.
 *
 * The window has a fixed size per state and only changes size while the card is closed, so the card
 * animates inside a window that never resizes mid animation.
 */
class DynamicIslandOverlay(
    private val service: MusicService,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null
    private var shrinkJob: Job? = null
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var host: WindowManager? = null
    private var hostedBy: IslandAccessibilityService? = null
    private var placement: Placement? = null
    private var expanded by mutableStateOf(false)

    private data class Wanted(
        val visible: Boolean,
        val accessibility: IslandAccessibilityService?,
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
                    )
                }.distinctUntilChanged()
                    .collect { wanted ->
                        if (wanted.visible) show(wanted.accessibility) else hide()
                    }
            }
    }

    fun stop() {
        job?.cancel()
        job = null
        hide()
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

    private fun show(accessibility: IslandAccessibilityService?) {
        if (view != null && hostedBy === accessibility) return
        hide()

        val windowManager =
            (accessibility ?: service).getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val newPlacement = buildPlacement(windowManager, accessibility != null)
        val newOwner = OverlayOwner()
        val newView =
            ComposeView(accessibility ?: service).apply {
                setViewTreeLifecycleOwner(newOwner)
                setViewTreeSavedStateRegistryOwner(newOwner)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE) changeExpanded(false)
                    false
                }
                setContent {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        DynamicIsland(
                            service = service,
                            layout = newPlacement.layout,
                            expanded = expanded,
                            onExpandedChange = ::changeExpanded,
                            onOpenApp = ::openApp,
                        )
                    }
                }
            }

        runCatching { windowManager.addView(newView, layoutParams(newPlacement, open = false)) }
            .onSuccess {
                view = newView
                owner = newOwner
                host = windowManager
                hostedBy = accessibility
                placement = newPlacement
                newOwner.resume()
            }.onFailure { Timber.w(it, "Dynamic island window could not be added") }
    }

    private fun hide() {
        shrinkJob?.cancel()
        shrinkJob = null
        val current = view ?: return
        val windowManager = host
        view = null
        host = null
        hostedBy = null
        placement = null
        expanded = false
        owner?.destroy()
        owner = null
        runCatching { windowManager?.removeView(current) }
        current.disposeComposition()
    }

    /**
     * Opening grows the window first, then plays the animation. Closing plays it first, then shrinks.
     * The card closing by its own idle timer comes through here too.
     */
    private fun changeExpanded(open: Boolean) {
        val current = view ?: return
        shrinkJob?.cancel()
        if (open) {
            resizeWindow(open = true)
            current.post { if (view === current) expanded = true }
        } else {
            expanded = false
            shrinkJob =
                scope.launch {
                    delay(CollapseSettleMs)
                    if (!expanded) resizeWindow(open = false)
                }
        }
    }

    private fun resizeWindow(open: Boolean) {
        val current = view ?: return
        val currentPlacement = placement ?: return
        runCatching { host?.updateViewLayout(current, layoutParams(currentPlacement, open)) }
            .onFailure { Timber.w(it, "Dynamic island window could not be resized") }
    }

    private fun buildPlacement(
        windowManager: WindowManager,
        accessibility: Boolean,
    ): Placement {
        val density = service.resources.displayMetrics.density
        val screenWidthPx = service.resources.displayMetrics.widthPixels
        val screenWidth = (screenWidthPx / density).dp
        val hole = if (accessibility) findCameraCutout(windowManager, screenWidthPx) else null

        if (hole == null) {
            return Placement(
                layout = islandLayout(screenWidth = screenWidth),
                density = density,
                screenWidthPx = screenWidthPx,
                xPx = 0,
                // Without the accessibility overlay Android keeps the window under the status bar.
                yPx = (4 * density).toInt(),
                accessibility = accessibility,
            )
        }

        val margin = CameraMarginDp * density
        val yPx = max(0f, hole.top - margin)
        val heightPx = max(34 * density, hole.bottom + margin - yPx)
        val cameraGap = (hole.width() / density).dp + (2 * CameraMarginDp + 4).dp
        val topInset = ((hole.bottom + margin - yPx) / density).dp + 2.dp
        return Placement(
            layout =
                islandLayout(
                    screenWidth = screenWidth,
                    cameraGap = cameraGap,
                    compactHeight = (heightPx / density).dp,
                    expandedTopInset = (topInset - 14.dp).coerceAtLeast(0.dp),
                ),
            density = density,
            screenWidthPx = screenWidthPx,
            xPx = hole.centerX() - screenWidthPx / 2,
            yPx = yPx.toInt(),
            accessibility = accessibility,
        )
    }

    /** The cutout touching the top edge, if the phone has one and Android reports it. */
    private fun findCameraCutout(
        windowManager: WindowManager,
        screenWidthPx: Int,
    ): Rect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            windowManager.currentWindowMetrics.windowInsets.displayCutout
                ?.boundingRects
                ?.firstOrNull { it.top < screenWidthPx / 8 && it.width() in 1 until screenWidthPx / 2 }
        }.getOrNull()
    }

    private fun layoutParams(
        placement: Placement,
        open: Boolean,
    ): WindowManager.LayoutParams {
        val layout = placement.layout
        val widthPx = ceil((if (open) layout.expandedWidth else layout.compactWidth).value * placement.density).toInt()
        val heightPx = ceil((if (open) layout.expandedHeight else layout.compactHeight).value * placement.density).toInt()
        val maxShift = ((placement.screenWidthPx - widthPx) / 2).coerceAtLeast(0)
        var flags =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                // Touches outside the island go to the app underneath and close the card.
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (placement.accessibility) {
            flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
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
            if (placement.accessibility && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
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
