/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import com.wavlin.music.core.config.AutoRadioQueueKey
import com.wavlin.music.core.ext.toMediaItem
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get
import com.wavlin.music.media.queue.ListQueue
import com.wavlin.music.media.queue.YouTubeQueue
import com.wavlin.music.models.toMediaMetadata
import com.wavlin.music.playback.MusicService
import com.wavlin.music.ui.state.VoiceSearchController
import com.wavlin.music.ui.state.VoiceSearchHub
import com.wavlin.music.ui.state.VoiceSearchState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

/**
 * Plays the song voice search found. It lives in the music service, so it works the same whether voice search
 * started on the search screen or from the dynamic island.
 */
class VoiceSearchPlayer(
    private val service: MusicService,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null

    fun start() {
        job =
            scope.launch {
                VoiceSearchHub.state.filterIsInstance<VoiceSearchState.Found>().collect { found ->
                    val song = found.song
                    val autoRadio = service.dataStore.get(AutoRadioQueueKey, true)
                    service.playQueue(
                        if (autoRadio) {
                            YouTubeQueue.radio(song.toMediaMetadata())
                        } else {
                            ListQueue(title = song.title, items = listOf(song.toMediaItem()))
                        },
                    )
                    VoiceSearchController.get(service).dismiss()
                }
            }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
