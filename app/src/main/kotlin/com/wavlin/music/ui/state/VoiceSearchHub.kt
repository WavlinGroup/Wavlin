/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.state

import com.wavlin.innertube.models.SongItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Where voice search state is shared between the search screen and the dynamic island window, which lives in
 * the music service and outlives any screen. The search screen owns the work, the island only draws it and
 * sends taps back through [retry] and [cancel].
 */
object VoiceSearchHub {
    internal val mutableState = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val state: StateFlow<VoiceSearchState> = mutableState.asStateFlow()

    internal val mutableHandoff = MutableStateFlow<SongItem?>(null)

    /** The song that voice search just started. The island shrinks into a small pill for it, then lets go. */
    val handoffSong: StateFlow<SongItem?> = mutableHandoff.asStateFlow()

    internal val mutableIslandReady = MutableStateFlow(false)

    /** True while the island can show voice search, so the search screen skips its own dialog. */
    val islandReady: StateFlow<Boolean> = mutableIslandReady.asStateFlow()

    private val mutableRetry = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val mutableCancel = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val retry: SharedFlow<Unit> = mutableRetry.asSharedFlow()
    val cancel: SharedFlow<Unit> = mutableCancel.asSharedFlow()

    fun requestRetry() {
        mutableRetry.tryEmit(Unit)
    }

    fun requestCancel() {
        mutableCancel.tryEmit(Unit)
    }
}
