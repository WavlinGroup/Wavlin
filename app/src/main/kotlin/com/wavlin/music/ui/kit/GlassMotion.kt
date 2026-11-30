/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SettleNanos = 160_000_000L
private const val PollMillis = 40L

/**
 * True while any page under [connection] is scrolling or flinging, and for a short moment after.
 * Read it outside composition (snapshotFlow or a draw lambda) so it never recomposes anything.
 */
@Stable
class GlassMotionState(private val scope: CoroutineScope) {
    var scrolling by mutableStateOf(false)
        private set

    private var lastEventNanos = 0L
    private var watcher: Job? = null

    private fun mark() {
        lastEventNanos = System.nanoTime()
        if (!scrolling) scrolling = true
        if (watcher?.isActive != true) {
            watcher = scope.launch {
                while (System.nanoTime() - lastEventNanos < SettleNanos) delay(PollMillis)
                scrolling = false
            }
        }
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available != Offset.Zero) mark()
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            mark()
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberGlassMotion(): GlassMotionState {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassMotionState(scope) }
}
