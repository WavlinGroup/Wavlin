/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import com.wavlin.directlyrics.Deezer
import com.wavlin.music.core.config.EnableDeezerLyricsKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get

object DeezerLyricsProvider : LyricsProvider {
    override val name = "Deezer"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableDeezerLyricsKey] ?: true

    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = Deezer.getLyrics(title, artist, duration)
}
