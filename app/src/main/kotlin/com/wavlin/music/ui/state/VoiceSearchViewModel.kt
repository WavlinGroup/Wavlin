/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import com.wavlin.innertube.models.SongItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

enum class VoiceSearchFailure { Unavailable, Permission, NoSpeech, Network, NoResult, Generic }

sealed interface VoiceSearchState {
    data object Idle : VoiceSearchState

    /** [level] is the loudness of the voice from 0 to 1. */
    data class Listening(
        val transcript: String = "",
        val level: Float = 0f,
    ) : VoiceSearchState

    data class Searching(
        val query: String,
    ) : VoiceSearchState

    /** The song is found and its name is being spoken. It plays once the voice has finished. */
    data class Speaking(
        val song: SongItem,
    ) : VoiceSearchState

    data class Found(
        val song: SongItem,
    ) : VoiceSearchState

    data class Failed(
        val reason: VoiceSearchFailure,
        val heard: String = "",
    ) : VoiceSearchState
}

/** Gives the search screen its hold on the app-wide [VoiceSearchController]. */
@HiltViewModel
class VoiceSearchViewModel
@Inject
constructor(
    @ApplicationContext context: Context,
) : ViewModel() {
    private val controller = VoiceSearchController.get(context)
    private var startedHere = false

    val state: StateFlow<VoiceSearchState> = VoiceSearchHub.state

    /** The microphone permission must already be granted. Call on the main thread. */
    fun start() {
        startedHere = true
        controller.start()
    }

    fun fail(reason: VoiceSearchFailure) = controller.fail(reason)

    fun dismiss() = controller.dismiss()

    override fun onCleared() {
        // Leaving the screen ends a search it started, but not one started from the island.
        if (startedHere) controller.dismiss()
        super.onCleared()
    }
}
