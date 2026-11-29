/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.state

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wavlin.innertube.YouTube
import com.wavlin.innertube.models.SongItem
import com.wavlin.innertube.models.filterExplicit
import com.wavlin.innertube.models.filterVideoSongs
import com.wavlin.innertube.models.filterYoutubeShorts
import com.wavlin.music.R
import com.wavlin.music.core.config.HideExplicitKey
import com.wavlin.music.core.config.HideVideoSongsKey
import com.wavlin.music.core.config.HideYoutubeShortsKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get
import com.wavlin.music.core.util.reportException
import com.wavlin.music.voice.VoiceCommand
import com.wavlin.music.voice.VoiceSpeaker
import com.wavlin.music.voice.VoiceSpeech
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.sqrt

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

/** Listens for a spoken song request, searches YouTube Music for it and hands back the best song. */
@HiltViewModel
class VoiceSearchViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val mutableState = VoiceSearchHub.mutableState
    val state: StateFlow<VoiceSearchState> = VoiceSearchHub.state

    private val speaker = VoiceSpeaker(context)
    private var recognizer: SpeechRecognizer? = null
    private var searchJob: Job? = null
    private var retriedSilence = false

    /** The microphone permission must already be granted. Call on the main thread. */
    fun start() {
        dismiss()
        VoiceSearchHub.mutableHandoff.value = null
        retriedSilence = false
        beginListening()
    }

    private fun beginListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            mutableState.value = VoiceSearchState.Failed(VoiceSearchFailure.Unavailable)
            return
        }
        val created = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (created == null) {
            mutableState.value = VoiceSearchState.Failed(VoiceSearchFailure.Unavailable)
            return
        }
        recognizer = created
        mutableState.value = VoiceSearchState.Listening()
        created.setRecognitionListener(listener)
        created.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                // Tuned for short names, and waits longer through quiet gaps so a whisper is not cut off.
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2500L)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            },
        )
    }

    fun fail(reason: VoiceSearchFailure) {
        release()
        showFailure(reason)
    }

    /** Stops listening and searching and hides the voice search. Also used once a song has been handed over. */
    fun dismiss() {
        release()
        speaker.stop()
        searchJob?.cancel()
        searchJob = null
        mutableState.value = VoiceSearchState.Idle
    }

    private val listener =
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                val current = mutableState.value as? VoiceSearchState.Listening ?: return
                // Square root lifts quiet sounds, so a whisper still moves the waves.
                mutableState.value = current.copy(level = sqrt(((rmsdB + 2f) / 9f).coerceIn(0f, 1f)))
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() = Unit

            override fun onError(error: Int) {
                val heard = (mutableState.value as? VoiceSearchState.Listening)?.transcript.orEmpty()
                release()
                val failure = error.toFailure()
                if (failure == VoiceSearchFailure.NoSpeech && !retriedSilence) {
                    // Nothing heard: listen once more before giving up, so a soft voice gets a second try.
                    retriedSilence = true
                    searchJob =
                        viewModelScope.launch {
                            delay(250)
                            if (mutableState.value is VoiceSearchState.Listening) beginListening()
                        }
                    return
                }
                showFailure(failure, heard)
            }

            override fun onResults(results: Bundle?) {
                val spoken = results.firstSpoken().orEmpty()
                release()
                search(spoken)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val current = mutableState.value as? VoiceSearchState.Listening ?: return
                val text = partialResults.firstSpoken()?.takeIf { it.isNotBlank() } ?: return
                mutableState.value = current.copy(transcript = text)
            }

            override fun onEvent(
                eventType: Int,
                params: Bundle?,
            ) = Unit
        }

    private fun search(spoken: String) {
        val query = VoiceCommand.toSearchQuery(spoken)
        if (query.isEmpty()) {
            showFailure(VoiceSearchFailure.NoSpeech, spoken)
            return
        }
        mutableState.value = VoiceSearchState.Searching(query)
        searchJob =
            viewModelScope.launch {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val result = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                ensureActive()
                result.onFailure { reportException(it) }
                val items = result.getOrNull()?.items
                if (items == null) {
                    showFailure(VoiceSearchFailure.Network, query)
                    return@launch
                }
                val song =
                    items
                        .filterExplicit(hideExplicit)
                        .filterVideoSongs(hideVideoSongs)
                        .filterYoutubeShorts(hideYoutubeShorts)
                        .filterIsInstance<SongItem>()
                        .firstOrNull { !it.isEpisode }
                if (song == null) {
                    showFailure(VoiceSearchFailure.NoResult, query)
                    return@launch
                }
                mutableState.value = VoiceSearchState.Speaking(song)
                speaker.speak(playingText(song)) {
                    if ((mutableState.value as? VoiceSearchState.Speaking)?.song == song) {
                        VoiceSearchHub.mutableHandoff.value = song
                        mutableState.value = VoiceSearchState.Found(song)
                    }
                }
            }
    }

    /** Shows why voice search stopped and says it out loud when there is something useful to say. */
    private fun showFailure(
        reason: VoiceSearchFailure,
        heard: String = "",
    ) {
        mutableState.value = VoiceSearchState.Failed(reason, heard)
        val line =
            when (reason) {
                VoiceSearchFailure.NoSpeech -> R.string.voice_speak_no_speech
                VoiceSearchFailure.NoResult -> R.string.voice_speak_no_result
                VoiceSearchFailure.Network -> R.string.voice_speak_network
                VoiceSearchFailure.Generic -> R.string.voice_speak_failed
                VoiceSearchFailure.Unavailable, VoiceSearchFailure.Permission -> return
            }
        speaker.speak(context.getString(line)) {}
    }

    private fun playingText(song: SongItem): String {
        val title = VoiceSpeech.spokenTitle(song.title)
        val artists = VoiceSpeech.spokenArtists(song.artists.map { it.name })
        return if (artists.isEmpty()) {
            context.getString(R.string.voice_speak_playing_no_artist, title)
        } else {
            context.getString(R.string.voice_speak_playing, title, artists)
        }
    }

    private fun release() {
        recognizer?.let {
            runCatching { it.cancel() }
            it.destroy()
        }
        recognizer = null
    }

    override fun onCleared() {
        release()
        speaker.shutdown()
        mutableState.value = VoiceSearchState.Idle
        super.onCleared()
    }

    private companion object {
        fun Bundle?.firstSpoken(): String? =
            this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

        fun Int.toFailure(): VoiceSearchFailure =
            when (this) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> VoiceSearchFailure.NoSpeech
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceSearchFailure.Permission
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER,
                -> VoiceSearchFailure.Network
                else -> VoiceSearchFailure.Generic
            }
    }
}
