/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import com.wavlin.directlyrics.LrcRed
import com.wavlin.music.betterlyrics.TTMLParser
import com.wavlin.music.core.config.EnableLrcRedKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get

object LrcRedLyricsProvider : LyricsProvider {
    override val name = "LrcRed"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableLrcRedKey] ?: true

    // lrc.red speaks the same TTML as Apple Music, so the Better Lyrics parser keeps word timing, singers and background vocals
    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = LrcRed.getTtml(title, artist, duration).mapCatching { ttml ->
        val lines = TTMLParser.parseTTML(ttml)
        check(lines.isNotEmpty()) { "lrc.red has no timed lyrics for this track" }
        TTMLParser.toLRC(lines)
    }
}
