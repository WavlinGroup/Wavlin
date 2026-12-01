/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.state

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.wavlin.innertube.YouTube
import com.wavlin.innertube.models.SongItem
import com.wavlin.innertube.models.YTItem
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
import com.wavlin.music.voice.VoiceCandidate
import com.wavlin.music.voice.VoiceCommand
import com.wavlin.music.voice.VoiceMatch
import com.wavlin.music.voice.VoiceSpeaker
import com.wavlin.music.voice.VoiceSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Listens for a spoken song request, searches YouTube Music for it and says what it found. One instance for
 * the whole app, so voice search can start from the search screen or from the dynamic island alike.
 */
class VoiceSearchController private constructor(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = VoiceSearchHub.mutableState

    private val speaker = VoiceSpeaker(context)
    private var recognizer: SpeechRecognizer? = null
    private var searchJob: Job? = null
    private var retriedSilence = false

    init {
        // Taps on the island pill come in here, whichever screen is open.
        scope.launch { VoiceSearchHub.cancel.collect { dismiss() } }
        scope.launch { VoiceSearchHub.retry.collect { startFromIsland() } }
    }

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

    /** Starts from the island, where no permission dialog can be shown, so a missing permission is only reported. */
    fun startFromIsland() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            start()
        } else {
            fail(VoiceSearchFailure.Permission)
        }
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
                        scope.launch {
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
            scope.launch {
                val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
                val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
                val result = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                ensureActive()
                result.onFailure { reportException(it) }
                val firstItems = result.getOrNull()?.items
                if (firstItems == null) {
                    showFailure(VoiceSearchFailure.Network, query)
                    return@launch
                }
                fun List<YTItem>.songs() =
                    filterExplicit(hideExplicit)
                        .filterVideoSongs(hideVideoSongs)
                        .filterYoutubeShorts(hideYoutubeShorts)
                        .filterIsInstance<SongItem>()
                        .filter { !it.isEpisode }

                var songs = firstItems.songs()
                // The first hit is not always the song that was said, so pick the closest match. If nothing
                // fits, search once more without "by", which can steer the search to the right song.
                var index = VoiceMatch.bestIndex(query, songs.map { it.toCandidate() })
                val plain = VoiceMatch.plainQuery(query)
                if (index < 0 && !plain.equals(query, ignoreCase = true)) {
                    val retry = YouTube.search(plain, YouTube.SearchFilter.FILTER_SONG)
                    ensureActive()
                    val retryItems = retry.getOrNull()?.items?.songs().orEmpty()
                    songs = (songs + retryItems).distinctBy { it.id }
                    index = VoiceMatch.bestIndex(query, songs.map { it.toCandidate() })
                }
                val song = songs.getOrNull(index) ?: songs.firstOrNull()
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

    private fun SongItem.toCandidate() = VoiceCandidate(title, artists.map { it.name })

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

    companion object {
        @Volatile private var instance: VoiceSearchController? = null

        fun get(context: Context): VoiceSearchController =
            instance ?: synchronized(this) {
                instance ?: VoiceSearchController(context.applicationContext).also { instance = it }
            }

        private fun Bundle?.firstSpoken(): String? =
            this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

        private fun Int.toFailure(): VoiceSearchFailure =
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
