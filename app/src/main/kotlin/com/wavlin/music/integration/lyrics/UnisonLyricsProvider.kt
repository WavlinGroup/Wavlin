/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import com.wavlin.directlyrics.Unison
import com.wavlin.directlyrics.models.UnisonLyrics
import com.wavlin.music.betterlyrics.TTMLParser
import com.wavlin.music.core.config.EnableUnisonKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get

object UnisonLyricsProvider : LyricsProvider {
    override val name = "Unison"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableUnisonKey] ?: true

    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = Unison.getLyrics(id, title, artist, duration, album).mapCatching { result ->
        formatBody(result).also { check(it.isNotBlank()) { "Unison returned empty lyrics for this track" } }
    }

    // TTML goes through the Better Lyrics parser so word timing, singers and background vocals survive; LRC and plain text pass straight through
    internal fun formatBody(result: UnisonLyrics): String {
        val raw = result.lyrics.trim()
        val isTtml = result.format.equals("ttml", ignoreCase = true) || raw.startsWith("<tt")
        if (!isTtml) return raw
        val lines = TTMLParser.parseTTML(raw)
        check(lines.isNotEmpty()) { "Unison TTML has no timed lyrics for this track" }
        return TTMLParser.toLRC(lines)
    }
}
