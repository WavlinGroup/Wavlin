/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Speaks short lines with the system text to speech engine and ducks the music while it talks.
 *
 * The engine starts on the first [speak] and is reused after that. Every call must come from the main thread.
 * [speak] always ends in exactly one call of its callback, whether the line was spoken, the engine is broken
 * or it took too long. [stop] and [shutdown] end a line without calling the callback.
 */
class VoiceSpeaker(
    context: Context,
) {
    private enum class EngineState { None, Starting, Ready, Broken }

    private class Utterance(
        val id: Long,
        val text: String,
        val onFinished: () -> Unit,
    )

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    private val focusRequest =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { }
            .build()

    private var engine: TextToSpeech? = null
    private var engineState = EngineState.None
    private var current: Utterance? = null
    private var timeout: Runnable? = null
    private var nextId = 0L
    private var focused = false

    fun speak(
        text: String,
        onFinished: () -> Unit,
    ) {
        stop()
        val utterance = Utterance(++nextId, text, onFinished)
        current = utterance
        schedule(utterance.id, START_TIMEOUT_MS)
        when (engineState) {
            EngineState.Ready -> begin(utterance)
            EngineState.Starting -> Unit
            EngineState.None -> createEngine()
            EngineState.Broken -> main.post { finish(utterance.id) }
        }
    }

    /** Cuts off the line being spoken, if any, and gives the audio focus back. */
    fun stop() {
        val speaking = current != null
        current = null
        clearTimeout()
        if (speaking) runCatching { engine?.stop() }
        release()
    }

    fun shutdown() {
        stop()
        runCatching { engine?.shutdown() }
        engine = null
        engineState = EngineState.None
    }

    private fun createEngine() {
        engineState = EngineState.Starting
        val created =
            runCatching { TextToSpeech(appContext) { status -> main.post { onEngineReady(status) } } }.getOrNull()
        if (created == null) {
            engineState = EngineState.Broken
            current?.let { utterance -> main.post { finish(utterance.id) } }
            return
        }
        engine = created
    }

    private fun onEngineReady(status: Int) {
        val tts = engine
        if (status != TextToSpeech.SUCCESS || tts == null) {
            engineState = EngineState.Broken
            current?.let { finish(it.id) }
            return
        }
        tts.setAudioAttributes(attributes)
        tts.setOnUtteranceProgressListener(progress)
        engineState = EngineState.Ready
        current?.let { begin(it) }
    }

    private fun begin(utterance: Utterance) {
        val tts = engine
        if (tts == null || !tts.selectLanguage()) {
            finish(utterance.id)
            return
        }
        focused = audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        val result = tts.speak(utterance.text, TextToSpeech.QUEUE_FLUSH, null, utterance.id.toString())
        if (result != TextToSpeech.SUCCESS) finish(utterance.id)
    }

    private fun finish(id: Long) {
        val utterance = current ?: return
        if (utterance.id != id) return
        current = null
        clearTimeout()
        release()
        utterance.onFinished()
    }

    private fun finishById(utteranceId: String?) {
        val id = utteranceId?.toLongOrNull() ?: return
        finish(id)
    }

    private fun started(utteranceId: String?) {
        val utterance = current ?: return
        if (utteranceId != utterance.id.toString()) return
        schedule(utterance.id, MAX_SPEECH_MS)
    }

    private fun schedule(
        id: Long,
        delayMs: Long,
    ) {
        clearTimeout()
        val runnable = Runnable { finish(id) }
        timeout = runnable
        main.postDelayed(runnable, delayMs)
    }

    private fun clearTimeout() {
        timeout?.let { main.removeCallbacks(it) }
        timeout = null
    }

    private fun release() {
        if (focused) audioManager.abandonAudioFocusRequest(focusRequest)
        focused = false
    }

    /** Uses the device language, or English when the engine has no voice for it. */
    private fun TextToSpeech.selectLanguage(): Boolean {
        if (setLanguage(Locale.getDefault()) >= TextToSpeech.LANG_AVAILABLE) return true
        return setLanguage(Locale.ENGLISH) >= TextToSpeech.LANG_AVAILABLE
    }

    private val progress =
        object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { started(utteranceId) }
            }

            override fun onDone(utteranceId: String?) {
                main.post { finishById(utteranceId) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                main.post { finishById(utteranceId) }
            }

            override fun onError(
                utteranceId: String?,
                errorCode: Int,
            ) {
                main.post { finishById(utteranceId) }
            }

            override fun onStop(
                utteranceId: String?,
                interrupted: Boolean,
            ) {
                main.post { finishById(utteranceId) }
            }
        }

    private companion object {
        /** Longest wait for the engine to start talking, so a broken engine never holds the song back. */
        const val START_TIMEOUT_MS = 5_000L

        /** Longest time one line may take once it has started. */
        const val MAX_SPEECH_MS = 15_000L
    }
}
