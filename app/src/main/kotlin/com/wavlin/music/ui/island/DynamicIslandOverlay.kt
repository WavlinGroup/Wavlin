/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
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
import com.wavlin.music.core.config.DynamicIslandKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.playback.MusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Shows the now-playing island in a system overlay window while Wavlin is in the background.
 * Needs the "Display over other apps" permission; without it nothing is shown.
 */
class DynamicIslandOverlay(
    private val service: MusicService,
    private val scope: CoroutineScope,
) {
    private val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var job: Job? = null
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var expanded by mutableStateOf(false)

    fun start() {
        job =
            scope.launch {
                combine(
                    service.dataStore.data.map { it[DynamicIslandKey] ?: false }.distinctUntilChanged(),
                    ProcessLifecycleOwner.get().lifecycle.currentStateFlow
                        .map { it.isAtLeast(Lifecycle.State.STARTED) }
                        .distinctUntilChanged(),
                    service.currentMediaMetadata.map { it != null }.distinctUntilChanged(),
                ) { enabled, inForeground, hasSong -> enabled && !inForeground && hasSong }
                    .collect { wanted ->
                        if (wanted && Settings.canDrawOverlays(service)) show() else hide()
                    }
            }
    }

    fun stop() {
        job?.cancel()
        job = null
        hide()
    }

    private fun show() {
        if (view != null) return
        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                // Touches outside the island go to the app underneath.
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT,
            ).apply {
                // Android keeps app overlays under the status bar, so the island sits just below it.
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (4 * service.resources.displayMetrics.density).toInt()
            }

        val newOwner = OverlayOwner()
        val newView =
            ComposeView(service).apply {
                setViewTreeLifecycleOwner(newOwner)
                setViewTreeSavedStateRegistryOwner(newOwner)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE) expanded = false
                    false
                }
                setContent {
                    MaterialTheme(colorScheme = darkColorScheme()) {
                        DynamicIsland(
                            service = service,
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            onOpenApp = ::openApp,
                        )
                    }
                }
            }

        runCatching { windowManager.addView(newView, params) }
            .onSuccess {
                view = newView
                owner = newOwner
                newOwner.resume()
            }.onFailure { Timber.w(it, "Dynamic island window could not be added") }
    }

    private fun hide() {
        val current = view ?: return
        view = null
        expanded = false
        owner?.destroy()
        owner = null
        runCatching { windowManager.removeView(current) }
        current.disposeComposition()
    }

    private fun openApp() {
        expanded = false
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
